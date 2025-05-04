from flask import Flask, request, jsonify
from flask_cors import CORS
import joblib
import numpy as np
import logging
from pathlib import Path
from datetime import datetime
import os

# Initialiser l'application Flask
app = Flask(__name__)

# Autoriser les requêtes provenant de http://localhost:4200
CORS(app, resources={r"/*": {"origins": "http://localhost:4200"}})

# Configurer le logger
logging.basicConfig(level=logging.INFO)
logger = logging.getLogger(__name__)

# Charger le modèle d'IA pré-entraîné
model = None

def load_model():
    global model
    try:
        # Définir le chemin du modèle
        base_path = Path(__file__).resolve().parent
        model_path = base_path / "models" / "goal_reward_model.pkl"

        # Vérifier si le fichier modèle existe
        if not model_path.exists():
            raise FileNotFoundError(f"Le fichier modèle est introuvable : {model_path}")

        # Charger le modèle
        model = joblib.load(model_path)
        logger.info("✅ Modèle chargé avec succès")

    except Exception as e:
        logger.error(f"❌ Erreur lors du chargement du modèle : {e}")
        exit(1)

# Charger le modèle à l'initialisation de l'application
load_model()

# Fonction pour obtenir et valider les champs nécessaires dans la requête
def get_clean_field(data, field_name, is_date=False):
    if field_name not in data:
        raise ValueError(f"Le champ '{field_name}' est requis.")

    value = data[field_name]

    if is_date:
        # Vérifier que la valeur est une chaîne et peut être convertie en datetime
        try:
            value = datetime.strptime(value, "%Y-%m-%d")
        except ValueError:
            raise ValueError(f"Le champ '{field_name}' doit être une date au format YYYY-MM-DD.")
    else:
        # Vérifier que c'est un nombre (int ou float)
        if not isinstance(value, (int, float)):
            raise ValueError(f"Le champ '{field_name}' doit être un nombre.")

    return value

# Fonction pour calculer la durée entre la date de début et la date de fin
def calculate_duration(start_date, end_date):
    return (end_date - start_date).days

# Définir les récompenses basées sur la comparaison des durées réelles et finales
def assign_reward(duration, final_duration):
    # Calculer les deux tiers de la période
    two_third_duration = final_duration * (2 / 3)

    if duration <= two_third_duration:
        return "gold_reward"  # Récompense bonus pour un goal terminé avant deux tiers du temps
    elif duration <= final_duration:
        return "silver_reward"  # Récompense standard pour un goal terminé dans les délais
    else:
        return "bronze_reward"  # Récompense dégressive pour un goal dépassant la durée

@app.route("/home", methods=["GET"])
def home():
    return "🚀 API Flask de Prédiction est opérationnelle! ✅"

@app.route("/predict", methods=["POST"])
def predict():
    if model is None:
        logger.error("❌ Le modèle n'est pas chargé")
        return jsonify({"error": "Modèle non chargé"}), 500

    try:
        data = request.get_json()

        if not data:
            raise ValueError("❌ Données JSON manquantes")

        # Extraire et valider les champs start_date et end_date
        start_date = get_clean_field(data, "start_date", is_date=True)
        end_date = get_clean_field(data, "end_date", is_date=True)

        # Calculer la durée en jours (en tenant compte des millisecondes)
        duration = (end_date - start_date).days

        # Prédire la récompense en fonction de la durée et de la durée finale (fixée ici à 10 jours)
        reward = assign_reward(duration, 10)  # 10 étant la durée finale par défaut

        logger.info(f"✅ Prédiction réussie pour la durée de {duration} jours : Récompense = {reward}")
        return jsonify({"reward": reward})

    except ValueError as ve:
        logger.warning(f"⚠️ Erreur de validation : {ve}")
        return jsonify({"error": str(ve)}), 400

    except Exception as e:
        logger.error(f"❌ Erreur pendant la prédiction : {str(e)}")
        return jsonify({"error": "Erreur de prédiction", "details": str(e)}), 500

# Lancer l'application Flask
if __name__ == "__main__":
    app.run(debug=True, port=8201)

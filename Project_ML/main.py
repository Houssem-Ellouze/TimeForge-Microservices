from flask import Flask, request, jsonify
from flask_cors import CORS
import joblib
import pandas as pd
from pathlib import Path
import logging

# Initialiser Flask
app = Flask(__name__)
CORS(app, resources={r"/*": {"origins": "http://localhost:4200"}})

# Logger
logging.basicConfig(level=logging.INFO)
logger = logging.getLogger(__name__)

# Global vars
model = None
vectorizer = None
training_data = None

def load_models():
    global model, vectorizer, training_data
    try:
        try:
            base_path = Path(__file__).resolve().parent
        except NameError:
            base_path = Path(os.getcwd())  # fallback si __file__ n'existe pas

        model_path = base_path / "model" / "task_predictor.joblib"
        vectorizer_path = base_path / "model" / "vectorizer.joblib"
        data_path = base_path / "model" / "training_data.csv"

        if not model_path.exists():
            raise FileNotFoundError(f"❌ Modèle introuvable : {model_path}")
        if not vectorizer_path.exists():
            raise FileNotFoundError(f"❌ Vectorizer introuvable : {vectorizer_path}")
        if not data_path.exists():
            raise FileNotFoundError(f"❌ Données introuvables : {data_path}")

        model = joblib.load(model_path)
        vectorizer = joblib.load(vectorizer_path)
        training_data = pd.read_csv(data_path)

        print("✅ Modèles et données chargés avec succès")
    except Exception as e:
        print(f"❌ Erreur lors du chargement : {e}")
        exit(1)

load_models()

# Nettoyage et validation des données entrantes
def get_clean_string_field(data, field_name):
    if field_name not in data:
        raise ValueError(f"Le champ '{field_name}' est requis.")
    value = data[field_name]
    if not isinstance(value, str):
        raise ValueError(f"Le champ '{field_name}' doit être une chaîne.")
    return value.strip()

# API - Test
@app.route("/home", methods=["GET"])
def home():
    return "🚀 Microservice IA pour l’estimation de tâches à partir d’un projet est opérationnel."

# API - Prédiction
@app.route("/predict", methods=["POST"])
def predict():
    try:
        if model is None or vectorizer is None:
            return jsonify({"error": "Modèle ou vectorizer non chargé"}), 500

        data = request.get_json()
        if not data:
            raise ValueError("❌ JSON manquant")

        description = get_clean_string_field(data, "project_description")

        vector = vectorizer.transform([description])
        distances, indices = model.kneighbors(vector, n_neighbors=5)
        suggested_tasks = training_data.iloc[indices[0]]["task_description"].tolist()

        logger.info(f"✅ Prédiction générée pour : {description}")
        return jsonify({"suggested_tasks": suggested_tasks})

    except ValueError as ve:
        logger.warning(f"⚠️ Données invalides : {ve}")
        return jsonify({"error": str(ve)}), 400

    except Exception as e:
        logger.error(f"❌ Erreur pendant la prédiction : {e}")
        return jsonify({"error": "Erreur interne", "details": str(e)}), 500

if __name__ == "__main__":
    app.run(debug=True, port=5000)


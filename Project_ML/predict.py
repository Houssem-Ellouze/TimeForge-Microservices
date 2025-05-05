import joblib
import pandas as pd
from sklearn.metrics.pairwise import cosine_similarity

# Charger le modèle et les données
model = joblib.load("model/task_predictor.joblib")
vectorizer = joblib.load("model/vectorizer.joblib")
df = pd.read_csv("model/training_data.csv")

def clean_text(text):
    text = re.sub(r'\s+', ' ', str(text))
    return text.strip().lower()

def predict_tasks(project_text):
    # Nettoyer la description du projet
    project_text = clean_text(project_text)

    # Vectoriser la description
    vector = vectorizer.transform([project_text])

    # Trouver les projets similaires
    distances, indices = model.kneighbors(vector, n_neighbors=5)

    # Récupérer les tâches associées aux projets similaires
    predicted_tasks = []
    for idx in indices[0]:
        project_tasks = df.iloc[idx]['task_description']
        predicted_tasks.append(project_tasks)

    # Supprimer les doublons tout en préservant l'ordre
    seen = set()
    unique_tasks = [task for task in predicted_tasks if not (task in seen or seen.add(task))]

    return unique_tasks

# Exemple
description = "Créer un système de gestion de la relation client"
predicted_tasks = predict_tasks(description)

print("🔮 Tâches suggérées :")
for i, task in enumerate(predicted_tasks, 1):
    print(f"{i}. {task}")
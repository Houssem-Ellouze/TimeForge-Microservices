import pandas as pd
from sklearn.feature_extraction.text import TfidfVectorizer
from sklearn.neighbors import NearestNeighbors
import joblib
import nltk
import re

nltk.download('punkt')

# Charger les données
df = pd.read_csv("project_task_training.csv")

# Nettoyage des descriptions
def clean_text(text):
    if pd.isna(text):
        return ""
    text = re.sub(r'\s+', ' ', str(text))
    return text.strip().lower()

df['project_description'] = df['project_description'].apply(clean_text)
df['task_description'] = df['task_description'].apply(clean_text)

# Vectorisation TF-IDF sur les descriptions de projets
vectorizer = TfidfVectorizer(max_features=500)
X = vectorizer.fit_transform(df['project_description'])

# Entraîner le modèle NearestNeighbors
model = NearestNeighbors(n_neighbors=5, metric='cosine')
model.fit(X)

# Sauvegarder le modèle et les données
joblib.dump(model, "model/task_predictor.joblib")
joblib.dump(vectorizer, "model/vectorizer.joblib")
df.to_csv("model/training_data.csv", index=False)

print("✅ Modèle entraîné et sauvegardé.")
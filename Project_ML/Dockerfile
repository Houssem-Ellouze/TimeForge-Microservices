# Dockerfile
FROM python:3.11-slim

WORKDIR /app

# Copier les fichiers
COPY model .

# Installer les dépendances
RUN pip install --no-cache-dir -r requirements.txt

# Exposer le port
EXPOSE 8420

# Lancer le serveur Flask
CMD ["python", "main.py"]

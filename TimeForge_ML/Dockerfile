FROM python:3.11-slim
WORKDIR /srv
COPY requirements.txt .
RUN pip install --no-cache-dir -r requirements.txt
COPY app app
RUN useradd --system app
USER app
EXPOSE 8600
# Serveur WSGI de production : jamais le serveur de dev Flask (debug=True expose une console Python).
CMD ["gunicorn", "--bind", "0.0.0.0:8600", "--workers", "2", "app.main:app"]

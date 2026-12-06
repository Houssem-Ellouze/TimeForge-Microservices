# TimeForge — plateforme microservices

TimeForge gère des espaces de travail, des projets, des tâches, des objectifs et la collaboration d'équipe
(messagerie temps réel, appels audio/vidéo). Projet d'équipe (Deep Tech Team), réalisé en Spring Boot / Spring Cloud
et Angular.

## Architecture

```mermaid
flowchart LR
  B[Navigateur] -->|:4200| W[web · nginx<br/>front Angular de l'équipe]
  W -->|/gateway/, /api/, /ws| G[Gateway<br/>Spring Cloud Gateway]
  W -->|/messages/| CF[Front messagerie<br/>Angular]
  B -->|login OIDC + PKCE| K[Keycloak :8180]
  G -->|lb:// via Eureka| U[users]
  G --> P[projects]
  G --> GO[goals]
  G --> WS[workspaces]
  G --> C[collaboration-service]
  P <-->|événements project.*.v1<br/>demandes de tâche| R[(RabbitMQ)]
  C <--> R
  U & P & GO & WS & C --> M[(MongoDB rs0)]
  CS[Config Server] -.config.-> G & U & P & GO & WS
  D[Eureka] -.registre.-> G
  C -.relais WebRTC.-> T[coturn]
```

| Composant | Rôle |
|---|---|
| `gateway` | Point d'entrée de l'API. Vérifie les jetons (Keycloak RS256 ; ancien HS256 accepté et journalisé pendant la migration). |
| `discovery` | Registre Eureka. |
| `config-server` | Configuration centralisée (`config-server/src/main/resources/configuration/`). |
| `User_StrategicPartership` (users) | Comptes. `GET /users/me` crée le compte local au premier passage d'un utilisateur Keycloak (provisionnement JIT). |
| `Project_Task` (projects) | Projets et tâches. Publie les événements de projet (outbox transactionnelle) et consomme les demandes de tâche venues du chat. |
| `Goal_Reward` (goals), `Workspace_Workflow` (workspaces) | Objectifs et récompenses, espaces de travail. |
| `collaboration-service` | Dépôt séparé (`timeforge-collaboration-service`) : messagerie, appels, notifications, audit. |
| `TimeForge_ML`, `Workflow_ML` | Modèles de prédiction (Flask), optionnels. |

## Intégration du service de collaboration

- **Identité unique** : un seul realm Keycloak pour toute la plateforme. Le front de l'équipe et la messagerie
  partagent la session (SSO), sur une seule origine (`localhost:4200`).
- **Canaux de projet** : créer un projet publie `project.created.v1` ; le service de collaboration crée le canal de
  discussion. L'ajout ou le retrait de membres et la suppression (canal archivé en lecture seule) suivent le même chemin.
- **Fiabilité** : outbox transactionnelle à la publication, confirmations de l'éditeur RabbitMQ, inbox idempotente
  à la consommation (un événement rejoué n'a pas d'effet en double).
- **Du message à la tâche** : dans un canal de projet, un message devient une tâche ; un second clic renvoie 409,
  jamais deux tâches.

## Lancer la plateforme

Prérequis : Docker, et les trois dépôts clonés côte à côte :

```
projects/
  timeforge-team-backend/          (ce dépôt)
  timeforge-collaboration-service/
  timeforge-frontend/
```

```bash
cp .env.example .env      # puis générer les secrets (voir les commentaires du fichier)
docker compose up -d --build
docker compose --profile ml up -d   # optionnel : modèles ML
```

- Application : http://localhost:4200
- Keycloak : http://localhost:8180 (comptes de démo `alice` et `bob`, mot de passe `DEMO_USER_PASSWORD`)
- Eureka : http://localhost:8761 · RabbitMQ : http://localhost:15672 · Zipkin : http://localhost:9411

Après un redémarrage de la passerelle, comptez environ 30 s avant que ses routes répondent (cache Eureka) :
un 503 entre-temps est normal.

## Scénario de démo

1. Se connecter en `alice` sur http://localhost:4200 : redirection vers Keycloak, puis le tableau de bord.
2. Créer un projet : son canal apparaît dans **Messagerie** (badge de non-lus dans la barre de navigation).
3. Sur la page du projet, **💬 Discussion du projet** ouvre directement le canal.
4. Dans le canal, transformer un message en tâche : elle apparaît dans le projet.
5. Dans un autre navigateur, `bob` ne peut pas supprimer le projet d'alice (403).
6. Supprimer le projet : le canal passe en lecture seule.
7. **Déconnexion** : la session se ferme sur toute la plateforme, messagerie comprise.

## Limites connues

- Les projets créés avant l'intégration (sans propriétaire) n'ont pas de canal.
- L'annuaire de la messagerie ne connaît un utilisateur qu'après sa première visite.
- Les services partagent une même instance MongoDB (bases séparées, pas de cluster dédié).
- Le front de l'équipe dépend de bibliothèques aux versions incompatibles entre elles :
  installation avec `npm ci --legacy-peer-deps`.
- Les modèles ML sont optionnels ; sans eux, les écrans de prédiction ne renvoient rien.
- Les intégrations externes (Google, Brevo, Paymee, Flouci, Twilio) sont désactivées si leurs clés sont vides.

## Contributeurs

- Houssem Ellouze
- Hassene Mansouri
- Med Mansour Taleb
- Mohamed Wassim Bahriya Lasghar
- Mahdi Mzoughi

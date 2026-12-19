# Séance 4 - Backend, API REST et câblage du micro-service IA

> Option retenue : **polyglotte** (celle de l'architecture de la Séance 2) : Spring Boot gère l'API et la base, FastAPI ne fait que l'inférence.

## 1. Ce qui a été ajouté

| Dossier | Contenu | Rôle |
|---|---|---|
| `ai-service/ai_service.py` | classe `AIService` | encapsule le PoC de la S3 (`poc_inference.py`, non modifié) : modèle chargé une fois, verrou, méthode `analyze()` |
| `ai-service/main.py` | FastAPI | `POST /recommend` (contrat Pydantic strict, 422 si invalide) et `GET /health`, Swagger sur `:8001/docs` |
| `ai-service/tests/` | pytest | 7 tests : nominal, profil vide (repli), 4 cas 422 |
| `backend/` | Spring Boot 3.3 (Java 17+) | `POST /api/v1/analyze`, JPA/Hibernate, CORS, Swagger sur `:8000/docs` |

Architecture en couches du backend (`com.etraining.reco`) :

```
controller/   AnalysisController     HTTP uniquement : @Valid, statut 201
dto/          AnalysisRequest / AnalysisResponse / RecommendedTheme   contrats d'échange
service/      AnalysisService        règles métier + orchestration (aucun SQL, aucun HTTP entrant)
client/       AiClient, AiContract   appel du micro-service IA, timeouts, traduction des erreurs
repository/   User / Theme / Recommendation   Spring Data JPA
entity/       User, Theme, Recommendation, RecommendationItem   mappent les tables de la S2
exception/    GlobalExceptionHandler, ApiException, ApiError   codes HTTP sémantiques
config/       CorsConfig, AiClientConfig
```

Flux de `POST /api/v1/analyze` : validation du DTO (422) → candidat existant (404) → thèmes actifs + ids populaires (vue `v_popular_themes`) → appel `POST /recommend` (timeout 8 s → 504) → contrôle de la sortie IA (502) → insertion dans `recommendations` + `recommendation_items` en une transaction → réponse **201**.

## 2. Lancer le tout (3 terminaux PowerShell)

Prérequis : Docker Desktop, JDK 17 ou 21, Maven (`winget install Apache.Maven`, ou ouvrir `backend/` dans IntelliJ / VS Code).

```powershell
# Terminal 1 - base de données (racine du dépôt)
cd $HOME\Downloads\projet-federateur-e-training-Reco
docker compose up -d

# Terminal 2 - micro-service IA
cd $HOME\Downloads\projet-federateur-e-training-Reco
.venv\Scripts\Activate.ps1
cd ai-service
pip install -r requirements.txt
uvicorn main:app --port 8001          # attendre ~10 s : chargement du modèle

# Terminal 3 - backend (doit être lancé DEPUIS backend/ pour lire ../.env)
cd $HOME\Downloads\projet-federateur-e-training-Reco\backend
mvn spring-boot:run
```

- Swagger du backend : http://localhost:8000/docs
- Swagger du service IA : http://localhost:8001/docs
- Adminer (base) : http://localhost:8086 (système PostgreSQL, serveur `database`, identifiants du `.env`)

Tests : `cd ai-service ; python -m pytest tests -q` et `cd backend ; mvn test`.

## 3. Démonstration de 4 minutes (grille de la S4)

| Min | Action | Phrase clé |
|---|---|---|
| 1 | Montrer l'arborescence `backend/` et `ai-service/` | « Controller → Service → Repository, DTO séparés des entités : le contrôleur ne parle jamais à la base. » |
| 2 | Swagger `:8000/docs` → `POST /api/v1/analyze` → *Try it out* | « 201 Created, JSON structuré : top 3 avec score, mots-clés et raison. » |
| 3 | Adminer ou DBeaver : requête SQL ci-dessous | « La ligne est bien enregistrée par JPA, avec les 3 items et la latence. » |
| 4 | Swagger : `objectives` = `abc` | « 422 : texte trop court, le serveur ne plante pas. » |

Corps nominal (Swagger) :

```json
{ "candidateId": 2, "objectives": "Je souhaite créer des applications mobiles pour Android et iOS", "skills": "JavaScript de base", "level": "INTERMEDIAIRE" }
```

Requête SQL de preuve :

```sql
SELECT r.id, r.candidate_id, r.strategy, r.latency_ms, r.created_at, i.rank, t.title, i.score
FROM recommendations r
JOIN recommendation_items i ON i.recommendation_id = r.id
JOIN themes t ON t.id = i.theme_id
ORDER BY r.id DESC, i.rank
LIMIT 3;
```

Cas d'erreur à montrer ou à citer :

| Entrée | Statut | Pourquoi |
|---|---|---|
| `objectives` = `abc` ou vide | **422** | `@Size(min=5)` / `@NotBlank` |
| `level` = `EXPERT` | **422** | valeur hors de l'enum, valeurs autorisées dans le message |
| `candidateId` = 999 | **404** | candidat inexistant |
| service IA arrêté | **503** | injoignable |
| service IA trop lent (> 8 s) | **504** | timeout strict |
| sortie IA hors catalogue | **502** | anti-hallucination, rien n'est persisté |

## 4. Questions probables

- **Pourquoi deux services ?** Python (sentence-transformers) est isolé du JVM ; le service IA est sans état, testable seul et remplaçable.
- **Pourquoi l'IA n'accède-t-elle pas à la base ?** Seul Spring parle à PostgreSQL ; l'IA reçoit tout dans la requête.
- **Pourquoi 422 et non 400 ?** Spring renvoie 400 par défaut ; le cahier des charges demande 422, d'où `GlobalExceptionHandler`.
- **Pourquoi 200 sur `/recommend` et 201 sur `/analyze` ?** Le service IA ne crée rien ; c'est le backend qui crée l'analyse en base.
- **Pourquoi l'appel IA est-il hors transaction ?** Pour ne pas retenir une connexion SQL pendant l'inférence.
- **Pourquoi `objectives` est-il obligatoire ici et pas en S3 ?** Cahier des charges S4 : champs critiques d'au moins 5 caractères. Le repli « profil vide » reste géré par le service IA.
- **Pourquoi `hashed_password` n'est-il pas dans l'entité `User` ?** Il ne peut ainsi jamais sortir dans une réponse.

## 5. Limites à connaître

- Le code Java **n'a pas pu être compilé ni exécuté** dans l'environnement de rédaction (pas d'accès à Maven Central). Le service IA, lui, est testé (7 tests, appel `curl` réel). Premier réflexe : `mvn test`, puis `mvn spring-boot:run`. Si Maven signale une erreur, elle sera très probablement sur un import ou un nom de colonne : corrigez-la avant la démo, pas pendant.
- Les identifiants PostgreSQL viennent du `.env` si Maven est lancé depuis `backend/`. Sinon, valeurs par défaut `postgres` / `postgres`.
- Hors périmètre de cette séance (livrables de la Séance 5, non faits) : routes CRUD supplémentaires, route d'historique `GET /api/v1/analyses/{id}`, export `docs/openapi.json`.

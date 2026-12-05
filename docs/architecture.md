# Architecture e-Training Reco (Séance 2)

> Équipe : Lakhdar Ibtihel · Guermazi Mariem · Abeda Mohammed Yassine
> Périmètre : backlog US1 à US10 (MVP = US1 à US7). Les tables des US9/US10 sont déjà modélisées pour éviter une refonte.

## 1. Vue d'ensemble (C4, niveau Container)

```mermaid
flowchart LR
  cand([Candidat]) -->|HTTPS| front
  resp([Responsable pédagogique]) -->|HTTPS| front
  subgraph DC[Docker Compose]
    front["Frontend SPA<br/>React"]
    back["Backend principal<br/>Spring Boot (monolithe modulaire)<br/>Controller > Service > Repository"]
    ai["Micro-service IA sans état<br/>FastAPI : POST /recommend<br/>embeddings + cosinus"]
    db[("PostgreSQL 16 + pgvector")]
  end
  front -->|"REST/JSON + JWT<br/>POST /api/recommendations"| back
  back -->|"REST/JSON synchrone<br/>profil + thèmes + ids populaires"| ai
  ai -.->|"JSON Pydantic : top 3, score, justification"| back
  back -->|"JPA / Hibernate (JDBC 5432)"| db
```

Image prête à projeter : `docs/diagrams/c4_container.png` (et `.svg`).

### Isolation de la brique IA
- **Aucun accès à la base** : seul Spring Boot parle à PostgreSQL. Le service FastAPI reçoit tout ce dont il a besoin dans la requête (profil, thèmes actifs, ids des thèmes populaires pour le repli). Il est donc **sans état**, testable seul et remplaçable.
- **Contrat strict** : requête et réponse validées par Pydantic (`data/recommend_request_example.json`, `recommend_response_example.json`, `recommend_response_fallback_example.json`). Entrée invalide : HTTP 422.
- **Runtime séparé** : Python (sentence-transformers) isolé du JVM, ce qui justifie seul ce second service sans micro-services distribués.
- **Appel synchrone** (< 5 s, objectif US6 < 3 s) : `POST /api/recommendations` répond 200 avec le top 3 ; spinner côté React. Le mode asynchrone (202 + job_id) est écarté (inutile pour de l'inférence rapide).

### Couches du backend
`Controller` (routage, DTO, codes HTTP) → `Service` (règles métier, appel HTTP à l'IA, orchestration) → `Repository` (JPA, transactions ACID). Règle d'or : le contrôleur ne parle jamais à la base.

Flux de la recommandation : (1) Spring charge le profil et les thèmes actifs, et lit `v_popular_themes` ; (2) appel `POST /recommend` ; (3) Spring persiste `recommendations` + `recommendation_items` (+ JSON brut) dans une même transaction ; (4) React affiche le top 3.

## 2. Modèle de données (ERD)

Image : `docs/diagrams/erd.png` (et `.svg`).

```mermaid
erDiagram
  users ||--o| candidate_profiles : "possède (1-1)"
  users ||--o{ recommendations : "reçoit"
  recommendations ||--|{ recommendation_items : "contient (top 3)"
  themes ||--o{ recommendation_items : "est recommandé"
  themes ||--o{ theme_keywords : "est décrit par"
  users ||--o{ training_requests : "formule"
  themes ||--o{ training_requests : "est demandé"
  recommendation_items |o--o{ training_requests : "origine"
  recommendation_items ||--o{ recommendation_feedback : "reçoit"
  users ||--o{ recommendation_feedback : "vote"
  themes ||--o{ sessions : "est planifié"
  rooms ||--o{ sessions : "accueille"

  users {
    BIGINT id PK
    VARCHAR email UK
    VARCHAR hashed_password
    VARCHAR role "CANDIDAT ou RESPONSABLE"
    TIMESTAMPTZ created_at
    TIMESTAMPTZ updated_at
  }
  candidate_profiles {
    BIGINT id PK
    BIGINT user_id FK,UK
    TEXT objectives
    TEXT skills
    VARCHAR level
  }
  themes {
    BIGINT id PK
    VARCHAR title UK
    TEXT description
    VARCHAR level
    TEXT prerequisites
    BOOLEAN is_active
    VECTOR embedding "384 dim, optionnel"
  }
  theme_keywords {
    BIGINT id PK
    BIGINT theme_id FK
    VARCHAR keyword "UK avec theme_id"
  }
  recommendations {
    BIGINT id PK
    BIGINT candidate_id FK
    TEXT profile_snapshot
    VARCHAR strategy
    VARCHAR model_version
    VARCHAR status
    INTEGER latency_ms
    JSONB warnings
    JSONB raw_output_json
    TEXT error_message
  }
  recommendation_items {
    BIGINT id PK
    BIGINT recommendation_id FK
    BIGINT theme_id FK
    SMALLINT rank
    REAL score
    JSONB matched_keywords
    TEXT reason
  }
  training_requests {
    BIGINT id PK
    BIGINT candidate_id FK
    BIGINT theme_id FK
    BIGINT recommendation_item_id FK "nullable"
    VARCHAR status
  }
  recommendation_feedback {
    BIGINT id PK
    BIGINT recommendation_item_id FK
    BIGINT user_id FK
    BOOLEAN is_relevant
  }
  rooms {
    BIGINT id PK
    VARCHAR name UK
    INTEGER capacity
    VARCHAR location
  }
  sessions {
    BIGINT id PK
    BIGINT theme_id FK
    BIGINT room_id FK
    TIMESTAMPTZ start_at
    TIMESTAMPTZ end_at
    INTEGER capacity
  }
```

Toutes les tables portent aussi `created_at` et `updated_at` (trigger `set_updated_at`).

### Table qui stocke les sorties de l'IA
`recommendations` (une ligne par appel) : `strategy`, `model_version`, `status`, `latency_ms`, `warnings` et `raw_output_json` (**JSONB**, réponse brute validée par Pydantic, gardée pour audit et rejouabilité). Le top 3 est **éclaté** dans `recommendation_items` (`rank`, `score`, `reason`) pour être requêtable en SQL (historique, statistiques, jointure avec `themes`). `profile_snapshot` fige le profil envoyé, car le profil reste modifiable (US2).

### Justification des cardinalités
| Relation | Cardinalité | Justification |
|---|---|---|
| users – candidate_profiles | 1,1 – 0,1 | Un profil par candidat ; un responsable n'en a pas. `user_id UNIQUE`. |
| users – recommendations | 1,n | Un candidat peut redemander des recommandations à tout moment (historique, US7). |
| recommendations – recommendation_items | 1,3 | Top 3 : `rank` entre 1 et 3, `UNIQUE(recommendation_id, rank)` et `UNIQUE(recommendation_id, theme_id)`. |
| themes – recommendation_items | 1,n | Un thème apparaît dans de nombreux top 3. |
| themes – theme_keywords | 1,n | 1NF : un mot-clé par ligne au lieu d'une liste. |
| users – training_requests – themes | n,m résolue | Un candidat valide plusieurs thèmes, un thème est demandé par plusieurs candidats : table d'association `training_requests` portant son propre statut. `UNIQUE(candidate_id, theme_id)`. |
| recommendation_items – training_requests | 0,1 – n | La demande peut venir d'une reco (traçabilité) ou d'un choix hors reco (NULL). |
| recommendation_items – feedback | 1,n | Un vote par candidat et par reco : `UNIQUE(item, user)` (US10). |
| themes / rooms – sessions | 1,n | Une session = un thème dans une salle sur une période. |

### Règles d'intégrité (politiques de suppression)
- **CASCADE** sur ce qui n'a pas de sens sans le parent : profil, mots-clés, recommandations d'un candidat supprimé, lignes du top 3, votes.
- **RESTRICT** sur `themes` et `rooms` référencés par l'historique ou les sessions : on ne casse pas l'historique. Le « supprimer » de l'US4 est donc une suppression logique (`is_active = false`) si le thème est référencé.
- **SET NULL** sur `training_requests.recommendation_item_id`.
- `CHECK` : rôle, niveau, stratégie, statut, `rank 1..3`, `score -1..1`, `end_at > start_at`, capacités > 0, `raw_output_json` obligatoire si `status = SUCCESS`.
- **Aucun chevauchement de sessions dans une même salle (US9)** : contrainte d'exclusion `EXCLUDE USING gist (room_id WITH =, tstzrange(start_at, end_at) WITH &&)`. Le contrôle capacité session ≤ capacité salle reste dans la couche Service.

### Normalisation (3NF)
- **1NF** : valeurs atomiques ; les mots-clés ont leur table. Seules exceptions assumées : `matched_keywords` et `warnings` (JSONB), sorties IA jamais filtrées en SQL, conservées telles que validées par Pydantic.
- **2NF/3NF** : toute colonne dépend de la clé et d'elle seule ; aucun nom de thème recopié dans l'historique (jointure sur `theme_id`), aucune dépendance transitive.
- **Index** : `LOWER(email)` unique, `(candidate_id, created_at DESC)` pour l'historique, `theme_id` sur les tables de liaison, `keyword`, `(theme_id, start_at)`, HNSW cosinus sur `themes.embedding`.
- **Vue** `v_popular_themes` : alimente le repli `popular_fallback` sans donner de base de données au service IA.
- **Choix des identifiants** : `BIGINT IDENTITY`, alignés sur les `candidate_id` et `theme_id` entiers du contrat JSON.

## 3. Environnement reproductible
- `docker-compose.yml` : `pgvector/pgvector:pg16`, volume `postgres_data`, healthcheck `pg_isready`, Adminer sur le port 8080. `schema.sql` et `seed.sql` sont montés dans `/docker-entrypoint-initdb.d/` (exécutés à la première initialisation).
- Secrets : `.env` ignoré par Git, `.env.example` commité.
- Test : `docker compose ps` doit afficher `healthy`.

## 4. Git
Git Flow simplifié : `main` (production, tags), `develop` (intégration), branches `feature/*`, intégration par Pull Request relue par un pair, Conventional Commits (`feat(db): ...`). Definition of Done : PR relue, tests et CI GitHub Actions verts, critères d'acceptation vérifiés, démo locale via Docker Compose.

## 5. Décisions d'architecture (ADR courts)
| # | Décision | Raison |
|---|---|---|
| 1 | Monolithe modulaire Spring Boot + un seul service IA | Domaine petit ; pas d'Eureka, Gateway ni Kubernetes (Won't Have). |
| 2 | IA sans état, sans accès BD | Testabilité, isolation, contrat Pydantic clair. |
| 3 | Appel synchrone | Inférence < 5 s ; plus simple qu'un mode asynchrone. |
| 4 | Sortie IA en JSONB + colonnes éclatées | Audit (JSONB) et requêtes (colonnes). |
| 5 | Suppression logique des thèmes | Préserve l'historique des recommandations. |
| 6 | pgvector activé, colonne `embedding` optionnelle | Prêt pour mettre en cache les embeddings du catalogue en Séance 3 sans migration lourde. |

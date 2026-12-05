# e-Training Reco

> Projet Fédérateur - 3ème année cycle ingénieur - Développement logiciel fullstack et micro-service IA

**Pitch :** e-Training Reco est une application permettant aux candidats d'un centre de formation de choisir le thème qui leur convient, grâce à une recommandation par similarité sémantique (embeddings) entre leur profil et le catalogue de thèmes.
Un candidat décrit ses objectifs en texte libre ; un micro-service IA (FastAPI) lui renvoie les 3 thèmes les plus adaptés, avec un score et une justification.
L'objectif mesurable est de réduire le temps de choix d'environ 20 minutes à moins d'1 minute.

## Équipe

| Membre | Rôle                           |
|---     |---                             |
| Lakhdar Ibtihel | développeur fullstack |
| Guermazi Mariem | développeuse fullstack |
| Abeda Mohammed Yassine | développeur fullstack |

## Stack technologique

| Couche | Technologie |
|---|---|
| Frontend | React |
| Backend principal | Spring Boot (Java), API REST, JPA/Hibernate, backend modulaire (monolithe modulaire) |
| Micro-service IA | FastAPI (Python), Pydantic, sentence-transformers (modèle multilingue), similarité cosinus |
| Base de données | PostgreSQL 16 |
| Conteneurisation | Docker et Docker Compose |
| CI/CD | GitHub Actions |
| Gestion de code | Git Flow (`main`, `develop`, branches `feature/*`), Pull Requests |

## Architecture

```
React  --->  Spring Boot  --- HTTP/JSON --->  FastAPI (POST /recommend)
                  |
             PostgreSQL 16
```

Le service IA est sans état : Spring Boot lui envoie le profil et les thèmes, puis enregistre le résultat en base.
Les composants Eureka, Gateway et Config Server sont volontairement exclus (voir `docs/fiche_cadrage.md`).

## Prérequis d'installation

Versions recommandées :

- Git 2.40 ou plus
- Docker 24 ou plus, avec Docker Compose v2
- Node.js 20 LTS ou plus (frontend)
- JDK 21 (ou 17 au minimum) et Maven 3.9 ou plus (backend)
- Python 3.11 ou plus (micro-service IA)

## Structure du dépôt

```
.
├── frontend/      application React
├── backend/       API Spring Boot
├── ai-service/    micro-service FastAPI
├── database/      schema.sql, seed.sql, verify.sql (PostgreSQL 16 + pgvector)
├── data/          catalogue de 30 thèmes, profils de test, exemples JSON du contrat IA
├── docs/          fiche de cadrage, backlog, pitch, architecture, diagrammes (ERD, C4)
├── backlog/       User Stories (une par fichier)
├── scripts/       script d'initialisation GitHub
└── .github/       workflows GitHub Actions
```

## Workflow Git

- `main` : version stable, protégée, alimentée uniquement depuis `develop`.
- `develop` : branche d'intégration.
- `feature/<us-id>-<sujet>` : une branche par User Story (ex. `feature/us5-recommend-endpoint`), fusionnée dans `develop` par Pull Request relue par un autre membre.
- La CI GitHub Actions doit être au vert avant toute fusion.

## Documentation

- Fiche de cadrage : [`docs/fiche_cadrage.md`](docs/fiche_cadrage.md)
- Backlog initial (10 User Stories, MoSCoW) : [`docs/backlog.md`](docs/backlog.md)
- Flash-Pitch de 3 minutes (script et questions d'arbitrage) : [`docs/pitch.md`](docs/pitch.md), version PDF : [`docs/pitch.pdf`](docs/pitch.pdf)
- Architecture, ERD et schéma C4 (Séance 2) : [`docs/architecture.md`](docs/architecture.md), images dans [`docs/diagrams/`](docs/diagrams/)
- Préparation de la revue technique H3 : [`docs/revue_technique_h3.md`](docs/revue_technique_h3.md)
- Tableau Kanban : onglet **Projects** du dépôt GitHub

## Démarrage rapide (base de données, Séance 2)

```bash
cp .env.example .env            # adapter le mot de passe
docker compose up -d
docker compose ps               # le service database doit être "healthy"
```

- Adminer : http://localhost:8080 (Système PostgreSQL, serveur `database`, identifiants du `.env`)
- psql : `docker compose exec database psql -U postgres -d etraining_db`
- Vérifications : `docker compose exec -T database psql -U postgres -d etraining_db < database/verify.sql`
- Réinitialiser (rejoue schema et seed) : `docker compose down -v && docker compose up -d`
- Comptes de démo (mot de passe `Password123!`) : `responsable@etraining.example`, `mohammed@example.com`, `sarra@example.com`, `nouveau@example.com`

Le reste du code applicatif sera ajouté au fil des séances (S3 : service IA, S4 : backend, S5 : frontend, S6 : tests et CI/CD, S7 : déploiement) ; la commande `docker compose up --build` démarrera alors toute la pile.

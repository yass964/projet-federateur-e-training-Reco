# Séance 7 : guide pas à pas et liste des changements

## A. État des vérifications (important)

| Élément | Vérifié ? |
|---|---|
| Ruff + 20 tests Python, couverture 90 % | oui |
| Build de production du frontend | oui |
| `schema.sql`, `seed.sql`, `verify.sql` sur PostgreSQL 16 | oui |
| Service IA lancé, vraies requêtes (TF-IDF) | oui |
| Configuration Nginx (SPA + relais `/api`, avec faux backend) | oui |
| Syntaxe des deux fichiers Compose | oui |
| Compilation et tests **Java** | **non** (Maven Central inaccessible) |
| Construction des **images Docker** et lancement de la pile | **non** (Docker Hub inaccessible) |
| Recette `scripts/smoke_test.sh`, déploiement Render, CI GitHub | **non** |
| Modèle MiniLM (mode `full`) | **non** (Hugging Face inaccessible) |

Faites les étapes 1 à 3 **avant le jour de la soutenance**.

## B. Étapes

### 1. Intégrer les fichiers
Décompressez l'archive, copiez son contenu dans votre clone (le dossier `.github` est caché), puis :
```bash
git switch -c feature/s7-deploiement
git add -A
git status          # vérifier que .env n'apparaît pas
git commit -m "feat(devops): conteneurisation, CI et livrables séance 7"
```

### 2. Lancer en local
```bash
cp .env.example .env      # choisir un mot de passe
docker compose up --build
```
Si vous avez déjà un volume PostgreSQL d'une séance précédente, son ancien mot de passe reste valable et les scripts
ne sont pas rejoués. Pour repartir de zéro (**efface les données**) : `docker compose down -v`.

Manque de place ou de temps : dans `.env`, mettre `AI_IMAGE_EMBEDDINGS=lite` et `AI_EMBEDDING_BACKEND=tfidf`.

Puis, dans Git Bash (Windows) ou un terminal : `bash scripts/smoke_test.sh`.

En cas d'échec : `docker compose ps` puis `docker compose logs <service>`.

### 3. Pousser et obtenir la CI verte
```bash
git push -u origin feature/s7-deploiement
```
Pull Request vers `develop`, puis de `develop` vers `main`. Dans `README.md`, remplacez `PROPRIETAIRE` par le
compte GitHub propriétaire du dépôt (2 occurrences). Protégez `main` : Settings > Branches, exiger les jobs
`backend`, `ai-service`, `frontend`, `docker`.

Couverture Java : téléchargez l'artefact `couverture-backend` dans l'onglet Actions et ouvrez `index.html`.
Elle n'a pas encore été mesurée et la CI ne l'impose pas. Le barème demande plus de 70 %.

### 4. Déployer
Suivre [`deploiement_cloud.md`](deploiement_cloud.md), puis mettre l'URL dans le README.

### 5. Mesurer MiniLM (mode `full`)
```bash
docker compose exec ai-service python poc_inference.py --backend sentence-transformers --evaluate
```
Reporter le résultat dans [`ai_benchmark.md`](ai_benchmark.md) (et sur la diapo 8 si souhaité).

### 6. Répéter
Voir [`script_soutenance.md`](script_soutenance.md).

## C. Ce qui a changé

### Fichiers ajoutés
| Fichier | Rôle |
|---|---|
| `backend/Dockerfile` | build Maven, puis JRE 17 Alpine, utilisateur `appuser` |
| `ai-service/Dockerfile` | build des dépendances, puis Python 3.11 slim, `appuser`, sans `--reload` |
| `ai-service/requirements-lite.txt` | dépendances sans PyTorch |
| `frontend/Dockerfile`, `frontend/nginx.conf.template` | build Vite, puis Nginx non-root qui relaie `/api` |
| trois `.dockerignore` | images plus propres, pas de `.env` copié |
| `docker-compose.prod.yml` | 2 réseaux, base non exposée, secrets obligatoires |
| `render.yaml` | déploiement Render |
| `scripts/smoke_test.sh` | recette de bout en bout |
| `ai-service/tests/test_pipeline.py` | 8 tests (cas limites, précision, ligne de commande) |
| `docs/ai_benchmark.md`, `docs/soutenance_slides.pdf`, `docs/script_soutenance.md`, `docs/deploiement_cloud.md` | livrables |
| `docs/diagrams/architecture_prod.svg` | schéma vectoriel à jour (session + CSRF, `/api/v1/analyze`) |

### Fichiers modifiés
| Fichier | Changement | Pourquoi |
|---|---|---|
| `application.yml` | `POSTGRES_HOST`, `PORT`, `CORS_ALLOWED_ORIGINS` (mêmes valeurs par défaut) | dans Docker la base n'est pas sur `localhost` |
| `backend/pom.xml` | plugin JaCoCo | mesurer la couverture |
| `ai-service/requirements.txt` | inclut `requirements-lite.txt` ; pytest et httpx retirés | pas d'outils de test en production |
| `docker-compose.yml` | ajout des 3 services ; Adminer optionnel | toute la pile en une commande |
| `.env.example` | variables IA et production | documentation |
| `.github/workflows/ci.yml` | seuil de couverture, jobs `frontend` et `docker` | prouver que tout démarre |
| `README.md` | badge, schéma, installation, production ; port Adminer corrigé (8086) | livrable |
| `.gitignore` | fichiers de couverture | propreté |

Aucun fichier source Java, JavaScript ou Python de l'application n'a été modifié.

## D. Écarts à connaître
- La consigne parle de **Next.js** et d'un backend Python ; votre projet utilise **React/Vite** et **Spring Boot**.
  Votre pile a été conservée : expliquez-le au jury.
- Durée : 10 + 2 min (consigne et slides) contre 7 + 5 min (fiche de cadrage). À confirmer.
- La consigne pénalise une démo en local, la grille des slides accepte « Docker Compose ou en ligne » : visez l'URL publique.
- La « demande de formation » (Must Have 3) et la gestion du catalogue (Must Have 1) existent en base mais n'ont
  pas d'API ni d'écran. Ne les présentez pas comme terminées.
- `docs/architecture.md` et l'ancien schéma C4 mentionnent encore JWT et `/api/recommendations`.

#!/usr/bin/env bash
# Publie le travail de la Séance 2 sur GitHub via une branche + Pull Request vers develop.
# Utilisation : depuis la racine d'un clone de yass964/projet-federateur-e-training-Reco,
# après avoir copié les fichiers de cette archive par-dessus le clone.
set -euo pipefail
git checkout develop && git pull
git checkout -b feature/s2-database-architecture
git add -A
git commit -m "feat(db): add PostgreSQL schema, seed, docker compose, dataset and architecture docs (S2)"
git push -u origin feature/s2-database-architecture
command -v gh >/dev/null && gh pr create --base develop --title "S2 : architecture, ERD, Docker et base de données" \
  --body "ERD 3NF (10 tables), schéma C4, docker-compose PostgreSQL 16 + pgvector, schema.sql, seed.sql, data/ et docs/architecture.md." \
  || echo "Ouvrir la Pull Request vers develop depuis GitHub."

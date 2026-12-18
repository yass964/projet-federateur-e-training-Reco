#!/usr/bin/env bash
# Publie le travail de la Séance 3 (PoC IA) sur GitHub via une branche + Pull Request vers develop.
# Utilisation : depuis la racine du clone, après avoir copié les fichiers de l'archive par-dessus.
set -euo pipefail
git checkout develop && git pull
git checkout -b feature/s3-ai-poc
git add ai-service data docs scripts README.md .env.example
git status --short
git commit -m "feat(ai): add PoC inference script with Pydantic validation, latency metrics and edge cases (S3)"
git push -u origin feature/s3-ai-poc
command -v gh >/dev/null && gh pr create --base develop --title "S3 : PoC du micro-service IA (embeddings + Pydantic)" \
  --body "Script autonome ai-service/poc_inference.py : pipeline en 4 étapes, contrat POST /recommend validé par Pydantic, latence mesurée, 8 cas limites, évaluation top-3. Guide de démo : docs/demo_poc_s3.md." \
  || echo "Ouvrir la Pull Request vers develop depuis GitHub."

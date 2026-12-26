# Déploiement sur Render (HTTPS)

Le fichier `render.yaml` décrit la base et les 3 services. Le code doit d'abord être poussé sur GitHub.

1. Créer un compte sur render.com et le relier au dépôt GitHub.
2. **New > Blueprint**, choisir le dépôt et la branche `main`. Laisser vides les variables demandées, puis appliquer.
3. Noter les 3 URL publiques (ex. `https://etraining-ai.onrender.com`).
4. Renseigner, sans « / » final, puis redéployer les services concernés :
   - backend : `AI_SERVICE_URL` = URL de l'IA, `CORS_ALLOWED_ORIGINS` = URL du frontend ;
   - frontend : `BACKEND_URL` = URL du backend.
5. Initialiser la base **une seule fois**, avec l'« External Database URL » affichée par Render :
   ```bash
   psql "<EXTERNAL_DATABASE_URL>" -v ON_ERROR_STOP=1 -f database/schema.sql
   psql "<EXTERNAL_DATABASE_URL>" -v ON_ERROR_STOP=1 -f database/seed.sql
   ```
6. Recette : `bash scripts/smoke_test.sh https://<url-du-frontend>`.
7. Reporter l'URL du frontend dans le `README.md`.

## Points d'attention (offre gratuite)
- Un service web gratuit (512 Mo de RAM) s'endort après 15 min sans trafic et met environ 1 min à repartir :
  **ouvrir les 3 URL 5 minutes avant la soutenance**, IA et backend compris (`/health`).
- La base gratuite expire 30 jours après sa création.
- L'IA tourne en TF-IDF (PyTorch ne tient pas confortablement dans 512 Mo). À dire au jury.
- L'IA et le backend ont leur propre URL publique ; l'IA n'a pas d'authentification (limite à assumer).
- `seed.sql` crée des comptes de démo à mot de passe public : acceptable pour une démo sans données réelles,
  sinon changer les mots de passe ou supprimer ces comptes.

Référence : https://render.com/docs/free

# e-Training Reco — Frontend

Interface React responsive avec création de compte, connexion et recommandations personnalisées via l’API Spring Boot.

## Démarrer

Node.js 20.19+ ou 22.12+ est requis par Vite.

Depuis le dossier `frontend` :

```bash
npm install
npm run dev
```

Ouvrir [http://localhost:3000](http://localhost:3000). L’API Spring Boot et PostgreSQL doivent être disponibles pour créer un compte ou se connecter. En développement, Vite relaie automatiquement `/api` vers `http://localhost:8000`.

La cible du proxy de développement peut être remplacée avec `VITE_API_PROXY_TARGET`. Pour appeler directement une API hébergée sur une autre origine, définir `VITE_API_URL` (par exemple `VITE_API_URL=https://api.exemple.com`) et autoriser l’origine du frontend dans `cors.allowed-origins`. L’inscription et la connexion ouvrent une session HTTP sécurisée protégée contre les requêtes CSRF. Les analyses envoient uniquement les objectifs, compétences et niveau ; l’identité candidat est dérivée du compte connecté par le backend.

Pour une base existante, appliquer une fois `database/migrations/V2__candidate_names.sql` avant de redémarrer le backend. Pour une base neuve, le schéma et les données de démonstration incluent déjà les champs prénom/nom.

## Production

```bash
npm run build
npm run preview
```

Pour héberger le frontend sur une autre origine, ajouter cette origine à `cors.allowed-origins` dans la configuration Spring Boot ; les requêtes avec cookies de session doivent rester autorisées.

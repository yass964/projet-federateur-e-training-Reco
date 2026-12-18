# Jeu de données pour la brique IA (Séance 3)

| Fichier | Contenu |
|---|---|
| `themes_catalog.csv` | Catalogue de 30 thèmes (titre, description, niveau, prérequis, mots-clés ; US3 exige au moins 30). |
| `theme_keywords.csv` | Mots-clés éclatés (1 ligne par mot-clé), chargés aussi par `database/seed.sql`. |
| `profiles_test.csv` | 25 profils synthétiques : 24 étiquetés (`expected_theme_ids` = thèmes acceptables dans le top 3) et 1 profil vide (`popular_fallback`). Base du script de précision top-3 (US8, objectif ≥ 70 %). |
| `recommend_request_example.json` | Exemple de requête Spring Boot vers `POST /recommend`. |
| `recommend_response_example.json` | Réponse nominale (`embedding_similarity`). |
| `recommend_response_fallback_example.json` | Réponse du cas profil vide (`popular_fallback` + `warnings`). |
| `edge_cases/` | Entrées volontairement dégradées pour la démonstration des cas limites du PoC (`poc_inference.py --edge-cases`) : fichier vide, JSON corrompu, niveau hors contrat, catalogue vide. |

Données rédigées par l'équipe (catalogue) et synthétiques (profils). Le catalogue pourra être enrichi par un dataset public de cours (Kaggle).

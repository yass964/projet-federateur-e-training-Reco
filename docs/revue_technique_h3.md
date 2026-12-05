# Revue technique H3 : script de 4 minutes + préparation

## Avant de passer (fenêtres ouvertes)
1. `docs/diagrams/erd.png` (ou le Mermaid rendu sur GitHub).
2. Terminal : `docker compose ps` (statut `healthy`).
3. Adminer http://localhost:8080 (Système : PostgreSQL, serveur : `database`) ou `psql`.
4. Arborescence du dépôt sur la branche `develop`.

## Minutes 1-2 : ERD
« Notre base compte 10 tables en 3NF. Le cœur MVP : `users`, `candidate_profiles` (1-1), `themes` avec `theme_keywords` (1NF), puis `recommendations` qui stocke chaque appel à l'IA : stratégie, version du modèle, latence, avertissements et la réponse brute en JSONB. Le top 3 est éclaté dans `recommendation_items` avec rang, score et justification, pour pouvoir l'interroger en SQL. `training_requests` résout la relation n,m candidat-thème et garde le lien vers la recommandation d'origine. Les tables `rooms`, `sessions` et `recommendation_feedback` couvrent les US9 et US10 : le chevauchement de sessions est interdit par une contrainte d'exclusion. L'IA est isolée : FastAPI n'accède pas à la base, Spring Boot lui envoie profil et thèmes et persiste la réponse. »

## Minute 3 : démo Docker
```bash
cp .env.example .env
docker compose up -d
docker compose ps                      # healthy
docker compose exec database psql -U postgres -d etraining_db -f /dev/stdin < database/verify.sql
```
Montrer ensuite Adminer : tables, `recommendations.raw_output_json`.

## Minute 4 : questions probables
| Question | Réponse |
|---|---|
| Pourquoi `recommendation_items` séparée du JSONB ? | JSONB = audit fidèle de la sortie IA ; colonnes éclatées = requêtes et intégrité (FK vers `themes`, unicité du rang). |
| Pourquoi RESTRICT sur `themes` ? | Supprimer un thème ne doit pas effacer l'historique ; suppression logique `is_active`. |
| Où est la relation n,m ? | candidat-thème via `training_requests` (porte un statut propre). |
| Pourquoi des mots-clés dans une table ? | 1NF : valeur atomique, recherche par index. |
| Que se passe-t-il si l'IA est indisponible ? | La ligne `recommendations` passe en `status = FAILED` avec `error_message`, sans JSON brut (contrainte `ck_reco_output`). |
| Comment gérer le profil vide ? | Stratégie `popular_fallback` : Spring envoie les ids de `v_popular_themes`, avertissement dans `warnings`. |
| À quoi sert pgvector si l'IA est sans état ? | Colonne `embedding` optionnelle (cache des embeddings du catalogue), non requise pour le MVP. |
| Pourquoi BIGINT et pas UUID ? | Alignement avec les ids entiers du contrat JSON ; pas d'exposition sensible. |

## Checklist notation (/20)
- [ ] ERD : PK/FK, types stricts, 3NF (6)
- [ ] Table(s) IA : score, model_version, latence, JSONB (5)
- [ ] `docker compose up -d` + `ps` healthy + connexion (4)
- [ ] Git : main/develop, `.env` ignoré, `.env.example`, README (3)
- [ ] Vocabulaire et justification des cardinalités (2)

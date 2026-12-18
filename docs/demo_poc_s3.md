# Démonstration live du PoC IA (Séance 3)

Démo notée de 4 minutes (grille : inférence live /6, validation Pydantic /5, cas limite /4, latence /3, code /2).
Script démontré : [`ai-service/poc_inference.py`](../ai-service/poc_inference.py).

## 1. Préparation (avant la séance)

```bash
python -m venv .venv
.venv\Scripts\activate                 # Windows (macOS/Linux : source .venv/bin/activate)
pip install pydantic python-dotenv numpy scikit-learn sentence-transformers
cd ai-service
python poc_inference.py --evaluate     # 1er lancement : télécharge le modèle (~470 Mo), à faire AVANT la démo
```

Checklist :
- [ ] La bannière affiche `Moteur : sentence-transformers` (si elle affiche `tfidf`, le modèle n'est pas chargé : voir le message `[INFO]`).
- [ ] Console nettoyée, police agrandie, terminal ouvert dans `ai-service/`.
- [ ] Relever vos chiffres avec `--evaluate` (précision top-3, latence moyenne et maximale) et les noter pour la défense.
- [ ] Fichiers sources prêts à être montrés : `data/themes_catalog.csv` et `data/profiles_test.csv`.

## 2. Déroulé des 4 minutes

| Temps | Action | Commande | À dire |
|---|---|---|---|
| 0:00 - 0:30 | Donnée source | ouvrir `data/profiles_test.csv` (profil P01) et `data/themes_catalog.csv` | « 30 thèmes rédigés par l'équipe, 25 profils synthétiques étiquetés. P01 : *Je veux développer des API REST pour une banque*. » |
| 0:30 - 2:30 | Exécution nominale | `python poc_inference.py` | Montrer les 3 profils (P01, P04, P11) : JSON validé, top 3 avec score, mots-clés et raison, `latency_ms`. Commenter la latence relevée face au budget de 5 s (chiffres de votre `--evaluate`), et le chargement du modèle fait une seule fois, hors latence. Le 1er appel inclut l'indexation du catalogue. |
| 2:30 - 3:30 | Cas limites | `python poc_inference.py --edge-cases 1 4 6` | Profil vide (repli `popular_fallback` + avertissement), niveau hors contrat (erreur Pydantic explicite), JSON corrompu (erreur gérée). Pendant la répétition, `--edge-cases` complet doit afficher « 8/8 cas limites traités sans plantage ». |
| 3:30 - 4:00 | Questions | | Voir section 5. |

## 3. Architecture du script (4 étapes du pipeline)

| Étape | Code | Ce qu'elle garantit |
|---|---|---|
| 1. Ingestion et prétraitement | `clean_text`, `has_content`, `load_json_request`, `load_catalogue` | Nettoyage des caractères de contrôle, troncature à 2000 caractères, profil vide ou sans mot détecté, fichier vide ou corrompu |
| 2. Inférence | `SentenceTransformerBackend` (principal), `TfidfBackend` (repli hors ligne), `Recommender.recommend` | Embeddings multilingues normalisés, similarité cosinus, top 3, seuil de confiance |
| 3. Validation structurée | `RecommendRequest`, `AIAnalysisResult`, `AIErrorResult` (Pydantic) | Scores entre 0 et 1, tri décroissant, pas de doublon, avertissement obligatoire en repli, `theme_id` renvoyé forcément présent dans le catalogue |
| 4. Métriques et audit | `time.perf_counter()`, `model_version`, `warnings` | `latency_ms` dans la sortie (colonne `recommendations.latency_ms`), avertissement si le budget de 5 s est dépassé |

Principe de sûreté : `safe_recommend` ne laisse jamais remonter d'exception. Le résultat est soit un `AIAnalysisResult`, soit un `AIErrorResult` explicite (`error_code` et `message`).

## 4. Configuration (variables d'environnement)

Toutes optionnelles, lues depuis `.env` (voir `.env.example`). Aucune clé d'API : le modèle est local.

| Variable | Défaut | Rôle |
|---|---|---|
| `AI_EMBEDDING_BACKEND` | `auto` | `auto`, `sentence-transformers` ou `tfidf` (hors ligne) |
| `AI_MODEL_NAME` | `sentence-transformers/paraphrase-multilingual-MiniLM-L12-v2` | Modèle d'embeddings (384 dimensions, comme `themes.embedding`) |
| `AI_MODEL_VERSION` | `minilm-multilingual-v1` | Valeur de `model_version` dans la réponse |
| `AI_MIN_SCORE` | 0.15 (embeddings), 0.10 (TF-IDF) | Score maximal minimal ; en dessous, repli `popular_fallback` |
| `AI_MAX_INPUT_CHARS` | 2000 | Longueur maximale d'un champ de profil |
| `AI_LATENCY_BUDGET_MS` | 5000 | Budget de latence (objectif projet : moins de 3 s pour US6) |

## 5. Questions probables

- **Correspondance avec les 4 cas limites du cours.** Entrée vide ou bruitée : cas 1, 2, 5, 6. Dépassement de contexte : cas 3 (troncature à 2000 caractères). Latence anormale : budget de latence et avertissement. Réponse non structurée : sans objet ici, il n'y a pas de LLM générant du texte ; la sortie est construite par le code puis validée par Pydantic, et un garde-fou refuse tout `theme_id` inconnu.
- **Pourquoi pas de clé d'API ?** Le modèle tourne en local : coût nul par requête, aucune donnée candidat envoyée à un tiers, et la démo ne dépend pas d'un réseau.
- **Pourquoi la latence est-elle si basse ?** Le modèle est chargé une fois au démarrage ; chaque requête encode seulement le profil, et l'index des thèmes est mis en cache. Le premier appel inclut l'indexation du catalogue.
- **Comment est choisi le seuil de confiance ?** Il se règle avec `--evaluate` en observant les scores des profils pertinents et hors sujet ; il évite de recommander au hasard quand aucun thème ne ressemble au profil.
- **Pourquoi Pydantic ?** Échec immédiat si un champ manque ou sort des bornes, schéma identique à celui que FastAPI exposera en Séance 4.
- **Pourquoi un moteur TF-IDF de repli ?** Pour exécuter le PoC et les tests sans téléchargement de modèle (poste hors ligne, intégration continue). Il n'est pas le moteur de production.
- **Limite à reconnaître.** Les profils de test sont rédigés par l'équipe à partir du catalogue : la précision mesurée est un indicateur favorable. Un jeu de profils écrits par des tiers donnerait une évaluation plus exigeante.

## 6. Commandes utiles

```bash
python poc_inference.py --profile P07 P14          # profils précis
python poc_inference.py --input ../data/recommend_request_example.json   # requête au format du contrat
python poc_inference.py --backend tfidf            # forcer le moteur hors ligne
```

**Priorité MoSCoW :** Must Have  
**Module :** FastAPI / IA

## User Story

En tant que backend Spring Boot, je souhaite appeler un endpoint POST /recommend, afin d'obtenir le top 3 des thèmes les plus proches d'un profil.

## Critères d'acceptation

- [ ] La réponse respecte le schéma JSON Pydantic (candidate_id, strategy, recommendations, warnings, model_version).
- [ ] Le top 3 est trié par score de similarité cosinus décroissant, avec matched_keywords et reason.
- [ ] Pour un profil vide, strategy vaut popular_fallback et warnings contient un avertissement.
- [ ] Une entrée invalide renvoie une erreur 422 ; le service est sans état.

## Definition of Done

- [ ] Pull Request relue vers `develop`
- [ ] Tests passants et CI au vert
- [ ] Démontrable en local (Docker Compose)

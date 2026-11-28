**Priorité MoSCoW :** Must Have  
**Module :** React

## User Story

En tant que candidat, je souhaite voir mes 3 thèmes recommandés avec un score et une justification, afin de choisir ma formation en moins d'une minute.

## Critères d'acceptation

- [ ] Le bouton « Obtenir mes recommandations » déclenche le flux React > Spring Boot > FastAPI.
- [ ] Chaque carte affiche le nom du thème, le score en pourcentage et la justification.
- [ ] En cas de popular_fallback, un avertissement est visible dans l'interface.
- [ ] La réponse s'affiche en moins de 3 secondes en conditions normales.

## Definition of Done

- [ ] Pull Request relue vers `develop`
- [ ] Tests passants et CI au vert
- [ ] Démontrable en local (Docker Compose)

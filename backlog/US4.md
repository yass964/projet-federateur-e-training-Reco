**Priorité MoSCoW :** Must Have  
**Module :** Thème

## User Story

En tant que responsable pédagogique, je souhaite créer, modifier et supprimer des thèmes, afin de maintenir le catalogue à jour.

## Critères d'acceptation

- [ ] Les opérations CRUD sont réservées au rôle « responsable » (un candidat reçoit une erreur 403).
- [ ] Titre, description, niveau, prérequis et mots-clés sont obligatoires.
- [ ] Un thème créé ou modifié est pris en compte dès la recommandation suivante.

## Definition of Done

- [ ] Pull Request relue vers `develop`
- [ ] Tests passants et CI au vert
- [ ] Démontrable en local (Docker Compose)

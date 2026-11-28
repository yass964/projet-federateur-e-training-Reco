**Priorité MoSCoW :** Must Have  
**Module :** Authentification

## User Story

En tant que candidat, je souhaite créer un compte et me connecter, afin d'accéder à mon espace personnel.

## Critères d'acceptation

- [ ] Un email valide et un mot de passe d'au moins 8 caractères permettent de créer un compte.
- [ ] Un email déjà utilisé est refusé avec un message d'erreur clair.
- [ ] Une connexion réussie ouvre l'espace candidat ; un échec affiche une erreur sans révéler quel champ est faux.

## Definition of Done

- [ ] Pull Request relue vers `develop`
- [ ] Tests passants et CI au vert
- [ ] Démontrable en local (Docker Compose)

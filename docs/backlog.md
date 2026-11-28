# Backlog initial - e-Training Reco

10 User Stories au format « En tant que [rôle], je souhaite [action], afin de [bénéfice] », priorisées MoSCoW, avec critères d'acceptation vérifiables. Chaque story correspond à une issue GitHub (voir `scripts/setup_github.sh`) suivie dans le tableau Kanban de l'onglet Projects.

| ID | User Story | Priorité | Module |
|---|---|---|---|
| US1 | Inscription et connexion du candidat | Must Have | Authentification |
| US2 | Saisie du profil en texte libre | Must Have | Candidat |
| US3 | Consultation du catalogue de thèmes | Must Have | Thème |
| US4 | Gestion du catalogue par le responsable | Must Have | Thème |
| US5 | Micro-service IA de recommandation | Must Have | FastAPI / IA |
| US6 | Affichage du top 3 dans l'interface | Must Have | React |
| US7 | Historique des recommandations et demande de formation | Must Have | Persistance |
| US8 | Évaluation de la qualité du modèle | Should Have | IA / Qualité |
| US9 | Planification des sessions et des salles | Should Have | Session / Salle |
| US10 | Retour du candidat sur la pertinence | Could Have | Recommandation |


## Must Have

### US1 - Inscription et connexion du candidat

**Priorité :** Must Have  |  **Module :** Authentification

> En tant que candidat, je souhaite créer un compte et me connecter, afin d'accéder à mon espace personnel.

**Critères d'acceptation :**

- [ ] Un email valide et un mot de passe d'au moins 8 caractères permettent de créer un compte.
- [ ] Un email déjà utilisé est refusé avec un message d'erreur clair.
- [ ] Une connexion réussie ouvre l'espace candidat ; un échec affiche une erreur sans révéler quel champ est faux.

### US2 - Saisie du profil en texte libre

**Priorité :** Must Have  |  **Module :** Candidat

> En tant que candidat, je souhaite décrire mes objectifs et mes compétences en texte libre, afin d'obtenir des recommandations adaptées à mon niveau.

**Critères d'acceptation :**

- [ ] Le formulaire contient les champs objectifs, compétences et niveau.
- [ ] Le profil est enregistré en base PostgreSQL et reste modifiable.
- [ ] Un profil vide est accepté et déclenche le cas « nouveau candidat » (US5).

### US3 - Consultation du catalogue de thèmes

**Priorité :** Must Have  |  **Module :** Thème

> En tant que candidat, je souhaite parcourir le catalogue de thèmes, afin de connaître l'offre de formation du centre.

**Critères d'acceptation :**

- [ ] La liste affiche le titre, le niveau, les prérequis et les mots-clés de chaque thème.
- [ ] Le détail d'un thème affiche sa description complète.
- [ ] Le catalogue initial contient au moins 30 thèmes.

### US4 - Gestion du catalogue par le responsable

**Priorité :** Must Have  |  **Module :** Thème

> En tant que responsable pédagogique, je souhaite créer, modifier et supprimer des thèmes, afin de maintenir le catalogue à jour.

**Critères d'acceptation :**

- [ ] Les opérations CRUD sont réservées au rôle « responsable » (un candidat reçoit une erreur 403).
- [ ] Titre, description, niveau, prérequis et mots-clés sont obligatoires.
- [ ] Un thème créé ou modifié est pris en compte dès la recommandation suivante.

### US5 - Micro-service IA de recommandation

**Priorité :** Must Have  |  **Module :** FastAPI / IA

> En tant que backend Spring Boot, je souhaite appeler un endpoint POST /recommend, afin d'obtenir le top 3 des thèmes les plus proches d'un profil.

**Critères d'acceptation :**

- [ ] La réponse respecte le schéma JSON Pydantic (candidate_id, strategy, recommendations, warnings, model_version).
- [ ] Le top 3 est trié par score de similarité cosinus décroissant, avec matched_keywords et reason.
- [ ] Pour un profil vide, strategy vaut popular_fallback et warnings contient un avertissement.
- [ ] Une entrée invalide renvoie une erreur 422 ; le service est sans état.

### US6 - Affichage du top 3 dans l'interface

**Priorité :** Must Have  |  **Module :** React

> En tant que candidat, je souhaite voir mes 3 thèmes recommandés avec un score et une justification, afin de choisir ma formation en moins d'une minute.

**Critères d'acceptation :**

- [ ] Le bouton « Obtenir mes recommandations » déclenche le flux React > Spring Boot > FastAPI.
- [ ] Chaque carte affiche le nom du thème, le score en pourcentage et la justification.
- [ ] En cas de popular_fallback, un avertissement est visible dans l'interface.
- [ ] La réponse s'affiche en moins de 3 secondes en conditions normales.

### US7 - Historique des recommandations et demande de formation

**Priorité :** Must Have  |  **Module :** Persistance

> En tant que candidat, je souhaite valider un thème et retrouver mes recommandations passées, afin de suivre mon parcours de formation.

**Critères d'acceptation :**

- [ ] Chaque recommandation est persistée (candidat, date, stratégie, scores, version du modèle).
- [ ] La validation d'un thème crée une demande de formation en base.
- [ ] L'historique est consultable depuis l'espace candidat.


## Should Have

### US8 - Évaluation de la qualité du modèle

**Priorité :** Should Have  |  **Module :** IA / Qualité

> En tant qu'équipe projet, je souhaite mesurer la précision top-3 sur des profils étiquetés, afin de prouver la valeur ajoutée de l'IA.

**Critères d'acceptation :**

- [ ] Un jeu de 20 à 30 profils synthétiques étiquetés est versionné dans le dépôt.
- [ ] Un script reproductible calcule la précision top-3 ; l'objectif est d'au moins 70 %.
- [ ] Le résultat est documenté dans le README.

### US9 - Planification des sessions et des salles

**Priorité :** Should Have  |  **Module :** Session / Salle

> En tant que responsable pédagogique, je souhaite planifier des sessions par thème et par salle, afin d'organiser les formations.

**Critères d'acceptation :**

- [ ] Une session est liée à un thème, une salle, des dates et une capacité.
- [ ] Deux sessions en conflit dans la même salle sont refusées.
- [ ] Le candidat voit les sessions disponibles pour le thème qu'il a validé.


## Could Have

### US10 - Retour du candidat sur la pertinence

**Priorité :** Could Have  |  **Module :** Recommandation

> En tant que candidat, je souhaite indiquer si une recommandation m'a semblé pertinente, afin d'aider l'équipe à améliorer le modèle.

**Critères d'acceptation :**

- [ ] Chaque carte de recommandation propose un vote pertinent / non pertinent.
- [ ] Le vote est enregistré en base et lié à la recommandation.
- [ ] Un candidat ne peut voter qu'une fois par recommandation.


## Won't Have

Paiement en ligne, Gateway / Eureka / Config Server, architecture micro-services distribuée, Kubernetes, application mobile native, réentraînement ou fine-tuning d'un modèle.


## Definition of Done

Code relu via Pull Request vers `develop`, tests passants, CI GitHub Actions au vert, critères d'acceptation vérifiés, fonctionnalité démontrable en local avec Docker Compose.

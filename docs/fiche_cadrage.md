# Fiche de cadrage - e-Training Reco

Projet Fédérateur d'Ingénierie Logicielle - 3ème année cycle ingénieur - Séance 1 : idéation, cadrage fonctionnel et validation du sujet

## 1. Identité du projet

| Rubrique | Contenu |
|---|---|
| **Nom du projet** | e-Training Reco |
| **Origine** | Nouveau projet from scratch (pas de réutilisation d'un projet N-1) |
| **Pitch en 1 phrase** | **e-Training Reco** : une application permettant aux **candidats d'un centre de formation** de **choisir le thème de formation qui leur convient** grâce à **une recommandation par similarité sémantique (embeddings) entre leur profil et le catalogue de thèmes** afin de **réduire le temps de choix d'environ 20 minutes à moins d'1 minute** (objectif mesuré sur un jeu de profils de test). |

### Équipe et rôles

| Membre | Rôle |
|---|---|
| Lakhdar Ibtihel | Lead IA (micro-service FastAPI, embeddings, évaluation) |
| Guermazi Mariem | Lead Backend et base de données (Spring Boot, PostgreSQL) |
| Abeda Mohammed Yassine | Lead Frontend et DevOps (React, Docker, CI/CD) |

Les trois membres sont développeurs fullstack ; chaque lead est responsable de son domaine et relit les Pull Requests des autres.

## 2. Problématique métier et personas

**Problème concret résolu.** Un centre de formation propose 30 à 50 thèmes. Le candidat doit lire toutes les descriptions, ne sait pas quel thème correspond à son niveau et à ses objectifs, et choisit au hasard ou demande conseil au responsable pédagogique. Conséquences : thème inadapté (trop facile, trop difficile ou hors sujet), abandons, et temps perdu du gestionnaire qui répète les mêmes conseils.

**Persona primaire.** Mohammed, 23 ans, développeur junior, qui veut monter en compétences. Il décrit ses objectifs en texte libre (« je veux développer des API REST pour une banque ») mais ne sait pas quel thème du catalogue lui correspond.

**Persona secondaire.** Le responsable pédagogique, qui gère les thèmes, les sessions et les salles.

## 3. Composante micro-service IA

### Pourquoi l'IA apporte une vraie plus-value

Les objectifs du candidat et les descriptions des thèmes sont du texte libre. Un filtre SQL ou une recherche par mots-clés échoue sur les synonymes, le mélange français/anglais et les formulations vagues (« applications mobiles » doit retrouver « Flutter »). Les embeddings comparent le **sens** des textes. La recommandation est persistée en base, justifiée (mots-clés en correspondance) et mesurable (précision top-3 sur des profils étiquetés, objectif d'au moins 70 %).

### Source des données d'entrée

- Catalogue de 30 à 50 thèmes rédigé par l'équipe (titre, description, niveau, prérequis, mots-clés), enrichi si besoin par un dataset public de cours (Kaggle).
- 20 à 30 profils candidats synthétiques étiquetés par l'équipe (jeu d'évaluation).
- Profils saisis par les candidats dans l'application.

### Modèle et approche

Archétype : **RAG** (partie « retrieval » uniquement, sans génération de texte). Recherche sémantique par embeddings avec un modèle sentence-transformers multilingue (ex. `paraphrase-multilingual-MiniLM-L12-v2`), similarité cosinus et seuil de confiance. Aucun réentraînement de modèle.

**Cas limite :** nouveau candidat sans historique ou profil vide. Le service se replie sur les thèmes les plus populaires et affiche un avertissement dans l'interface.

### Format de sortie (JSON validé par Pydantic)

```json
{
  "candidate_id": 42,
  "strategy": "embedding_similarity",
  "recommendations": [
    {
      "theme_id": 7,
      "theme_name": "API REST avec Spring Boot",
      "score": 0.82,
      "matched_keywords": ["api", "spring", "rest"],
      "reason": "Votre objectif mentionne les API REST et Java."
    }
  ],
  "warnings": [],
  "model_version": "minilm-multilingual-v1"
}
```

`strategy` vaut `embedding_similarity` (cas nominal) ou `popular_fallback` (cas limite).

## 4. Architecture technique

| Couche | Choix |
|---|---|
| Frontend | React |
| Backend principal | Spring Boot (Java), un seul backend organisé en modules (candidat, formateur, thème, session, salle, recommandation) |
| Micro-service IA | FastAPI (Python), sans état, endpoints `POST /recommend` et `GET /health` |
| Persistance | PostgreSQL 16 (Docker) |
| Organisation | Git Flow, Docker Compose, CI GitHub Actions. Projet existant réutilisé : non. |

**Flux principal :** React, puis Spring Boot (charge le profil et les thèmes), puis FastAPI `POST /recommend` (embeddings et similarité cosinus), puis Spring Boot (enregistre le résultat) et React (affiche le top 3 avec score et justification).

### Décisions d'architecture

- **Backend principal en monolithe modulaire** plutôt qu'en micro-services : le domaine est petit et fortement lié, il n'y a aucun besoin de scalabilité indépendante, et le périmètre doit rester réaliste pour 7 séances. Les modules pourront être extraits plus tard si le projet grandit.
- **Seule la brique IA est isolée**, car elle a un runtime différent (Python), un cycle de vie propre et ne nécessite aucune base de données.
- **Pas d'Eureka, de Gateway ni de Config Server** : un seul service IA à une adresse fixe (résolue par Docker Compose) ; React ne parle qu'à Spring Boot.
- **Tolérance aux pannes :** Spring Boot applique un timeout et un repli (`popular_fallback`) si le service IA est indisponible.

## 5. Périmètre fonctionnel (MVP MoSCoW)

| Priorité | Fonctionnalité |
|---|---|
| **Must Have 1** | Inscription du candidat et saisie de son profil (objectifs et compétences en texte libre), consultation et gestion du catalogue de thèmes. |
| **Must Have 2** | Recommandation IA : Spring Boot appelle FastAPI, qui retourne le top 3 des thèmes en JSON, affiché dans React avec score et justification (cas nominal et cas du nouveau candidat). |
| **Must Have 3** | Persistance PostgreSQL de l'historique des recommandations et du choix de thème du candidat (demande de formation). |
| **Should Have** | Évaluation de la précision top-3 sur des profils étiquetés ; planification des sessions et des salles. |
| **Could Have** | Retour du candidat sur la pertinence d'une recommandation. |
| **Won't Have (exclu pour 7 semaines)** | Paiement en ligne, Gateway / Eureka / Config Server et architecture micro-services distribuée, Kubernetes, application mobile native, réentraînement ou fine-tuning d'un modèle. |

Le détail des 10 User Stories et de leurs critères d'acceptation est dans [`backlog.md`](backlog.md).

## 6. Retours du Flash-Pitch (Heure 3)

| Verdict de l'enseignant | Validé / Réajustement requis (48 h) / Refusé : **à compléter après le pitch** |
|---|---|
| **Note de séance** | ... / 20 |

| N° | Retour formulé par l'enseignant | Décision de l'équipe | Section de la fiche modifiée |
|---|---|---|---|
| 1 | *à compléter* | *à compléter* | *à compléter* |
| 2 | *à compléter* | *à compléter* | *à compléter* |
| 3 | *à compléter* | *à compléter* | *à compléter* |

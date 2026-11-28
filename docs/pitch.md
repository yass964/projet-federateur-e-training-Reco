# Flash-Pitch (3 minutes) - e-Training Reco

**Phrase de pitch :** e-Training Reco est une application permettant aux candidats d'un centre de formation de choisir le thème qui leur convient, grâce à une recommandation par similarité sémantique (embeddings) entre leur profil et le catalogue, afin de réduire le temps de choix d'environ 20 minutes à moins d'1 minute.

Version mise en page : [`pitch.pdf`](pitch.pdf)

| Minute | Contenu | Intervenant |
|---|---|---|
| 0:00 - 1:00 | Le problème et la cible | Ibtihel |
| 1:00 - 2:00 | L'application et la touche IA | Mariem |
| 2:00 - 3:00 | Le MVP et l'organisation | Yassine |

## Minute 1 : le problème et la cible (Ibtihel)

« Un centre de formation propose 30 à 50 thèmes. Pour choisir, le candidat doit lire toutes les descriptions, sans savoir lequel correspond à son niveau et à ses objectifs. Résultat : il choisit au hasard ou demande conseil au responsable pédagogique, qui répète toujours les mêmes explications. On observe des thèmes inadaptés, des abandons et du temps perdu, environ 20 minutes par candidat.

Prenons Mohammed, 23 ans, développeur junior. Il écrit : *« je veux développer des API REST pour une banque »*, mais il ne sait pas quel thème du catalogue lui correspond. Notre second utilisateur est le responsable pédagogique, qui gère les thèmes, les sessions et les salles. »

## Minute 2 : l'application et la touche IA (Mariem)

« e-Training Reco gère les candidats, le catalogue, les sessions et les salles, et ajoute une recommandation intelligente.

Pourquoi l'IA ? Parce que les objectifs et les descriptions sont du texte libre : un filtre SQL ou une recherche par mots-clés échoue sur les synonymes. *« Applications mobiles »* doit retrouver *« Flutter »*. Nous utilisons des embeddings multilingues, avec sentence-transformers, et une similarité cosinus : l'IA compare le sens des textes, sans réentraînement.

Les données sont un catalogue de 30 à 50 thèmes rédigé par l'équipe et 20 à 30 profils synthétiques étiquetés pour l'évaluation. La sortie est un JSON validé par Pydantic : le top 3, un score, les mots-clés en correspondance et une justification. Notre objectif mesurable : une précision top-3 d'au moins 70 %. »

## Minute 3 : le MVP et l'organisation (Yassine)

« Notre architecture est polyglotte et volontairement simple : React pour le frontend, un backend Spring Boot modulaire pour le métier, un micro-service FastAPI sans état pour l'IA, et PostgreSQL 16, le tout sous Docker Compose, avec Git Flow et une CI GitHub Actions. Nous écartons Eureka, Gateway et Kubernetes, qui n'apportent rien à un seul service IA.

Trois fonctionnalités Must Have : un, l'inscription, le profil et le catalogue ; deux, la recommandation IA, top 3 avec score et justification ; trois, la persistance de l'historique et de la demande de formation.

Côté équipe, Ibtihel pilote l'IA, Mariem le backend et la base de données, et moi le frontend et le DevOps. Notre promesse : passer de 20 minutes à moins d'une minute. Merci. »

## Questions d'arbitrage : réponses prêtes

- **Pourquoi pas un simple filtre SQL ou une recherche par mots-clés ?** Le texte libre pose le problème des synonymes et du mélange français/anglais. Les embeddings comparent le sens, pas les mots : « applications mobiles » retrouve « Flutter ».
- **Pourquoi pas de micro-services, d'Eureka ou de Gateway ?** Le domaine est petit et cohérent, donc un monolithe modulaire est plus adapté. Seule la brique IA est isolée, car elle a un runtime Python différent. Les modules pourront être extraits plus tard si le périmètre grandit.
- **Comment prouvez-vous que l'IA marche ?** Avec 20 à 30 profils synthétiques étiquetés et un script reproductible qui calcule la précision top-3, objectif d'au moins 70 %.
- **Que se passe-t-il si le candidat n'a pas de profil ?** Le service renvoie la stratégie `popular_fallback` : les thèmes les plus demandés, avec un avertissement visible dans l'interface.
- **Pourquoi pas un LLM ou un chatbot ?** Seule la partie retrieval d'un RAG est nécessaire. Pas de génération de texte : moins de coût, plus de fiabilité et un résultat mesurable.
- **Les données sont-elles réalistes ?** Le catalogue est rédigé par l'équipe, éventuellement enrichi par un dataset public de cours (Kaggle). Les profils de test sont synthétiques et étiquetés.

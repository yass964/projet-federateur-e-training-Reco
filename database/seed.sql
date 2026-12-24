-- seed.sql : données de test cohérentes (mot de passe de démo de tous les comptes : Password123!)
-- Rejouable uniquement sur base vide (docker compose down -v pour réinitialiser).
BEGIN;

INSERT INTO users (first_name, last_name, email, hashed_password, role) VALUES
  ('Responsable', 'eTraining', 'responsable@etraining.example', '$2b$10$Bfundgq8Z6/HIj.ePXddqeIw88Qa2MGjteyX5CQVxLJt/21unYlsq', 'RESPONSABLE'),
  ('Mohammed', 'Candidat', 'mohammed@example.com', '$2b$10$Bfundgq8Z6/HIj.ePXddqeIw88Qa2MGjteyX5CQVxLJt/21unYlsq', 'CANDIDAT'),
  ('Sarra', 'Candidate', 'sarra@example.com', '$2b$10$Bfundgq8Z6/HIj.ePXddqeIw88Qa2MGjteyX5CQVxLJt/21unYlsq', 'CANDIDAT'),
  ('Nouveau', 'Candidat', 'nouveau@example.com', '$2b$10$Bfundgq8Z6/HIj.ePXddqeIw88Qa2MGjteyX5CQVxLJt/21unYlsq', 'CANDIDAT');

INSERT INTO candidate_profiles (user_id, objectives, skills, level)
SELECT id, 'Je veux développer des API REST pour une banque', 'Java, bases SQL', 'INTERMEDIAIRE' FROM users WHERE email='mohammed@example.com'
UNION ALL SELECT id, 'Je souhaite créer des applications mobiles pour Android et iOS', 'JavaScript de base', 'INTERMEDIAIRE' FROM users WHERE email='sarra@example.com'
UNION ALL SELECT id, '', '', NULL FROM users WHERE email='nouveau@example.com';

INSERT INTO themes (id, title, description, level, prerequisites) VALUES
  (1, 'Java et programmation orientée objet', 'Fondamentaux du langage Java : classes, héritage, interfaces, collections et gestion des exceptions.', 'DEBUTANT', 'Notions de base en algorithmique'),
  (2, 'API REST avec Spring Boot', 'Concevoir et exposer des API REST avec Spring Boot : contrôleurs, DTO, validation, codes HTTP et documentation OpenAPI.', 'INTERMEDIAIRE', 'Java, POO, notions HTTP'),
  (3, 'Spring Security et authentification JWT', 'Sécuriser une API : authentification par jeton JWT, gestion des rôles et autorisations, OAuth2 et bonnes pratiques.', 'AVANCE', 'Spring Boot, API REST'),
  (4, 'Persistance avec JPA et Hibernate', 'Mapper des entités vers une base relationnelle : relations, requêtes JPQL, transactions et performances.', 'INTERMEDIAIRE', 'Java, SQL'),
  (5, 'Architecture microservices', 'Découper un monolithe en services indépendants : communication, résilience, passerelle et observabilité.', 'AVANCE', 'Spring Boot, REST, Docker'),
  (6, 'React et développement front-end', 'Construire des interfaces web réactives avec React : composants, hooks, état, routage et appels d''API.', 'INTERMEDIAIRE', 'HTML, CSS, JavaScript'),
  (7, 'TypeScript pour applications web', 'Typer statiquement ses applications JavaScript pour des interfaces web plus fiables et maintenables.', 'INTERMEDIAIRE', 'JavaScript'),
  (8, 'HTML, CSS et JavaScript pour débutants', 'Premiers pas du développement web : structure des pages, mise en forme responsive et interactivité.', 'DEBUTANT', 'Aucun'),
  (9, 'Développement mobile avec Flutter', 'Créer des applications mobiles multiplateformes Android et iOS avec Flutter et le langage Dart.', 'INTERMEDIAIRE', 'Notions de programmation'),
  (10, 'Python pour la data et l''automatisation', 'Maîtriser Python pour analyser des données avec pandas et automatiser des tâches répétitives.', 'DEBUTANT', 'Aucun'),
  (11, 'API rapides avec FastAPI', 'Développer et exposer des services web Python performants, validés par Pydantic, avec FastAPI.', 'INTERMEDIAIRE', 'Python'),
  (12, 'Fondamentaux du machine learning', 'Entraîner et évaluer des modèles de classification et de régression avec scikit-learn.', 'INTERMEDIAIRE', 'Python, statistiques'),
  (13, 'Deep learning avec PyTorch', 'Concevoir et entraîner des réseaux de neurones profonds avec PyTorch.', 'AVANCE', 'Machine learning, Python'),
  (14, 'Traitement du langage naturel et embeddings', 'Représenter des textes par des embeddings et construire des moteurs de recherche sémantique.', 'AVANCE', 'Python, machine learning'),
  (15, 'IA générative et RAG', 'Bâtir des assistants et chatbots appuyés sur des LLM et la recherche augmentée (RAG).', 'AVANCE', 'Python, API, embeddings'),
  (16, 'Data engineering et pipelines ETL', 'Concevoir des pipelines de collecte, transformation et chargement de données.', 'INTERMEDIAIRE', 'SQL, Python'),
  (17, 'SQL et bases de données relationnelles', 'Modéliser une base de données et écrire des requêtes SQL : jointures, agrégations, contraintes.', 'DEBUTANT', 'Aucun'),
  (18, 'PostgreSQL avancé et optimisation', 'Optimiser des requêtes PostgreSQL : index, plans d''exécution, JSONB et recherche vectorielle.', 'AVANCE', 'SQL'),
  (19, 'Bases de données NoSQL (MongoDB, Redis)', 'Stocker des documents JSON et gérer un cache haute performance avec MongoDB et Redis.', 'INTERMEDIAIRE', 'SQL'),
  (20, 'Data visualisation et Power BI', 'Construire des tableaux de bord et rapports pour piloter l''activité avec Power BI.', 'DEBUTANT', 'Excel'),
  (21, 'Docker et conteneurisation', 'Empaqueter et déployer des applications dans des conteneurs avec Docker et Docker Compose.', 'DEBUTANT', 'Ligne de commande Linux'),
  (22, 'Kubernetes et orchestration', 'Orchestrer des conteneurs en production : pods, services, déploiements et Helm.', 'AVANCE', 'Docker'),
  (23, 'CI/CD avec GitHub Actions', 'Automatiser build, tests et déploiement à chaque push avec GitHub Actions.', 'INTERMEDIAIRE', 'Git, tests'),
  (24, 'Git et travail collaboratif', 'Maîtriser Git, les branches, les pull requests et les workflows d''équipe comme Git Flow.', 'DEBUTANT', 'Aucun'),
  (25, 'Cloud AWS pour développeurs', 'Déployer et exploiter des applications sur AWS : calcul, stockage, réseau et serverless.', 'INTERMEDIAIRE', 'Linux, réseaux'),
  (26, 'Cybersécurité applicative', 'Identifier et corriger les failles OWASP, et protéger applications web et API.', 'INTERMEDIAIRE', 'Web, API'),
  (27, 'Internet des objets et systèmes embarqués', 'Connecter des capteurs et microcontrôleurs, et transmettre les mesures via MQTT vers le cloud.', 'INTERMEDIAIRE', 'C ou Python, électronique de base'),
  (28, 'Tests logiciels et qualité de code', 'Écrire des tests automatisés fiables (unitaires, intégration, TDD) et suivre la qualité du code.', 'INTERMEDIAIRE', 'Java ou Python'),
  (29, 'Méthodes agiles et gestion de projet Scrum', 'Piloter un projet avec Scrum et Kanban : rôles, backlog, user stories et cérémonies.', 'DEBUTANT', 'Aucun'),
  (30, 'Conception UML et architecture logicielle', 'Concevoir une architecture propre : diagrammes UML, design patterns et séparation des responsabilités.', 'INTERMEDIAIRE', 'Programmation orientée objet');

SELECT setval(pg_get_serial_sequence('themes','id'), (SELECT MAX(id) FROM themes));

INSERT INTO theme_keywords (theme_id, keyword) VALUES
  (1, 'java'),
  (1, 'poo'),
  (1, 'oop'),
  (1, 'classes'),
  (1, 'collections'),
  (2, 'api'),
  (2, 'rest'),
  (2, 'spring'),
  (2, 'spring boot'),
  (2, 'json'),
  (2, 'controller'),
  (3, 'spring security'),
  (3, 'jwt'),
  (3, 'oauth2'),
  (3, 'authentification'),
  (3, 'securite'),
  (4, 'jpa'),
  (4, 'hibernate'),
  (4, 'orm'),
  (4, 'spring data'),
  (4, 'transactions'),
  (5, 'microservices'),
  (5, 'api gateway'),
  (5, 'resilience'),
  (5, 'messaging'),
  (5, 'distribue'),
  (6, 'react'),
  (6, 'hooks'),
  (6, 'frontend'),
  (6, 'spa'),
  (6, 'composants'),
  (6, 'javascript'),
  (7, 'typescript'),
  (7, 'typage'),
  (7, 'javascript'),
  (7, 'frontend'),
  (8, 'html'),
  (8, 'css'),
  (8, 'javascript'),
  (8, 'web'),
  (8, 'responsive'),
  (9, 'flutter'),
  (9, 'dart'),
  (9, 'mobile'),
  (9, 'android'),
  (9, 'ios'),
  (9, 'applications mobiles'),
  (10, 'python'),
  (10, 'scripts'),
  (10, 'pandas'),
  (10, 'automatisation'),
  (10, 'analyse de données'),
  (11, 'fastapi'),
  (11, 'python'),
  (11, 'api'),
  (11, 'pydantic'),
  (11, 'async'),
  (12, 'machine learning'),
  (12, 'scikit-learn'),
  (12, 'classification'),
  (12, 'regression'),
  (12, 'apprentissage supervisé'),
  (13, 'deep learning'),
  (13, 'pytorch'),
  (13, 'reseaux de neurones'),
  (13, 'gpu'),
  (14, 'nlp'),
  (14, 'embeddings'),
  (14, 'transformers'),
  (14, 'sentence-transformers'),
  (14, 'similarité sémantique'),
  (15, 'llm'),
  (15, 'rag'),
  (15, 'genai'),
  (15, 'chatbot'),
  (15, 'vector database'),
  (16, 'etl'),
  (16, 'pipeline'),
  (16, 'airflow'),
  (16, 'data engineering'),
  (16, 'big data'),
  (17, 'sql'),
  (17, 'postgresql'),
  (17, 'requetes'),
  (17, 'jointures'),
  (17, 'modelisation'),
  (18, 'postgresql'),
  (18, 'index'),
  (18, 'performance'),
  (18, 'jsonb'),
  (18, 'pgvector'),
  (19, 'nosql'),
  (19, 'mongodb'),
  (19, 'redis'),
  (19, 'documents'),
  (19, 'cache'),
  (20, 'power bi'),
  (20, 'dashboard'),
  (20, 'visualisation'),
  (20, 'reporting'),
  (20, 'tableaux de bord'),
  (21, 'docker'),
  (21, 'conteneurs'),
  (21, 'docker compose'),
  (21, 'images'),
  (21, 'deploiement'),
  (22, 'kubernetes'),
  (22, 'k8s'),
  (22, 'orchestration'),
  (22, 'helm'),
  (22, 'production'),
  (23, 'ci/cd'),
  (23, 'github actions'),
  (23, 'pipeline'),
  (23, 'automatisation'),
  (23, 'devops'),
  (24, 'git'),
  (24, 'github'),
  (24, 'git flow'),
  (24, 'branches'),
  (24, 'pull request'),
  (25, 'aws'),
  (25, 'cloud'),
  (25, 'ec2'),
  (25, 's3'),
  (25, 'serverless'),
  (26, 'securite'),
  (26, 'owasp'),
  (26, 'vulnerabilites'),
  (26, 'pentest'),
  (26, 'cryptographie'),
  (27, 'iot'),
  (27, 'embarque'),
  (27, 'arduino'),
  (27, 'esp32'),
  (27, 'mqtt'),
  (27, 'capteurs'),
  (28, 'tests'),
  (28, 'junit'),
  (28, 'pytest'),
  (28, 'tdd'),
  (28, 'qualite'),
  (28, 'sonarqube'),
  (29, 'agile'),
  (29, 'scrum'),
  (29, 'kanban'),
  (29, 'user stories'),
  (29, 'product owner'),
  (30, 'uml'),
  (30, 'architecture'),
  (30, 'design patterns'),
  (30, 'modelisation'),
  (30, 'clean architecture');

-- Recommandation nominale (Mohammed) + 3 lignes de résultat
INSERT INTO recommendations (candidate_id, profile_snapshot, strategy, model_version, status, latency_ms, warnings, raw_output_json)
SELECT id, 'Objectifs : Je veux développer des API REST pour une banque | Compétences : Java, bases SQL | Niveau : INTERMEDIAIRE',
       'embedding_similarity', 'minilm-multilingual-v1', 'SUCCESS', 412, '[]'::jsonb, '{"candidate_id": 42, "strategy": "embedding_similarity", "recommendations": [{"theme_id": 2, "theme_name": "API REST avec Spring Boot", "score": 0.82, "matched_keywords": ["api", "spring", "rest"], "reason": "Votre objectif mentionne les API REST et Java."}, {"theme_id": 3, "theme_name": "Spring Security et authentification JWT", "score": 0.64, "matched_keywords": ["spring", "securite"], "reason": "Une API bancaire exige une authentification et des rôles."}, {"theme_id": 4, "theme_name": "Persistance avec JPA et Hibernate", "score": 0.58, "matched_keywords": ["sql", "java"], "reason": "Vos bases SQL se prolongent avec le mapping objet-relationnel."}], "warnings": [], "model_version": "minilm-multilingual-v1"}'::jsonb
FROM users WHERE email='mohammed@example.com';

INSERT INTO recommendation_items (recommendation_id, theme_id, rank, score, matched_keywords, reason)
SELECT r.id, v.theme_id, v.rank, v.score, v.kw::jsonb, v.reason
FROM recommendations r
CROSS JOIN (VALUES
  (2, 1, 0.82, '["api","spring","rest"]', 'Votre objectif mentionne les API REST et Java.'),
  (3, 2, 0.64, '["spring","securite"]',   'Une API bancaire exige une authentification et des rôles.'),
  (4, 3, 0.58, '["sql","java"]',          'Vos bases SQL se prolongent avec le mapping objet-relationnel.')
) AS v(theme_id, rank, score, kw, reason)
WHERE r.strategy='embedding_similarity';

-- Recommandation de repli (profil vide)
INSERT INTO recommendations (candidate_id, profile_snapshot, strategy, model_version, status, latency_ms, warnings, raw_output_json)
SELECT id, '', 'popular_fallback', 'minilm-multilingual-v1', 'SUCCESS', 35,
       '["Profil vide : recommandation basée sur la popularité."]'::jsonb, '{"candidate_id": 45, "strategy": "popular_fallback", "recommendations": [{"theme_id": 2, "theme_name": "API REST avec Spring Boot", "score": 0.0, "matched_keywords": [], "reason": "Thème parmi les plus demandés."}, {"theme_id": 17, "theme_name": "SQL et bases de données relationnelles", "score": 0.0, "matched_keywords": [], "reason": "Thème parmi les plus demandés."}, {"theme_id": 21, "theme_name": "Docker et conteneurisation", "score": 0.0, "matched_keywords": [], "reason": "Thème parmi les plus demandés."}], "warnings": ["Profil vide : recommandation basée sur la popularité."], "model_version": "minilm-multilingual-v1"}'::jsonb
FROM users WHERE email='nouveau@example.com';

INSERT INTO recommendation_items (recommendation_id, theme_id, rank, score, matched_keywords, reason)
SELECT r.id, v.theme_id, v.rank, 0, '[]'::jsonb, 'Thème parmi les plus demandés.'
FROM recommendations r
CROSS JOIN (VALUES (2,1),(17,2),(21,3)) AS v(theme_id, rank)
WHERE r.strategy='popular_fallback';

-- Demande de formation validée par Mohammed (thème 2, issue de la recommandation)
INSERT INTO training_requests (candidate_id, theme_id, recommendation_item_id, status)
SELECT u.id, 2, ri.id, 'PENDING'
FROM users u, recommendation_items ri
JOIN recommendations r ON r.id = ri.recommendation_id
WHERE u.email='mohammed@example.com' AND r.strategy='embedding_similarity' AND ri.rank=1;

-- Retour candidat (US10)
INSERT INTO recommendation_feedback (recommendation_item_id, user_id, is_relevant)
SELECT ri.id, u.id, TRUE
FROM recommendation_items ri JOIN recommendations r ON r.id=ri.recommendation_id, users u
WHERE r.strategy='embedding_similarity' AND ri.rank=1 AND u.email='mohammed@example.com';

-- Salles et sessions (US9)
INSERT INTO rooms (name, capacity, location) VALUES ('Salle A101', 20, 'Bâtiment A, 1er étage'), ('Laboratoire Info 2', 15, 'Bâtiment B, rez-de-chaussée');

INSERT INTO sessions (theme_id, room_id, start_at, end_at, capacity)
SELECT 2, id, TIMESTAMPTZ '2027-01-18 09:00+01', TIMESTAMPTZ '2027-01-22 17:00+01', 15 FROM rooms WHERE name='Salle A101'
UNION ALL
SELECT 21, id, TIMESTAMPTZ '2027-01-25 09:00+01', TIMESTAMPTZ '2027-01-27 17:00+01', 12 FROM rooms WHERE name='Laboratoire Info 2';

COMMIT;

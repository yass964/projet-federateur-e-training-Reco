# Séance 6 : qualité, tests et CI

## Commandes

```bash
# Backend (JDK 17+, Maven) : aucune base ni service IA à démarrer
cd backend
mvn checkstyle:check
mvn test

# Service IA (Python 3.11+, environnement virtuel activé)
cd ai-service
pip install -r requirements-test.txt
ruff check .
pytest -v
```

## Correspondance avec la consigne

| Demandé | Dans notre projet |
|---|---|
| `GET /health` = healthy | `AnalysisApiTest.healthCheckRepond200` (backend) |
| `POST /api/v1/analyze` = 201 | `analyseNominaleRenvoie201AvecStructureComplete` |
| Texte trop court = 422 | `payloadInvalideRenvoie422SansAppelerLIa` (4 caractères : notre minimum est 5, pas 10) |
| Mock IA déterministe | `leMockInterceptLAppelIa` et `test_mock_ai_service` |
| Test unitaire DTO | `AnalysisRequestValidationTest` et `test_dto_constraints` |

Les champs `summary` et `confidence_score` des slides sont un exemple générique : nos équivalents sont
`recommendations[].reason` et `recommendations[].score`.

## Audit H3 (4 minutes)

1. `pytest -v` dans `ai-service/`, puis `mvn test` dans `backend/`.
2. Mocking : `@MockBean AiClient` remplace l'appel HTTP vers FastAPI. Le contrôleur, la validation, la sécurité
   et `AnalysisService` restent réels. Côté Python, `app.dependency_overrides` remplace le moteur par un `MagicMock`.
3. Onglet Actions : deux jobs (backend, ai-service), ouvrir les étapes de lint et de tests.
4. Montrer le test 422 et `verifyNoInteractions(aiClient)` : une requête invalide ne coûte aucune inférence.

## Questions probables

- **Pourquoi mocker ?** Coût, lenteur, résultats instables, dépendance au réseau.
- **Que ne prouvent pas ces tests ?** Les requêtes SQL, le mapping JPA et le vrai contrat HTTP entre les deux
  services : les repositories et `AiClient` sont mockés.
- **Pourquoi des erreurs 502 et 504 ?** La panne vient d'un service en amont, pas de la requête du candidat.
- **Couverture ?** Part des lignes exécutées par les tests. Elle ne garantit pas que les assertions sont bonnes.
- **Pourquoi `requirements-test.txt` ?** `sentence-transformers` installe PyTorch, lourd et inutile pour ces tests.

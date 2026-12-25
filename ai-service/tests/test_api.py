"""Tests du micro-service IA : contrat de POST /recommend, repli et erreurs 422."""
import copy
import json
from pathlib import Path
from unittest.mock import MagicMock

import pytest
from fastapi.testclient import TestClient
from pydantic import ValidationError

from ai_service import AIAnalysisResult, AIService, InvalidInputError
from main import app, get_ai_service
from poc_inference import RecommendationItem

DATA = Path(__file__).resolve().parents[2] / "data"
EXAMPLE = json.loads((DATA / "recommend_request_example.json").read_text(encoding="utf-8"))


@pytest.fixture(scope="module")
def client():
    with TestClient(app) as c:  # déclenche le chargement du modèle (lifespan)
        yield c


def test_health_check(client):
    r = client.get("/health")
    assert r.status_code == 200
    assert r.json()["status"] == "UP"


def test_recommend_nominal(client):
    r = client.post("/recommend", json=EXAMPLE)
    assert r.status_code == 200
    body = r.json()
    assert body["candidate_id"] == EXAMPLE["candidate_id"]
    assert body["strategy"] == "embedding_similarity"
    assert 1 <= len(body["recommendations"]) <= 3
    scores = [x["score"] for x in body["recommendations"]]
    assert scores == sorted(scores, reverse=True) and all(0 <= s <= 1 for s in scores)
    known = {t["theme_id"] for t in EXAMPLE["themes"]}
    assert all(x["theme_id"] in known for x in body["recommendations"])  # anti-hallucination
    assert body["latency_ms"] is not None


def test_recommend_profil_vide_repli_populaire(client):
    payload = copy.deepcopy(EXAMPLE)
    payload["profile"] = {"objectives": "", "skills": "", "level": None}
    payload["popular_theme_ids"] = [2, 1, 3]
    r = client.post("/recommend", json=payload)
    assert r.status_code == 200
    body = r.json()
    assert body["strategy"] == "popular_fallback"
    assert body["warnings"]
    assert [x["theme_id"] for x in body["recommendations"]] == [2, 1, 3]


@pytest.mark.parametrize("mutation", [
    lambda p: p.update(themes=[]),                                   # catalogue vide
    lambda p: p["profile"].update(level="EXPERT"),                   # niveau hors contrat
    lambda p: p.pop("candidate_id"),                                 # champ obligatoire manquant
    lambda p: p["themes"].append(copy.deepcopy(p["themes"][0])),     # theme_id en double
])
def test_recommend_requete_invalide_422(client, mutation):
    payload = copy.deepcopy(EXAMPLE)
    mutation(payload)
    r = client.post("/recommend", json=payload)
    assert r.status_code == 422


# --- Mock du moteur IA : aucune inférence réelle, résultat déterministe ---
@pytest.fixture
def mock_ai():
    mock = MagicMock(spec=AIService)
    mock.analyze.return_value = AIAnalysisResult(
        candidate_id=EXAMPLE["candidate_id"],
        strategy="embedding_similarity",
        recommendations=[RecommendationItem(theme_id=1, theme_name="Mock theme", score=0.95, reason="Mock result")],
        model_version="mock-v1",
        latency_ms=12,
    )
    app.dependency_overrides[get_ai_service] = lambda: mock
    yield mock
    app.dependency_overrides.clear()


def test_mock_ai_service(client, mock_ai):
    r = client.post("/recommend", json=EXAMPLE)
    assert r.status_code == 200
    assert r.json()["model_version"] == "mock-v1"
    assert r.json()["recommendations"][0]["score"] == 0.95
    assert r.json()["latency_ms"] == 12
    mock_ai.analyze.assert_called_once()


def test_requete_invalide_n_appelle_pas_l_ia(client, mock_ai):
    r = client.post("/recommend", json={"candidate_id": 1})
    assert r.status_code == 422
    mock_ai.analyze.assert_not_called()


def test_erreur_metier_de_l_ia_renvoie_422(client, mock_ai):
    mock_ai.analyze.side_effect = InvalidInputError("INVALID_OUTPUT", "Sortie incohérente")
    r = client.post("/recommend", json=EXAMPLE)
    assert r.status_code == 422
    assert r.json()["detail"]["error_code"] == "INVALID_OUTPUT"


@pytest.mark.parametrize("score", [-0.1, 1.1])
def test_dto_constraints(score):
    with pytest.raises(ValidationError):
        RecommendationItem(theme_id=1, theme_name="Thème", score=score, reason="Raison suffisante")

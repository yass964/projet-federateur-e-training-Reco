"""Tests du micro-service IA : contrat de POST /recommend, repli et erreurs 422."""
import copy
import json
from pathlib import Path

import pytest
from fastapi.testclient import TestClient

from main import app

DATA = Path(__file__).resolve().parents[2] / "data"
EXAMPLE = json.loads((DATA / "recommend_request_example.json").read_text(encoding="utf-8"))


@pytest.fixture(scope="module")
def client():
    with TestClient(app) as c:  # déclenche le chargement du modèle (lifespan)
        yield c


def test_health(client):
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

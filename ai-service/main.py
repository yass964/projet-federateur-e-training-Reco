"""
e-Training Reco - Micro-service IA (FastAPI), Séance 4.

Service SANS ÉTAT : le backend Spring Boot lui envoie le profil, les thèmes actifs et les ids populaires ;
il renvoie le top 3 validé par Pydantic. Il n'accède jamais à la base de données.

Lancement (depuis le dossier ai-service/) :
    uvicorn main:app --reload --port 8001
Documentation Swagger : http://localhost:8001/docs
"""
from __future__ import annotations

from contextlib import asynccontextmanager

from fastapi import Depends, FastAPI, HTTPException, Request
from pydantic import BaseModel

from ai_service import AIAnalysisResult, AIService, InvalidInputError, RecommendRequest


@asynccontextmanager
async def lifespan(app: FastAPI):
    # Le modèle est chargé une seule fois ici (≈ 10 s), pas à chaque requête.
    app.state.ai = AIService()
    yield


app = FastAPI(
    title="e-Training Reco - Micro-service IA",
    description=(
        "Recommande les 3 thèmes de formation les plus proches du profil d'un candidat "
        "(similarité cosinus sur embeddings). Service sans état appelé par le backend Spring Boot."
    ),
    version="1.0.0",
    lifespan=lifespan,
)


def get_ai_service(request: Request) -> AIService:
    """Injection de dépendance : l'instance unique créée au démarrage."""
    return request.app.state.ai


class HealthResponse(BaseModel):
    status: str
    engine: str
    model_version: str
    model_load_ms: int


@app.get("/health", response_model=HealthResponse, summary="État du service",
         description="Indique le moteur d'embeddings chargé. Utilisé pour vérifier que l'IA est prête.")
def health(ai: AIService = Depends(get_ai_service)) -> HealthResponse:
    return HealthResponse(status="UP", engine=ai.engine, model_version=ai.model_version, model_load_ms=ai.load_ms)


@app.post(
    "/recommend",
    response_model=AIAnalysisResult,
    summary="Recommander les 3 thèmes les plus proches d'un profil",
    description=(
        "Reçoit le profil du candidat, les thèmes actifs et les ids des thèmes populaires (repli). "
        "Renvoie le top 3 avec score, mots-clés et justification. "
        "Profil vide ou confiance insuffisante : stratégie `popular_fallback` avec un avertissement. "
        "Requête hors contrat : HTTP 422."
    ),
    responses={422: {"description": "Requête non conforme au contrat (champ manquant, niveau invalide, "
                              "thèmes vides, ids en double…)"}},
)
def recommend(payload: RecommendRequest, ai: AIService = Depends(get_ai_service)) -> AIAnalysisResult:
    # `payload` est déjà validé par Pydantic : toute violation du contrat renvoie 422 sans entrer ici.
    try:
        return ai.analyze(payload)
    except InvalidInputError as exc:
        raise HTTPException(status_code=422, detail={"error_code": exc.code, "message": exc.message})

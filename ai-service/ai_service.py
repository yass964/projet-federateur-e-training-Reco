"""
e-Training Reco - Séance 4 : encapsulation du PoC de la Séance 3 en classe de service réutilisable.

AIService ne duplique rien : elle réutilise le pipeline validé en Séance 3 (poc_inference.py, non modifié)
et lui ajoute ce qu'il faut pour vivre dans un serveur HTTP :
  - chargement du modèle UNE SEULE FOIS (au démarrage du serveur) ;
  - verrou : le moteur garde un index du catalogue en mémoire, on évite deux inférences simultanées ;
  - aucune exception inattendue masquée : les erreurs métier (InvalidInputError) remontent vers la couche HTTP.
"""
from __future__ import annotations

import threading
import time
from typing import List, Optional

from poc_inference import (  # noqa: F401  (réexportés pour la couche HTTP)
    AIAnalysisResult,
    InvalidInputError,
    Recommender,
    RecommendRequest,
    Settings,
    create_backend,
)

# Alias demandé par la consigne : « analyze(self, input_data: InputSchema) -> AIAnalysisResult »
InputSchema = RecommendRequest


class AIService:
    def __init__(self, settings: Optional[Settings] = None):
        self.settings = settings or Settings.from_env()
        started = time.perf_counter()
        backend, model_version, notes = create_backend(self.settings)
        self.load_ms: int = int(round((time.perf_counter() - started) * 1000))
        self.notes: List[str] = notes
        self.engine: str = backend.name
        self.model_version: str = model_version
        self._recommender = Recommender(backend, model_version, self.settings)
        self._lock = threading.Lock()

    def analyze(self, input_data: InputSchema) -> AIAnalysisResult:
        """Pipeline complet : prétraitement -> embeddings + cosinus -> validation Pydantic -> latence."""
        with self._lock:
            return self._recommender.recommend(input_data)

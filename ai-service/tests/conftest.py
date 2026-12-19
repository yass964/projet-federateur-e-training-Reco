import os
import sys
from pathlib import Path

# Les tests tournent hors ligne : moteur TF-IDF (aucun téléchargement de modèle).
os.environ["AI_EMBEDDING_BACKEND"] = "tfidf"
sys.path.insert(0, str(Path(__file__).resolve().parents[1]))

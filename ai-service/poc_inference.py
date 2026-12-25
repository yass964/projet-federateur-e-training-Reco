#!/usr/bin/env python3
"""
e-Training Reco - PoC du micro-service IA (Séance 3)

Script autonome qui valide le moteur de recommandation AVANT de l'exposer via FastAPI (Séance 4).
Il respecte le contrat de l'endpoint POST /recommend (data/recommend_*_example.json) et suit les
4 étapes du pipeline d'inférence :

    1. INGESTION        chargement des données, nettoyage, normalisation, gestion des valeurs vides
    2. INFÉRENCE        embeddings + similarité cosinus (sentence-transformers, ou TF-IDF hors ligne)
    3. VALIDATION       schémas Pydantic stricts (entrée et sortie), bornes des scores, cohérence
    4. MÉTRIQUES        latence mesurée avec time.perf_counter(), version du modèle, avertissements

Installation (Python 3.11+, dans un environnement virtuel) :
    pip install pydantic python-dotenv numpy scikit-learn sentence-transformers

Exemples :
    python poc_inference.py                       # démo : 3 profils réels du dossier data/
    python poc_inference.py --edge-cases          # démonstration des 8 cas limites (ou : --edge-cases 1 4 6)
    python poc_inference.py --evaluate            # précision top-3 sur les 24 profils étiquetés
    python poc_inference.py --profile P07 P14     # profils précis de data/profiles_test.csv
    python poc_inference.py --text "Je veux créer une app mobile" --level DEBUTANT
    python poc_inference.py --input data/recommend_request_example.json   # requête au format du contrat

Configuration par variables d'environnement (fichier .env à la racine, voir .env.example).
Aucune clé d'API n'est nécessaire : le modèle d'embeddings tourne en local.
"""
from __future__ import annotations

import argparse
import csv
import hashlib
import json
import os
import re
import sys
import time
import unicodedata
from dataclasses import dataclass
from pathlib import Path
from typing import List, Literal, Optional, Tuple

# Évite des messages parasites de Hugging Face / tokenizers (notamment sous Windows)
os.environ.setdefault("TOKENIZERS_PARALLELISM", "false")
os.environ.setdefault("HF_HUB_DISABLE_SYMLINKS_WARNING", "1")

import numpy as np
from pydantic import BaseModel, Field, ValidationError, field_validator, model_validator

try:  # python-dotenv est optionnel : sans lui, on lit simplement les variables d'environnement
    from dotenv import load_dotenv
except ImportError:  # pragma: no cover
    load_dotenv = None

# Console UTF-8 (accents, PowerShell Windows)
for _stream in (sys.stdout, sys.stderr):
    try:
        _stream.reconfigure(encoding="utf-8", errors="replace")
    except Exception:
        pass

HERE = Path(__file__).resolve().parent
ROOT = HERE.parent
DATA_DIR = ROOT / "data"

if load_dotenv is not None:
    for _env in (ROOT / ".env", HERE / ".env"):
        if _env.exists():
            load_dotenv(_env)


# =====================================================================================
# 0. CONFIGURATION (variables d'environnement, valeurs par défaut sûres)
# =====================================================================================
def _env_number(name: str, default, cast):
    try:
        return cast(os.getenv(name, default))
    except (TypeError, ValueError):
        return default


@dataclass(frozen=True)
class Settings:
    backend: str = "auto"  # auto | sentence-transformers | tfidf
    model_name: str = "sentence-transformers/paraphrase-multilingual-MiniLM-L12-v2"
    model_version: str = "minilm-multilingual-v1"
    min_score: Optional[float] = None  # seuil de confiance ; None = valeur par défaut du moteur
    max_input_chars: int = 2000
    latency_budget_ms: int = 5000
    top_k: int = 3

    @staticmethod
    def from_env() -> "Settings":
        raw_min = os.getenv("AI_MIN_SCORE")
        return Settings(
            backend=os.getenv("AI_EMBEDDING_BACKEND", "auto").strip().lower(),
            model_name=os.getenv("AI_MODEL_NAME", Settings.model_name),
            model_version=os.getenv("AI_MODEL_VERSION", Settings.model_version),
            min_score=_env_number("AI_MIN_SCORE", None, float) if raw_min else None,
            max_input_chars=_env_number("AI_MAX_INPUT_CHARS", 2000, int),
            latency_budget_ms=_env_number("AI_LATENCY_BUDGET_MS", 5000, int),
        )


# =====================================================================================
# 1. SCHÉMAS PYDANTIC (contrat de POST /recommend)
# =====================================================================================
Level = Literal["DEBUTANT", "INTERMEDIAIRE", "AVANCE"]
LEVEL_RANK = {"DEBUTANT": 0, "INTERMEDIAIRE": 1, "AVANCE": 2}
Strategy = Literal["embedding_similarity", "popular_fallback"]


def fold(text: str) -> str:
    """Minuscules sans accents, pour comparer des textes de façon robuste."""
    decomposed = unicodedata.normalize("NFKD", text)
    return "".join(c for c in decomposed if not unicodedata.combining(c)).lower()


class ProfileIn(BaseModel):
    objectives: str = ""
    skills: str = ""
    level: Optional[Level] = None

    @field_validator("objectives", "skills", mode="before")
    @classmethod
    def none_becomes_empty(cls, v):
        return "" if v is None else v

    @field_validator("level", mode="before")
    @classmethod
    def normalize_level(cls, v):
        if v is None or (isinstance(v, str) and not v.strip()):
            return None
        return fold(v).strip().upper() if isinstance(v, str) else v


class ThemeIn(BaseModel):
    theme_id: int
    title: str = Field(min_length=1)
    description: str = ""
    level: Level
    prerequisites: str = ""
    keywords: List[str] = Field(default_factory=list)


class RecommendRequest(BaseModel):
    candidate_id: int
    profile: ProfileIn
    themes: List[ThemeIn] = Field(min_length=1)
    popular_theme_ids: List[int] = Field(default_factory=list)

    @model_validator(mode="after")
    def unique_theme_ids(self):
        ids = [t.theme_id for t in self.themes]
        if len(ids) != len(set(ids)):
            raise ValueError("themes : theme_id en double")
        return self


class RecommendationItem(BaseModel):
    theme_id: int
    theme_name: str = Field(min_length=1)
    score: float = Field(ge=0.0, le=1.0)
    matched_keywords: List[str] = Field(default_factory=list)
    reason: str = Field(min_length=10)


class AIAnalysisResult(BaseModel):
    """Sortie validée du moteur IA (ajoute latency_ms au contrat : colonne recommendations.latency_ms)."""

    candidate_id: int
    strategy: Strategy
    recommendations: List[RecommendationItem] = Field(min_length=1, max_length=3)
    warnings: List[str] = Field(default_factory=list)
    model_version: str = Field(min_length=1)
    latency_ms: Optional[int] = Field(default=None, ge=0)

    @model_validator(mode="after")
    def coherent_output(self):
        ids = [r.theme_id for r in self.recommendations]
        if len(ids) != len(set(ids)):
            raise ValueError("recommendations : theme_id en double")
        scores = [r.score for r in self.recommendations]
        if self.strategy == "embedding_similarity" and scores != sorted(scores, reverse=True):
            raise ValueError("recommendations : scores non triés par ordre décroissant")
        if self.strategy == "popular_fallback" and not self.warnings:
            raise ValueError("popular_fallback exige un avertissement visible (warnings)")
        return self


class AIErrorResult(BaseModel):
    """Réponse d'erreur explicite : le pipeline ne plante jamais, il renvoie ceci."""

    status: Literal["error"] = "error"
    error_code: str
    message: str
    latency_ms: Optional[int] = None


class InvalidInputError(Exception):
    """Entrée invalide (vide, corrompue, hors schéma) : exception métier propre."""

    def __init__(self, code: str, message: str):
        super().__init__(message)
        self.code = code
        self.message = message


# =====================================================================================
# 2. INGESTION & PRÉTRAITEMENT
# =====================================================================================
_CONTROL_CHARS = re.compile(r"[\x00-\x08\x0b-\x1f\x7f]")


def clean_text(text: str, max_chars: int, warnings: List[str], field: str) -> str:
    """Supprime les caractères de contrôle, normalise les espaces, tronque proprement."""
    text = _CONTROL_CHARS.sub(" ", text or "")
    text = re.sub(r"\s+", " ", text).strip()
    if len(text) > max_chars:
        cut = text[:max_chars].rsplit(" ", 1)[0]
        warnings.append(f"Champ « {field} » tronqué à {max_chars} caractères ({len(text)} reçus).")
        text = cut
    return text


def has_content(text: str) -> bool:
    """Vrai s'il existe au moins un mot de 2 lettres ou plus (écarte « ??? !!! 123 »)."""
    return bool(re.search(r"[^\W\d_]{2,}", text, re.UNICODE))


def parse_request(data) -> RecommendRequest:
    try:
        return RecommendRequest.model_validate(data)
    except ValidationError as exc:
        details = "; ".join(
            f"{'.'.join(str(p) for p in e['loc'])}: {e['msg']}" for e in exc.errors()[:3]
        )
        raise InvalidInputError("INVALID_SCHEMA", f"Requête non conforme au contrat : {details}") from exc


def load_json_request(path: Path) -> RecommendRequest:
    if not path.exists():
        raise InvalidInputError("FILE_NOT_FOUND", f"Fichier introuvable : {path}")
    raw = path.read_text(encoding="utf-8-sig")
    if not raw.strip():
        raise InvalidInputError("EMPTY_INPUT", f"Fichier vide : {path.name}")
    try:
        data = json.loads(raw)
    except json.JSONDecodeError as exc:
        raise InvalidInputError("INVALID_JSON", f"JSON corrompu dans {path.name} : {exc.msg} (ligne {exc.lineno})") from exc
    return parse_request(data)


def load_catalogue(path: Path = DATA_DIR / "themes_catalog.csv") -> List[ThemeIn]:
    if not path.exists():
        raise InvalidInputError("FILE_NOT_FOUND", f"Catalogue introuvable : {path}")
    with path.open(encoding="utf-8-sig", newline="") as f:
        rows = list(csv.DictReader(f))
    try:
        return [
            ThemeIn(
                theme_id=int(r["theme_id"]),
                title=r["title"],
                description=r["description"],
                level=r["level"],
                prerequisites=r.get("prerequisites", ""),
                keywords=[k.strip() for k in r.get("keywords", "").split(";") if k.strip()],
            )
            for r in rows
        ]
    except (KeyError, ValueError, ValidationError) as exc:
        raise InvalidInputError("INVALID_CATALOGUE", f"Catalogue illisible : {exc}") from exc


def load_profiles(path: Path = DATA_DIR / "profiles_test.csv") -> List[dict]:
    if not path.exists():
        raise InvalidInputError("FILE_NOT_FOUND", f"Profils introuvables : {path}")
    with path.open(encoding="utf-8-sig", newline="") as f:
        return list(csv.DictReader(f))


def load_popular_ids() -> List[int]:
    """Thèmes populaires de repli (fournis par Spring Boot via la vue v_popular_themes en production)."""
    example = DATA_DIR / "recommend_request_example.json"
    try:
        return [int(i) for i in json.loads(example.read_text(encoding="utf-8-sig"))["popular_theme_ids"]]
    except Exception:
        return [2, 17, 21]


def make_request(candidate_id: int, objectives: str, skills: str, level, themes, popular_ids) -> RecommendRequest:
    return parse_request(
        {
            "candidate_id": candidate_id,
            "profile": {"objectives": objectives, "skills": skills, "level": level},
            "themes": [t.model_dump() for t in themes],
            "popular_theme_ids": popular_ids,
        }
    )


def theme_text(theme: ThemeIn) -> str:
    """Texte indexé pour un thème : titre, description et mots-clés."""
    return f"{theme.title}. {theme.description} Mots-clés : {', '.join(theme.keywords)}."


# =====================================================================================
# 3. MOTEURS D'EMBEDDINGS (inférence)
# =====================================================================================
class TfidfBackend:
    """Moteur hors ligne (scikit-learn) : n-grammes de caractères + cosinus. Repli sans téléchargement."""

    name = "tfidf"
    default_min_score = 0.10

    def __init__(self):
        from sklearn.feature_extraction.text import TfidfVectorizer  # import ici : hors latence d'inférence

        self._vectorizer_cls = TfidfVectorizer
        self.vectorizer = None
        self.matrix = None

    def index(self, texts: List[str]) -> None:
        self.vectorizer = self._vectorizer_cls(
            analyzer="char_wb", ngram_range=(3, 5), strip_accents="unicode", lowercase=True, sublinear_tf=True
        )
        self.matrix = self.vectorizer.fit_transform(texts)

    def similarities(self, query: str) -> np.ndarray:
        return (self.matrix @ self.vectorizer.transform([query]).T).toarray().ravel()


class SentenceTransformerBackend:
    """Moteur principal : embeddings multilingues sentence-transformers + similarité cosinus."""

    name = "sentence-transformers"
    default_min_score = 0.15

    def __init__(self, model_name: str):
        from sentence_transformers import SentenceTransformer  # import tardif : lourd

        self.model = SentenceTransformer(model_name)
        self.matrix = None

    def _encode(self, texts: List[str]) -> np.ndarray:
        return self.model.encode(texts, normalize_embeddings=True, convert_to_numpy=True, show_progress_bar=False)

    def index(self, texts: List[str]) -> None:
        self.matrix = self._encode(texts)

    def similarities(self, query: str) -> np.ndarray:
        return self.matrix @ self._encode([query])[0]


def create_backend(settings: Settings) -> Tuple[object, str, List[str]]:
    """Retourne (moteur, version du modèle, notes). En mode auto, replie sur TF-IDF si le modèle est indisponible."""
    notes: List[str] = []
    if settings.backend in ("auto", "sentence-transformers"):
        try:
            return SentenceTransformerBackend(settings.model_name), settings.model_version, notes
        except Exception as exc:  # ImportError, pas de réseau pour télécharger le modèle, etc.
            if settings.backend == "sentence-transformers":
                raise InvalidInputError(
                    "MODEL_UNAVAILABLE", f"Modèle {settings.model_name} indisponible : {type(exc).__name__}: {exc}"
                ) from exc
            notes.append(f"sentence-transformers indisponible ({type(exc).__name__}) : repli sur TF-IDF hors ligne.")
    elif settings.backend != "tfidf":
        raise InvalidInputError("INVALID_CONFIG", f"AI_EMBEDDING_BACKEND inconnu : {settings.backend}")
    return TfidfBackend(), "tfidf-char-v1", notes


# =====================================================================================
# 4. PIPELINE : INFÉRENCE + VALIDATION + MÉTRIQUES
# =====================================================================================
class Recommender:
    def __init__(self, backend, model_version: str, settings: Settings):
        self.backend = backend
        self.model_version = model_version
        self.settings = settings
        self.min_score = settings.min_score if settings.min_score is not None else backend.default_min_score
        self._index_key: Optional[str] = None

    # -- indexation du catalogue (mise en cache : le catalogue change rarement) --
    def _ensure_index(self, themes: List[ThemeIn]) -> None:
        texts = [theme_text(t) for t in themes]
        key = hashlib.md5("\n".join(f"{t.theme_id}|{x}" for t, x in zip(themes, texts)).encode()).hexdigest()
        if key != self._index_key:
            self.backend.index(texts)
            self._index_key = key

    @staticmethod
    def _matched_keywords(profile_text: str, theme: ThemeIn) -> List[str]:
        haystack = fold(profile_text)
        found = [k for k in theme.keywords if re.search(rf"(?<!\w){re.escape(fold(k))}(?!\w)", haystack)]
        return found[:5]

    @staticmethod
    def _reason(profile: ProfileIn, theme: ThemeIn, matched: List[str]) -> str:
        head = f"Votre profil mentionne {', '.join(matched[:3])}" if matched else "Proximité sémantique avec votre objectif"
        if profile.level is None:
            tail = f"niveau du thème : {theme.level}"
        else:
            diff = LEVEL_RANK[theme.level] - LEVEL_RANK[profile.level]
            tail = (
                "niveau adapté au vôtre" if diff == 0
                else f"niveau supérieur au vôtre, prérequis : {theme.prerequisites or 'aucun'}" if diff > 0
                else "niveau inférieur au vôtre, utile pour consolider"
            )
        return f"{head} ({tail})."

    def _fallback(self, request: RecommendRequest, warnings: List[str], started: float) -> AIAnalysisResult:
        """Repli popular_fallback : thèmes populaires, score 0.0, avertissement visible."""
        by_id = {t.theme_id: t for t in request.themes}
        ids = [i for i in request.popular_theme_ids if i in by_id]
        ids += [t.theme_id for t in request.themes if t.theme_id not in ids]  # complète si moins de 3
        items = [
            RecommendationItem(
                theme_id=i, theme_name=by_id[i].title, score=0.0, matched_keywords=[],
                reason="Thème parmi les plus demandés.",
            )
            for i in ids[: self.settings.top_k]
        ]
        return self._finalize(request, "popular_fallback", items, warnings, started)

    def _finalize(self, request, strategy, items, warnings, started) -> AIAnalysisResult:
        latency_ms = int(round((time.perf_counter() - started) * 1000))
        warnings = list(warnings)
        if latency_ms > self.settings.latency_budget_ms:
            warnings.append(f"Latence {latency_ms} ms supérieure au budget de {self.settings.latency_budget_ms} ms.")
        result = AIAnalysisResult(
            candidate_id=request.candidate_id, strategy=strategy, recommendations=items,
            warnings=warnings, model_version=self.model_version, latency_ms=latency_ms,
        )
        # Anti-hallucination : tout theme_id renvoyé doit exister dans le catalogue reçu
        known = {t.theme_id for t in request.themes}
        unknown = [r.theme_id for r in result.recommendations if r.theme_id not in known]
        if unknown:
            raise InvalidInputError("INVALID_OUTPUT", f"Thèmes inconnus dans la sortie : {unknown}")
        return result

    def recommend(self, request: RecommendRequest) -> AIAnalysisResult:
        started = time.perf_counter()
        warnings: List[str] = []  # réservés à l'utilisateur final (affichés dans l'interface)

        # --- 1. Ingestion & prétraitement ---
        objectives = clean_text(request.profile.objectives, self.settings.max_input_chars, warnings, "objectives")
        skills = clean_text(request.profile.skills, self.settings.max_input_chars, warnings, "skills")
        if not objectives and not skills:
            return self._fallback(request, warnings + ["Profil vide : recommandation basée sur la popularité."], started)
        profile_text = " ".join(x for x in (objectives, skills) if x)
        if not has_content(profile_text):
            return self._fallback(request, warnings + ["Profil illisible : recommandation basée sur la popularité."], started)

        # --- 2. Inférence : embeddings + similarité cosinus ---
        self._ensure_index(request.themes)
        sims = np.clip(self.backend.similarities(profile_text), 0.0, 1.0)
        order = np.argsort(-sims)[: self.settings.top_k]
        if float(sims[order[0]]) < self.min_score:
            msg = (f"Confiance insuffisante (score maximal {sims[order[0]]:.2f} < seuil {self.min_score:.2f}) : "
                   "recommandation basée sur la popularité.")
            return self._fallback(request, warnings + [msg], started)

        # --- 3. Validation structurée + 4. Métriques ---
        items = []
        for idx in order:
            theme = request.themes[int(idx)]
            matched = self._matched_keywords(profile_text, theme)
            items.append(
                RecommendationItem(
                    theme_id=theme.theme_id, theme_name=theme.title, score=round(float(sims[idx]), 4),
                    matched_keywords=matched, reason=self._reason(request.profile, theme, matched),
                )
            )
        return self._finalize(request, "embedding_similarity", items, warnings, started)


def safe_recommend(recommender: Recommender, build_request) -> "AIAnalysisResult | AIErrorResult":
    """Exécute le pipeline sans jamais lever d'exception : renvoie un résultat OU une erreur explicite."""
    started = time.perf_counter()
    try:
        return recommender.recommend(build_request() if callable(build_request) else build_request)
    except InvalidInputError as exc:
        code, message = exc.code, exc.message
    except Exception as exc:  # filet de sécurité : aucune exception ne doit planter le script
        code, message = "INTERNAL_ERROR", f"{type(exc).__name__}: {exc}"
    return AIErrorResult(error_code=code, message=message, latency_ms=int(round((time.perf_counter() - started) * 1000)))


# =====================================================================================
# 5. AFFICHAGE CONSOLE, DÉMONSTRATIONS ET ÉVALUATION
# =====================================================================================
def banner(text: str) -> None:
    print("\n" + "=" * 78 + f"\n{text}\n" + "=" * 78)


def show(result, budget_ms: int) -> None:
    print(result.model_dump_json(indent=2))
    if isinstance(result, AIErrorResult):
        print(f"[ERREUR GÉRÉE] code={result.error_code} | {result.message}")
        return
    top = result.recommendations[0]
    ok = "OK" if (result.latency_ms or 0) <= budget_ms else "DÉPASSÉ"
    print(f"[OK] strategy={result.strategy} | top-1 = {top.theme_name} ({top.score:.2f}) | "
          f"latence = {result.latency_ms} ms (budget {budget_ms} ms : {ok})")


def run_demo(recommender: Recommender, ids: List[str]) -> None:
    themes, popular, rows = load_catalogue(), load_popular_ids(), {r["profile_id"]: r for r in load_profiles()}
    latencies = []
    for n, pid in enumerate(ids, start=1):
        if pid not in rows:
            print(f"[ERREUR GÉRÉE] Profil {pid} absent de profiles_test.csv")
            continue
        r = rows[pid]
        banner(f"ÉCHANTILLON {pid}  (data/profiles_test.csv)")
        print(f"Objectifs   : {r['objectives']}\nCompétences : {r['skills']}  |  Niveau : {r['level'] or '-'}")
        result = safe_recommend(recommender, lambda: make_request(n, r["objectives"], r["skills"], r["level"], themes, popular))
        show(result, recommender.settings.latency_budget_ms)
        if isinstance(result, AIAnalysisResult):
            latencies.append(result.latency_ms)
    if latencies:
        banner("MÉTRIQUES DE LA DÉMO")
        print(f"Échantillons traités : {len(latencies)} | 1er appel (indexation du catalogue incluse) : {latencies[0]} ms")
        print(f"Latence moyenne : {sum(latencies) / len(latencies):.0f} ms | maximale : {max(latencies)} ms "
              f"| objectif < {recommender.settings.latency_budget_ms} ms")


def run_edge_cases(recommender: Recommender, only: Optional[List[int]] = None) -> None:
    themes, popular = load_catalogue(), load_popular_ids()
    budget = recommender.settings.latency_budget_ms
    cases = [
        ("1. Profil vide (aucun texte)", lambda: make_request(101, "", "", None, themes, popular)),
        ("2. Texte bruité, sans aucun mot (« ??? !!! 12345 ### »)", lambda: make_request(102, "??? !!! 12345 ###", "@@ ##", None, themes, popular)),
        ("3. Texte démesuré (12 000 caractères)", lambda: make_request(103, "Je veux apprendre le développement web avec React. " * 240, "JavaScript", "DEBUTANT", themes, popular)),
        ("4. Niveau invalide (« EXPERT »)", lambda: make_request(104, "Je veux apprendre Java", "", "EXPERT", themes, popular)),
        ("5. Fichier JSON vide (data/edge_cases/empty_file.json)", lambda: load_json_request(DATA_DIR / "edge_cases" / "empty_file.json")),
        ("6. Fichier JSON corrompu (data/edge_cases/corrupted_request.json)", lambda: load_json_request(DATA_DIR / "edge_cases" / "corrupted_request.json")),
        ("7. Requête hors contrat (data/edge_cases/invalid_level_request.json)", lambda: load_json_request(DATA_DIR / "edge_cases" / "invalid_level_request.json")),
        ("8. Catalogue vide (data/edge_cases/empty_catalogue_request.json)", lambda: load_json_request(DATA_DIR / "edge_cases" / "empty_catalogue_request.json")),
    ]
    handled, selected = 0, [(n, c) for n, c in enumerate(cases, start=1) if not only or n in only]
    for _, (title, build) in selected:
        banner(f"CAS LIMITE {title}")
        result = safe_recommend(recommender, build)
        if isinstance(result, AIAnalysisResult):  # on n'affiche que les points utiles pour un cas dégradé
            print(f"strategy = {result.strategy}\nwarnings = {result.warnings}")
            print(f"recommandations = {[r.theme_name for r in result.recommendations]} | latence = {result.latency_ms} ms")
        else:
            show(result, budget)
        handled += 1
    banner(f"BILAN : {handled}/{len(selected)} cas limites traités sans plantage")


def run_evaluate(recommender: Recommender) -> None:
    themes, popular = load_catalogue(), load_popular_ids()
    rows, hits, latencies, errors = load_profiles(), 0, [], 0
    banner(f"ÉVALUATION : précision top-3 sur {len(rows)} profils étiquetés (data/profiles_test.csv)")
    for n, r in enumerate(rows, start=1):
        result = safe_recommend(recommender, lambda: make_request(n, r["objectives"], r["skills"], r["level"], themes, popular))
        if isinstance(result, AIErrorResult):
            errors += 1
            print(f"{r['profile_id']}  ERREUR {result.error_code}")
            continue
        got = [x.theme_id for x in result.recommendations]
        if r["expected_strategy"] == "popular_fallback":
            ok = result.strategy == "popular_fallback"
            expected = "popular_fallback"
        else:
            expected_ids = [int(i) for i in r["expected_theme_ids"].split(";")]
            ok, expected = any(i in got for i in expected_ids), expected_ids
        hits += ok
        latencies.append(result.latency_ms)
        print(f"{r['profile_id']}  {'OK ' if ok else 'KO '} attendu={expected} top3={got} ({result.latency_ms} ms)")
    total = len(rows)
    print(f"\nPrécision top-3 : {hits}/{total} = {100 * hits / total:.0f} %  (objectif : 70 % minimum)")
    if latencies:
        print(f"Latence moyenne : {sum(latencies) / len(latencies):.0f} ms | maximale : {max(latencies)} ms | erreurs : {errors}")


# =====================================================================================
# 6. POINT D'ENTRÉE
# =====================================================================================
def main(argv: Optional[List[str]] = None) -> int:
    parser = argparse.ArgumentParser(description="PoC IA e-Training Reco : recommandation de thèmes par embeddings.")
    parser.add_argument("--profile", nargs="+", metavar="ID", help="profils de data/profiles_test.csv (ex. P01 P07)")
    parser.add_argument("--text", help="objectifs du candidat en texte libre")
    parser.add_argument("--skills", default="", help="compétences (avec --text)")
    parser.add_argument("--level", default=None, help="DEBUTANT | INTERMEDIAIRE | AVANCE (avec --text)")
    parser.add_argument("--input", type=Path, help="fichier JSON au format du contrat POST /recommend")
    parser.add_argument("--edge-cases", nargs="*", type=int, metavar="N", help="démontre les cas limites (tous, ou seulement les numéros donnés : --edge-cases 1 4 6)")
    parser.add_argument("--evaluate", action="store_true", help="précision top-3 sur les profils étiquetés")
    parser.add_argument("--backend", choices=["auto", "sentence-transformers", "tfidf"], help="force le moteur d'embeddings")
    args = parser.parse_args(argv)

    settings = Settings.from_env()
    if args.backend:
        settings = Settings(**{**settings.__dict__, "backend": args.backend})

    # Chargement du moteur (hors mesure de latence : il se fait une seule fois au démarrage du service)
    t0 = time.perf_counter()
    try:
        backend, model_version, notes = create_backend(settings)
    except InvalidInputError as exc:
        print(AIErrorResult(error_code=exc.code, message=exc.message).model_dump_json(indent=2))
        print("[ERREUR GÉRÉE] Astuce : AI_EMBEDDING_BACKEND=tfidf pour fonctionner hors ligne.")
        return 1
    load_ms = int(round((time.perf_counter() - t0) * 1000))
    recommender = Recommender(backend, model_version, settings)

    banner("e-Training Reco - PoC d'inférence IA (Séance 3)")
    print(f"Moteur : {backend.name} | model_version : {model_version} | seuil de confiance : {recommender.min_score:.2f}")
    print(f"Chargement du modèle : {load_ms} ms (une seule fois au démarrage, hors latence d'inférence)")
    for note in notes:
        print(f"[INFO] {note}")

    if args.evaluate:
        run_evaluate(recommender)
    elif args.edge_cases is not None:
        run_edge_cases(recommender, args.edge_cases)
    elif args.input:
        show(safe_recommend(recommender, lambda: load_json_request(args.input)), settings.latency_budget_ms)
    elif args.text is not None:
        themes, popular = load_catalogue(), load_popular_ids()
        show(safe_recommend(recommender, lambda: make_request(1, args.text, args.skills, args.level, themes, popular)),
             settings.latency_budget_ms)
    else:
        run_demo(recommender, args.profile or ["P02", "P08", "P13"])
    return 0


if __name__ == "__main__":
    sys.exit(main())

"""Tests du pipeline d'inférence : cas limites, évaluation de la précision et ligne de commande."""
import pytest

import poc_inference as poc


def test_cas_limites_traites_sans_plantage(capsys):
    assert poc.main(["--backend", "tfidf", "--edge-cases"]) == 0
    assert "8/8 cas limites" in capsys.readouterr().out


def test_precision_top3_au_dessus_de_l_objectif(capsys):
    assert poc.main(["--backend", "tfidf", "--evaluate"]) == 0
    line = next(x for x in capsys.readouterr().out.splitlines() if x.startswith("Précision top-3"))
    hits, total = line.split(":")[1].split("=")[0].strip().split("/")
    assert int(hits) / int(total) >= 0.70


@pytest.mark.parametrize("args", [
    [],
    ["--profile", "P02", "INCONNU"],
    ["--text", "Je veux créer une application mobile", "--level", "DEBUTANT"],
    ["--input", str(poc.DATA_DIR / "recommend_request_example.json")],
    ["--input", str(poc.DATA_DIR / "absent.json")],
])
def test_ligne_de_commande(args, capsys):
    assert poc.main(["--backend", "tfidf", *args]) == 0
    assert capsys.readouterr().out


def test_moteur_inconnu():
    with pytest.raises(poc.InvalidInputError):
        poc.create_backend(poc.Settings(backend="inconnu"))

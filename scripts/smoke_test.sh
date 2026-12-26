#!/usr/bin/env bash
# Recette de bout en bout : inscription, analyse IA, refus d'une saisie invalide.
# Usage : bash scripts/smoke_test.sh [URL]      (défaut : http://localhost:3000)
# Crée un compte de test « smoke-…@example.com » à chaque exécution.
set -euo pipefail
BASE="${1:-http://localhost:3000}"; BASE="${BASE%/}"
JAR="$(mktemp)"; OUT="$(mktemp)"; trap 'rm -f "$JAR" "$OUT"' EXIT

csrf() { curl -fsS -c "$JAR" -b "$JAR" "$BASE/api/v1/auth/csrf" | sed -E 's/.*"token":"([^"]+)".*/\1/'; }
post() {  # post <chemin> <json> : écrit la réponse dans $OUT, affiche le code HTTP
  curl -sS -o "$OUT" -w '%{http_code}' -c "$JAR" -b "$JAR" -H 'Content-Type: application/json' \
    -H "Origin: $BASE" -H "X-XSRF-TOKEN: $(csrf)" --data "$2" "$BASE$1"
}
check() {  # check <libellé> <code attendu> <code reçu>
  if [ "$2" = "$3" ]; then echo "OK  $1 ($3)"; else echo "KO  $1 : attendu $2, reçu $3"; cat "$OUT"; echo; exit 1; fi
}

check "page d'accueil" 200 "$(curl -sS -o "$OUT" -w '%{http_code}' "$BASE/")"
EMAIL="smoke-$(date +%s)@example.com"
check "inscription" 201 "$(post /api/v1/auth/register "{\"firstName\":\"Test\",\"lastName\":\"Recette\",\"email\":\"$EMAIL\",\"password\":\"Recette-$(date +%s)\"}")"
check "analyse IA persistée" 201 "$(post /api/v1/analyze '{"objectives":"Je souhaite créer des applications mobiles pour Android et iOS","skills":"JavaScript","level":"INTERMEDIAIRE"}')"
cat "$OUT"; echo
check "saisie trop courte refusée" 422 "$(post /api/v1/analyze '{"objectives":"abc"}')"
echo "Recette réussie."

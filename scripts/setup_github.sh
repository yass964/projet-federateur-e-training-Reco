#!/usr/bin/env bash
# Initialise le dépôt GitHub, les branches, les collaborateurs, les labels MoSCoW,
# les issues (User Stories) et le tableau GitHub Projects.
#
# Prérequis : GitHub CLI (https://cli.github.com), connecté avec :
#   gh auth login
#   gh auth refresh -s project      # nécessaire pour GitHub Projects
#
# Utilisation (depuis la racine du dossier) :
#   export COLLABORATORS="login-ibtihel login-mariem login-yassine login-enseignant"
#   bash scripts/setup_github.sh
set -euo pipefail

REPO="projet-federateur-e-training-Reco"
VISIBILITY="--private"            # remplacer par --public si souhaité
PROJECT_TITLE="Backlog e-Training Reco"
COLLABORATORS="${COLLABORATORS:-}"

command -v gh >/dev/null || { echo "GitHub CLI (gh) introuvable."; exit 1; }
gh auth status >/dev/null
OWNER="$(gh api user --jq .login)"
echo ">> Compte : $OWNER  |  Dépôt : $OWNER/$REPO"

# 1. Dépôt, branches main et develop
[ -d .git ] || git init -b main
git add -A
git diff --cached --quiet || git commit -m "chore: initialisation du dépôt (README, fiche de cadrage, backlog)"
git branch -M main
if ! gh repo view "$OWNER/$REPO" >/dev/null 2>&1; then
  gh repo create "$OWNER/$REPO" $VISIBILITY --source=. --remote=origin \
    --description "e-Training Reco - recommandation IA de thèmes de formation (Spring Boot, React, FastAPI, PostgreSQL)"
fi
git push -u origin main
git branch develop 2>/dev/null || true
git push -u origin develop

# 2. Collaborateurs (équipe + enseignant)
for u in $COLLABORATORS; do
  echo ">> Invitation de $u"
  gh api -X PUT "repos/$OWNER/$REPO/collaborators/$u" -f permission=push >/dev/null || echo "   échec pour $u"
done

# 3. Labels MoSCoW
gh label create "Must Have"   --color DC2626 --description "Indispensable au MVP"        --force -R "$OWNER/$REPO"
gh label create "Should Have" --color EA580C --description "Forte valeur ajoutée"        --force -R "$OWNER/$REPO"
gh label create "Could Have"  --color 16A34A --description "Bonus si l'équipe est en avance" --force -R "$OWNER/$REPO"
gh label create "user-story"  --color 57534E --description "User Story du backlog"       --force -R "$OWNER/$REPO"

# 4. Projet Kanban
PNUM="$(gh project create --owner "$OWNER" --title "$PROJECT_TITLE" --format json --jq .number)"
gh project link "$PNUM" --owner "$OWNER" --repo "$OWNER/$REPO" || true
echo ">> Projet n°$PNUM créé"

# 5. Issues = User Stories, ajoutées au projet
while IFS='|' read -r id title prio module; do
  [ -z "$id" ] && continue
  url="$(gh issue create -R "$OWNER/$REPO" \
        --title "$id - $title" \
        --body-file "backlog/$id.md" \
        --label "$prio" --label "user-story")"
  gh project item-add "$PNUM" --owner "$OWNER" --url "$url" >/dev/null
  echo "   $id ajoutée : $url"
done < backlog/manifest.txt

echo
echo "Terminé. Dernière étape manuelle : dans l'onglet Projects, ajouter une vue 'Board' (Kanban)"
echo "avec les colonnes Todo / In Progress / Done, groupée par Status."
echo "https://github.com/users/$OWNER/projects/$PNUM"

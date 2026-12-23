#!/usr/bin/env bash
# Sync one branch from the upstream repo (remote "usman", github.com/Usman228811/montization-kit)
# into this repo as a single nhtechnology commit, without merging upstream history.
#
# The new commit sits on top of <base-ref> and its tree is usman/<branch> with the nhtechnology
# branding applied: LICENSE_ENDPOINT sheet URL, com.github.nhtechnology coordinates, version
# upstream + ".1", nh contact email in README, and LICENSE from origin/master. It fails if any
# upstream branding is left over. The result is left in the local branch sync/<branch> for review.
#
# Usage (from the repo root, after `git fetch usman` and `git fetch origin`):
#   tools/upstream-sync/sync.sh <branch> <base-ref> "<commit subject>"
#
# Examples:
#   tools/upstream-sync/sync.sh master origin/master "4.0.15.1 <what changed>"
#   tools/upstream-sync/sync.sh next-gen-pl sync/next-gen "1.0.21.1-ng-pl <what changed>"
#
# Then review with `git diff <base-ref> sync/<branch>`, and push and tag:
#   git push origin sync/<branch>:refs/heads/<branch>
#   git tag <version> sync/<branch> && git push origin refs/tags/<version>
set -euo pipefail
b="$1"; base="$2"; msg="$3"
repo="$(git rev-parse --show-toplevel)"
wt="${TEMP:-/tmp}/sync-wt-$b"

NH_NAME=nhtechnology
NH_EMAIL=347908672+nhtechnology@users.noreply.github.com
NH_URL='https://script.google.com/macros/s/AKfycbzfGHbTKu8L-IBcrPPH1c5rwpBi0DwWNzomdGhpUOYXI-KEGwtzkAHKHfU05wDuPvVPkA/exec'

cd "$repo"
git worktree remove --force "$wt" 2>/dev/null || true
git worktree add -q --detach "$wt" "$base"
cd "$wt"
git read-tree -u --reset "usman/$b"

# Files that exist only in this repo: keep them from <base-ref>
for p in tools/upstream-sync CLAUDE.md; do
  if git cat-file -e "$base:$p" 2>/dev/null; then git checkout -q "$base" -- "$p"; fi
done

sed -i -E 's#https://script\.google\.com/macros/s/[A-Za-z0-9_-]+/exec#'"$NH_URL"'#' \
  MonetizeKit/src/main/java/io/monetize/kit/sdk/core/utils/license/AdKitLicenseManager.kt
sed -i -E 's/com\.github\.Usman228811/com.github.nhtechnology/g; s/^(\s*version = ")([0-9]+\.[0-9]+\.[0-9]+)/\1\2.1/' \
  MonetizeKit/build.gradle.kts
sed -i -E 's/usman228811@gmail\.com/nh.technlogy@gmail.com/g; s/com\.github\.Usman228811:montization-kit:([0-9]+\.[0-9]+\.[0-9]+)/com.github.nhtechnology:adsKit:\1.1/g' \
  README.md
git show "origin/master:LICENSE" > LICENSE

if git grep -n -i "Usman228811\|montization-kit\|usman228811@\|AKfycbzzqX\|Usman Khan" -- . ":!tools/upstream-sync" ; then
  echo "Leftover upstream branding in $b, nothing committed"
  cd "$repo"; git worktree remove --force "$wt"
  exit 1
fi

git add -A
GIT_AUTHOR_NAME=$NH_NAME GIT_AUTHOR_EMAIL=$NH_EMAIL \
GIT_COMMITTER_NAME=$NH_NAME GIT_COMMITTER_EMAIL=$NH_EMAIL \
  git commit -q -m "$msg" -m "Synced with upstream $b $(git rev-parse --short "usman/$b")."
git branch -f "sync/$b" HEAD
echo "$b -> $(git log -1 --format='%h %an | %s')"
git diff --stat "$base" HEAD | tail -1
cd "$repo"; git worktree remove --force "$wt"

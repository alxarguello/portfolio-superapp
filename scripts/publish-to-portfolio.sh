#!/usr/bin/env bash
# Publish a curated snapshot of superapp-demo (the develop repo) to
# portfolio-superapp (the public release repo).
#
# What this does:
#   1. Pre-flight gates: clean working tree, tests green, README + LICENSE
#      present, demo signing key generated.
#   2. Resolve sibling clone of portfolio-superapp (clone if missing, ff-pull
#      if present).
#   3. Allowlist rsync curated content from source → sibling. Hard-excludes
#      .git/, .gradle/, .idea/, build/, .claude/, local.properties,
#      keystore/demo.pem, .env*, node_modules/, *.log.
#   4. Post-rsync assertion that nothing dangerous slipped through.
#   5. Commit with author = sibling's git config (Alex). NEVER appends a
#      Co-Authored-By trailer; the script asserts the commit message has
#      none before pushing.
#   6. Push to origin/main on portfolio-superapp.
#   7. If --tag is supplied: tag BOTH source (superapp-demo) and sibling
#      (portfolio-superapp) with the same name and push the tag to each
#      repo's origin. Source tag is the durable correlation marker; sibling
#      tag is what fires the release.yml workflow that builds the APK.
#
# Usage:
#   ./scripts/publish-to-portfolio.sh [flags]
#
# Flags:
#   --dry-run                  Run rsync with -n, skip commit + push.
#   --message <msg>            Override commit message (default:
#                              "chore: sync from superapp-demo @ <sha>").
#   --tag <name>               After push, tag both source + sibling repos
#                              with this name (e.g. v0.1.0). The sibling
#                              tag triggers .github/workflows/release.yml
#                              which builds the APK and creates the GitHub
#                              Release.
#   --skip-tests               Skip ./gradlew test pre-flight (warns).
#   --skip-clean-check         Skip clean-tree pre-flight (warns).
#   --portfolio-repo <path>    Override sibling clone path (default:
#                              ../portfolio-superapp). Also via
#                              $PORTFOLIO_REPO env var.

set -euo pipefail

cd "$(dirname "$0")/.."
SOURCE="$PWD"

# ---- defaults & arg parsing -------------------------------------------------

DRY_RUN=0
SKIP_TESTS=0
SKIP_CLEAN_CHECK=0
PORTFOLIO_REPO="${PORTFOLIO_REPO:-../portfolio-superapp}"
TAG=""
MESSAGE=""
PORTFOLIO_GIT_URL="git@github.com:alxarguello/portfolio-superapp.git"

while [[ $# -gt 0 ]]; do
    case "$1" in
        --dry-run) DRY_RUN=1; shift ;;
        --skip-tests) SKIP_TESTS=1; shift ;;
        --skip-clean-check) SKIP_CLEAN_CHECK=1; shift ;;
        --portfolio-repo) PORTFOLIO_REPO="$2"; shift 2 ;;
        --tag) TAG="$2"; shift 2 ;;
        --message) MESSAGE="$2"; shift 2 ;;
        -h|--help) sed -n '2,/^$/p' "$0" | sed 's/^# \{0,1\}//'; exit 0 ;;
        *) echo "Unknown arg: $1" >&2; exit 2 ;;
    esac
done

# Validate tag shape up-front (release.yml only fires for v*.*.* tags).
# We warn instead of failing so the user can override for hotfix shapes
# like v0.1.0-rc1 if they ever want to.
if [[ -n "$TAG" ]] && ! [[ "$TAG" =~ ^v[0-9]+\.[0-9]+\.[0-9]+$ ]]; then
    echo "WARN: Tag '$TAG' does not match v<major>.<minor>.<patch> — release.yml will NOT trigger an APK build for this tag." >&2
fi

# ---- pre-flight gates -------------------------------------------------------

step() { echo "==> $*"; }
warn() { echo "WARN: $*" >&2; }
die()  { echo "ERROR: $*" >&2; exit 1; }

step "Pre-flight: source repo state"

if [[ $SKIP_CLEAN_CHECK -eq 1 ]]; then
    warn "Skipping clean-tree check (--skip-clean-check)."
elif [[ -n "$(git status --porcelain)" ]]; then
    die "Source working tree is not clean. Commit or stash first, or rerun with --skip-clean-check."
fi

[[ -s "README.md" ]] || die "README.md is missing or empty. The portfolio needs a real README before publishing."
[[ -s "LICENSE" ]]   || die "LICENSE is missing. The portfolio needs a license before publishing."
[[ -f "keystore/demo.pem" ]] || die "keystore/demo.pem is missing. Run scripts/generate-demo-key.sh first (the script excludes it from the rsync; we just need to know it exists locally so the bundle-signature CI step works on the sibling)."

step "Pre-flight: tests"
if [[ $SKIP_TESTS -eq 1 ]]; then
    warn "Skipping ./gradlew test (--skip-tests)."
else
    ./gradlew test --quiet || die "./gradlew test failed. Fix tests or rerun with --skip-tests."
fi

# ---- resolve sibling clone --------------------------------------------------

step "Resolving sibling clone at: $PORTFOLIO_REPO"
if [[ ! -d "$PORTFOLIO_REPO/.git" ]]; then
    step "Sibling not found — cloning $PORTFOLIO_GIT_URL"
    git clone "$PORTFOLIO_GIT_URL" "$PORTFOLIO_REPO"
fi
SIBLING="$(cd "$PORTFOLIO_REPO" && pwd)"

step "Updating sibling main"
HAS_ORIGIN=0
if git -C "$SIBLING" remote get-url origin >/dev/null 2>&1; then
    HAS_ORIGIN=1
    git -C "$SIBLING" fetch origin
fi
if [[ $HAS_ORIGIN -eq 1 ]] && git -C "$SIBLING" rev-parse --verify origin/main >/dev/null 2>&1; then
    git -C "$SIBLING" checkout main 2>/dev/null || git -C "$SIBLING" checkout -b main origin/main
    git -C "$SIBLING" pull --ff-only origin main
else
    # Either sibling has no origin (local test sibling) or origin/main doesn't
    # exist yet (genuinely empty portfolio repo on first publish). Either way,
    # ensure we're on a local main branch.
    if [[ $HAS_ORIGIN -eq 0 ]]; then
        warn "Sibling has no 'origin' remote configured. Push step will be skipped."
    else
        step "Sibling has no remote main yet — initializing local main."
    fi
    git -C "$SIBLING" checkout -B main
fi

# Sanity: ensure sibling's git author is configured (we don't override it; the
# commit lands authored by whoever sibling git config says).
SIBLING_AUTHOR_NAME="$(git -C "$SIBLING" config user.name || true)"
SIBLING_AUTHOR_EMAIL="$(git -C "$SIBLING" config user.email || true)"
[[ -n "$SIBLING_AUTHOR_NAME" && -n "$SIBLING_AUTHOR_EMAIL" ]] || \
    die "Sibling has no git user.name/user.email configured. Set them in $SIBLING/.git/config or your global config."
step "Sibling author: $SIBLING_AUTHOR_NAME <$SIBLING_AUTHOR_EMAIL>"

# ---- rsync allowlist --------------------------------------------------------

# Filter rules processed in order; first match wins. Excludes for dangerous
# paths come BEFORE includes so they win even when their parent dir is
# included.
RSYNC_FILTERS=(
    # Hard excludes — never sync these, even if a parent dir is included.
    # Use **/<dir>/ so nested caches (e.g. build-logic/.gradle/, vertical/*/build/)
    # are excluded too, not just top-level ones.
    --exclude='/.git/'
    --exclude='**/.gradle/'
    --exclude='**/.idea/'
    --exclude='**/.kotlin/'
    --exclude='**/.claude/'
    --exclude='**/build/'
    --exclude='**/local.properties'
    --exclude='**/*.iml'
    --exclude='**/.DS_Store'
    --exclude='**/node_modules/'
    --exclude='**/*.log'
    --exclude='**/.env'
    --exclude='**/.env.*'
    --exclude='/keystore/demo.pem'

    # Internal docs — detailed reference versions stay on superapp-demo only.
    --exclude='/docs/internal/'
    --exclude='/docs/internal/**'

    # Top-level directories — included with all contents.
    --include='/app/'
    --include='/app/**'
    --include='/build-logic/'
    --include='/build-logic/**'
    --include='/benchmark/'
    --include='/benchmark/**'
    --include='/docs/'
    --include='/docs/**'
    --include='/gradle/'
    --include='/gradle/**'
    --include='/keystore/'
    --include='/keystore/**'
    --include='/lib/'
    --include='/lib/**'
    --include='/rn-bundles/'
    --include='/rn-bundles/**'
    --include='/scripts/'
    --include='/scripts/**'
    --include='/test-shared/'
    --include='/test-shared/**'
    --include='/vertical/'
    --include='/vertical/**'
    --include='/.github/'
    --include='/.github/**'

    # Top-level files.
    --include='/.gitignore'
    --include='/ARCHITECTURE.md'
    --include='/CLAUDE.md'
    --include='/EXECUTION_PLAN.md'
    --include='/LICENSE'
    --include='/README.md'
    --include='/build.gradle.kts'
    --include='/gradle.properties'
    --include='/gradlew'
    --include='/gradlew.bat'
    --include='/settings.gradle.kts'

    # Default deny for everything else.
    --exclude='*'
)

RSYNC_OPTS=(-av --delete)
if [[ $DRY_RUN -eq 1 ]]; then
    RSYNC_OPTS+=(--dry-run)
fi

step "Rsync source → sibling$([[ $DRY_RUN -eq 1 ]] && echo " (DRY RUN)")"
rsync "${RSYNC_OPTS[@]}" "${RSYNC_FILTERS[@]}" "$SOURCE/" "$SIBLING/"

# ---- post-rsync assertion ---------------------------------------------------

step "Post-rsync safety assertion"
unsafe="$(find "$SIBLING" \
    -path "$SIBLING/.git" -prune -o \
    \( -name 'demo.pem' \
       -o -name 'local.properties' \
       -o -name '.claude' \
       -o -name '.env' \
    \) -print 2>/dev/null || true)"
if [[ -n "$unsafe" ]]; then
    die "Dangerous files survived the rsync filter:
$unsafe
Refusing to publish. Fix the filter rules in publish-to-portfolio.sh."
fi
step "Safety assertion: clean."

# ---- post-rsync URL rewrites ------------------------------------------------
#
# The README's CI badge points at superapp-demo (the dev repo, where Alex can
# preview before publishing). For the published version on portfolio-superapp,
# rewrite to point at portfolio-superapp's own CI workflow so public visitors
# see live status from a public repo's badge.
#
# Pattern is narrow on purpose: only the badge / actions URL substring is
# rewritten — other mentions of "alxarguello/superapp-demo" (e.g. the README
# section that names the develop repo deliberately) are left alone.

if [[ $DRY_RUN -eq 0 ]]; then
    step "Rewriting CI badge URL: superapp-demo → portfolio-superapp"
    if [[ -f "$SIBLING/README.md" ]]; then
        # macOS sed and GNU sed have different -i conventions; use a portable
        # in-place edit via a temp file.
        tmp="$(mktemp)"
        sed 's|alxarguello/superapp-demo/actions/workflows/ci.yml|alxarguello/portfolio-superapp/actions/workflows/ci.yml|g' \
            "$SIBLING/README.md" > "$tmp"
        mv "$tmp" "$SIBLING/README.md"
    fi
fi

if [[ $DRY_RUN -eq 1 ]]; then
    step "Dry run complete. No commit, no push."
    exit 0
fi

# ---- commit & push ----------------------------------------------------------

cd "$SIBLING"

HAS_CHANGES=1
if git diff --quiet && git diff --cached --quiet && [[ -z "$(git status --porcelain)" ]]; then
    HAS_CHANGES=0
    if [[ -z "$TAG" ]]; then
        step "No changes in sibling and no --tag — nothing to do."
        exit 0
    fi
    step "No content changes in sibling, but --tag $TAG was supplied — proceeding to tag existing HEAD."
fi

if [[ $HAS_CHANGES -eq 1 ]]; then
    step "Staging changes in sibling"
    git add -A
fi

SOURCE_SHA="$(git -C "$SOURCE" rev-parse --short HEAD)"
COMMIT_MSG="${MESSAGE:-chore: sync from superapp-demo @ $SOURCE_SHA}"

# Hard guard: no AI co-author trailer ever lands on the portfolio repo.
if grep -qiE '^Co-Authored-By:.*claude' <<<"$COMMIT_MSG"; then
    die "Refusing to commit: message contains a Co-Authored-By: Claude trailer."
fi

if [[ $HAS_CHANGES -eq 1 ]]; then
    step "Committing as $SIBLING_AUTHOR_NAME <$SIBLING_AUTHOR_EMAIL>"
    git commit -m "$COMMIT_MSG"

    # Paranoia: re-read the commit we just wrote and assert no AI trailer was
    # added by a commit hook or template.
    LAST_BODY="$(git log -1 --format='%B')"
    if grep -qiE '^Co-Authored-By:.*claude' <<<"$LAST_BODY"; then
        die "Last commit contains a Co-Authored-By: Claude trailer (added by a hook?). Refusing to push."
    fi

    if [[ $HAS_ORIGIN -eq 1 ]]; then
        step "Pushing sibling to origin/main"
        git push origin main
    else
        warn "Sibling has no origin — committed locally but did not push."
    fi
fi

# ---- dual-repo tagging ------------------------------------------------------
#
# When --tag is supplied, tag BOTH repos:
#   - superapp-demo (source / develop): durable correlation marker. Tagged
#     and pushed FIRST so that even if the sibling tag-push fails, the dev
#     tag is in place and recoverable manually.
#   - portfolio-superapp (sibling / public): tagged second. Pushing this
#     tag fires .github/workflows/release.yml which builds the APK and
#     creates the GitHub Release.

if [[ -n "$TAG" ]]; then
    # Tag-shape validation already happened during arg parsing.
    # Source repo (develop): tag local HEAD, push to source origin.
    SOURCE_HAS_ORIGIN=0
    if git -C "$SOURCE" remote get-url origin >/dev/null 2>&1; then
        SOURCE_HAS_ORIGIN=1
    fi

    if git -C "$SOURCE" rev-parse --verify "$TAG" >/dev/null 2>&1; then
        warn "Source already has tag '$TAG' — skipping source tag creation."
    else
        step "Tagging source (superapp-demo) HEAD with $TAG"
        git -C "$SOURCE" tag "$TAG"
    fi
    if [[ $SOURCE_HAS_ORIGIN -eq 1 ]]; then
        step "Pushing source tag $TAG → origin"
        git -C "$SOURCE" push origin "$TAG" || warn "Source tag push failed; tag exists locally."
    else
        warn "Source has no 'origin' remote — tag '$TAG' created locally only."
    fi

    # Sibling repo (public): tag the just-pushed sync commit, push to
    # sibling origin (this is what fires release.yml).
    if git -C "$SIBLING" rev-parse --verify "$TAG" >/dev/null 2>&1; then
        warn "Sibling already has tag '$TAG' — skipping sibling tag creation."
    else
        step "Tagging sibling (portfolio-superapp) HEAD with $TAG"
        git -C "$SIBLING" tag "$TAG"
    fi
    if [[ $HAS_ORIGIN -eq 1 ]]; then
        step "Pushing sibling tag $TAG → origin (this triggers release.yml)"
        git -C "$SIBLING" push origin "$TAG" || warn "Sibling tag push failed; tag exists locally."
    else
        warn "Sibling has no origin — tag '$TAG' created locally only; release.yml will not fire."
    fi
fi

step "Done. Sibling at: $SIBLING"

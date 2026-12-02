#!/usr/bin/env bash
# Applies auto-patches/<project>/*.patch to the source tree as uncommitted changes, the same
# way device/samsung/gtelwifi/apply-patches.sh does; already-applied patches are skipped.

set -euo pipefail

CARUNIT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
TOP="$(cd "$CARUNIT_DIR/../.." && pwd)"

apply_series() {
    local project="$1"
    local directory="$2"
    local patch
    local patches=()

    shopt -s nullglob
    patches=("$CARUNIT_DIR/auto-patches/$directory"/*.patch)
    shopt -u nullglob

    for patch in "${patches[@]}"; do
        echo "==> $project: $(basename "$patch")"

        if git -C "$TOP/$project" apply \
            --reverse --check "$patch" >/dev/null 2>&1; then
            echo "    already applied"
        elif git -C "$TOP/$project" apply \
            --check "$patch" >/dev/null 2>&1; then
            git -C "$TOP/$project" apply "$patch"
        else
            echo "ERROR: patch does not apply cleanly"
            echo "Project: $project"
            echo "Patch:   $patch"
            exit 1
        fi
    done
}

apply_series frameworks/base frameworks_base

echo "All car unit source patches applied."

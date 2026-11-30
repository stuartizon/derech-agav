#!/usr/bin/env bash
# Keeps screenshots of the app's screens on the `screenshots` branch and shows them on pull
# requests (ADR 0022). Run from the root of the repo by the App workflow, with GH_TOKEN,
# GH_REPO, GITHUB_SHA and GITHUB_RUN_ID set.
#
#   screenshots.sh fetch-main              Copy main's screenshots into app/build/outputs/roborazzi/
#   screenshots.sh publish-main            Replace main's screenshots with the ones just recorded
#   screenshots.sh publish-pr <pr-number>  Upload this run's changed and new screenshots, and
#                                          post or update a comment on the pull request
set -euo pipefail

branch=screenshots
outputs=app/build/outputs/roborazzi
summary=app/build/test-results/roborazzi/debug/results-summary.json
marker="<!-- app-screenshots -->"
worktree=$(mktemp -d)

# Checks out the screenshots branch into $worktree, starting it empty if it doesn't exist yet.
checkout_branch() {
    git config --global user.name "github-actions[bot]"
    git config --global user.email "41898282+github-actions[bot]@users.noreply.github.com"
    if git fetch --depth 1 origin "$branch" 2> /dev/null; then
        git worktree add --quiet "$worktree" FETCH_HEAD
        git -C "$worktree" checkout --quiet -B "$branch"
    else
        git worktree add --quiet --detach "$worktree"
        git -C "$worktree" checkout --quiet --orphan "$branch"
        git -C "$worktree" rm -r --quiet --cached .
        git -C "$worktree" clean -fdxq
    fi
}

# Commits everything in $worktree and pushes it, rebasing on pushes from other runs.
push_branch() {
    git -C "$worktree" add --all
    git -C "$worktree" commit --quiet -m "$1"
    for attempt in 1 2 3 4 5; do
        if git -C "$worktree" push --quiet origin "$branch"; then
            return
        fi
        sleep $((attempt * 2))
        git -C "$worktree" pull --quiet --rebase origin "$branch"
    done
    echo "error: couldn't push to the $branch branch" >&2
    exit 1
}

fetch_main() {
    mkdir -p "$outputs"
    if git fetch --depth 1 origin "$branch" 2> /dev/null && git cat-file -e FETCH_HEAD:main 2> /dev/null; then
        git archive FETCH_HEAD main | tar -x --strip-components 1 -C "$outputs"
        echo "Fetched main's screenshots from $(cat "$outputs/commit")"
    else
        echo "No screenshots of main yet, so every screen will show as new"
    fi
}

publish_main() {
    checkout_branch
    rm -rf "$worktree/main"
    mkdir -p "$worktree/main"
    cp "$outputs"/*.png "$worktree/main/"
    echo "$GITHUB_SHA" > "$worktree/main/commit"
    push_branch "Screenshots of main at ${GITHUB_SHA::7}"
}

# Prints an <img> tag for a screenshot on the screenshots branch.
img() {
    local path=$1 width=$2
    echo "<img src=\"https://raw.githubusercontent.com/$GH_REPO/$commit/$path\" width=\"$width\">"
}

publish_pr() {
    local pr=$1
    local dir="pr-$pr/$GITHUB_RUN_ID"
    local main_commit
    main_commit=$(cat "$outputs/commit" 2> /dev/null || echo "")

    checkout_branch
    mkdir -p "$worktree/$dir"
    local changed added unchanged
    changed=$(jq -r '.results[] | select(.type == "changed") | .golden_file_path' "$summary" | sort)
    added=$(jq -r '.results[] | select(.type == "added") | .golden_file_path' "$summary" | sort)
    unchanged=$(jq -r '.results[] | select(.type == "unchanged") | .golden_file_path' "$summary" | sort)
    for golden in $changed; do
        cp "${golden%.png}_compare.png" "$worktree/$dir/"
    done
    for golden in $added; do
        cp "${golden%.png}_actual.png" "$worktree/$dir/"
    done
    if [ -n "$changed$added" ]; then
        push_branch "Screenshots of pull request #$pr, run $GITHUB_RUN_ID"
    fi
    commit=$(git -C "$worktree" rev-parse HEAD 2> /dev/null || echo "")

    local body
    body=$(
        echo "$marker"
        echo "## Screenshots"
        echo
        if [ -n "$main_commit" ]; then
            echo "Compared with \`main\` at ${main_commit::7}."
        else
            echo "There are no screenshots of \`main\` yet, so every screen shows as new."
        fi
        echo
        if [ -z "$changed$added" ]; then
            echo "No visual changes."
        fi
        for golden in $changed; do
            local name
            name=$(basename "$golden" .png)
            echo "### Changed: $name"
            echo
            echo "Before, the difference, and after."
            echo
            img "$dir/${name}_compare.png" "100%"
            echo
        done
        if [ -n "$added" ]; then
            # New screens side by side, each named above its image.
            echo "### New"
            echo
            echo "<table><tr>"
            for golden in $added; do
                echo "<td valign=\"top\"><b>$(basename "$golden" .png)</b><br>$(img "$dir/$(basename "$golden" .png)_actual.png" "240")</td>"
            done
            echo "</tr></table>"
            echo
        fi
        if [ -n "$unchanged" ]; then
            echo "<details><summary>Unchanged ($(echo "$unchanged" | wc -l))</summary>"
            echo
            for golden in $unchanged; do
                echo "- $(basename "$golden" .png)"
            done
            echo
            echo "</details>"
        fi
        echo
        echo "_Screens are drawn by Robolectric, so the map is a stand-in._"
    )

    local existing
    existing=$(gh api "repos/$GH_REPO/issues/$pr/comments?per_page=100" \
        --jq "[.[] | select(.user.login == \"github-actions[bot]\" and (.body | startswith(\"$marker\")))][0].id // empty")
    if [ -n "$existing" ]; then
        gh api -X PATCH "repos/$GH_REPO/issues/comments/$existing" -f body="$body" > /dev/null
    else
        gh api "repos/$GH_REPO/issues/$pr/comments" -f body="$body" > /dev/null
    fi
}

case "${1:-}" in
    fetch-main) fetch_main ;;
    publish-main) publish_main ;;
    publish-pr) publish_pr "$2" ;;
    *)
        echo "Usage: $0 fetch-main | publish-main | publish-pr <pr-number>" >&2
        exit 1
        ;;
esac

# 0052. Put the story groups in the stories file

Date: 2026-12-28

## Context

My Tel Aviv is going to show the stories you've heard in groups, such as Places, split into subgroups, such as Kibbutzim, with a color for each group. Which group a story is in is a judgment about its content, and will change as stories are added and as we find better homes for some.

## Decision

- **`pipeline/data/lookup/story-groups.json` lists the groups by hand**, in the order the app shows them: each one's name, color, cover (the story whose image stands for it) and subgroups, with their stories by ID and English name. Every story the app plays is in exactly one subgroup, which a test checks.
- **`build-stories` puts them in the stories file**, in a `groups` list beside `stories`, with only the stories' IDs. The app takes everything about the groups from there, colors included, so they can change without a new app.
- **The stories file stays at format 4**, since an older app ignores the new list. An app with an older stories file has no groups until it downloads a newer one, and has to cope with that.

## Consequences

- A new story fails the tests until someone puts it in a subgroup.
- A color chosen in the pipeline has to be dark enough for the app's white text.

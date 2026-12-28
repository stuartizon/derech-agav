# 0052. Put the story groups in the stories file

Date: 2026-12-28

## Context

My Tel Aviv is going to show the stories you've heard in groups, such as Places, split into subgroups, such as Kibbutzim, with a color for each group. Which group a story is in is a judgment about its content, and will change as stories are added and as we find better homes for some.

## Decision

- **`pipeline/data/lookup/story-groups.json` lists the groups by hand**, in the order the app shows them: each one's ID, name, color, image and subgroups, which have an ID and a name.
- **Each story's entry in the translated street guide names its subgroup by ID.** It's put there by hand, and translating an entry again keeps it. The subgroup is with the rest of what we know about the story, and a story can't be in two. A test checks that every story the app plays has one.
- **Each group names its image by its SHA-256 on R2**, not by a story it belongs to, so a group can have an image of its own.
- **`build-stories` puts them in the stories file**, in a `groups` list beside `stories`, and gives each story its `subgroup`. The app takes everything about the groups from there, colors included, so they can change without a new app.
- **The stories file stays at format 4**, since an older app ignores both. An app with an older stories file has no groups until it downloads a newer one, and has to cope with that.

## Consequences

- A new story fails the tests until someone gives it a subgroup.
- A group or subgroup can be renamed without touching its stories, but its ID stays.
- A color chosen in the pipeline has to be dark enough for the app's white text.

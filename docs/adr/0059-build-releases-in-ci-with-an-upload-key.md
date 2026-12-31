# 0059. Build releases in CI, signed with an upload key

Date: 2026-12-31

## Context

Google Play takes a signed app bundle, with a higher build number for each upload. Every update has to be signed with the same key as the first one, so a lost key would end the app's updates. The repo is public, so no key can be in it.

## Decision

- **Google Play keeps the key that signs the app people install** (Play App Signing). We sign what we upload with an upload key, which Google Play can replace if it's lost or leaked.
- **A workflow builds the bundle**, by hand, on `main` only. It runs the tests first, and its run number is the app's build number.
- **The upload key and its password are GitHub Actions secrets**, with a copy kept by the owner.
- **Bundles are uploaded to the Play Console by hand.**

## Alternatives considered

- **Building releases on a developer's computer.** The build would depend on what's on that computer, and someone would have to keep track of the build number.
- **Uploading to the Play Console from CI.** It needs a service account with access to the Play Console, which isn't worth setting up for a few releases. It can be added later.

## Consequences

- Any release can be traced to its workflow run, and so to its commit.
- The app from Google Play and debug builds are signed with different keys, so they have different app IDs ([0020](0020-app-id-and-minimum-android-version.md)).
- Renaming or replacing the workflow's file would start its run numbers at 1 again, which Google Play would refuse.

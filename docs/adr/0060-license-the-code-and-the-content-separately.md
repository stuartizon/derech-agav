# 0060. License the code under Apache 2.0 and the content under CC BY-NC 4.0

Date: 2027-01-01

## Context

The repo is public, but it had no license, so nobody had the right to reuse any of it. It holds code, our own content, and data from sources with terms of their own ([0018](0018-content-sources-and-credits.md), [0027](0027-street-ids-from-the-national-street-register.md)), so one license can't cover everything.

## Decision

- **Code:** Apache License 2.0. It's short on conditions, it's what most of the Android libraries we use have, and it says that it doesn't cover the project's name.
- **Our stories, recordings and images:** Creative Commons Attribution-NonCommercial 4.0 (CC BY-NC 4.0). Anyone can share and adapt them with credit, but commercial use needs permission. The recordings are the stories read aloud, so they have the same terms.
- **Data from OpenStreetMap:** stays under the Open Database License, which asks for that. This includes `street-index.json`, which has OpenStreetMap's name for each street beside our own.
- **The Hebrew street guide, the street register and the Rubik font** keep their own terms.
- **The Derech Agav name and icon** aren't licensed.

[LICENSING.md](../../LICENSING.md) lists what's under which terms.

## Alternatives considered

- **GPL 3.0 for the code.** Published apps based on it would have to be open too, but we don't mind closed ones.
- **CC BY 4.0 for the content.** It would allow commercial use without asking.
- **All rights reserved for the content.** Everyone would have to ask, even for uses we're happy with.

## Consequences

- Versions already shared under these licenses stay under them, even if we change them later.
- The content isn't open source, since its license rules out commercial use. Only the code is.
- The recordings and images are made with AI, and how far copyright protects such work is unsettled, so their license may be hard to enforce.
- New data from another source needs its terms checked and a row in LICENSING.md.

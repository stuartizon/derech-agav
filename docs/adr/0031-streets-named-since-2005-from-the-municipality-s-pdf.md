# 0031. Take the streets named since 2005 from the municipality's PDF

Date: 2026-12-09

Supersedes the part of [0018](0018-content-sources-and-credits.md) that fills in streets named since 2005 from Wikidata and Wikipedia.

## Context

The street guide on Wikisource is the 2005 book, so streets named since then have no entry and no story: about 110 of the streets in the street shapes. The municipality publishes the people they're named after in a separate PDF, "אישים בשמות הרחובות של תל אביב-יפו משנת 2005", linked from the same [street guide page](https://www.tel-aviv.gov.il/Visitors/KnowTelAviv/Pages/streets.aspx) as the book's PDFs. That page says the guide's information is free to use, with credit to the municipality, the same terms and credit as the book. The PDF isn't on Wikisource, and the municipality's site turns away cloud machines.

## Decision

- `fetch-street-guide` adds the PDF's entries to `data/raw/street-guide.json`, after the book's, in the same shape, with no revision. An entry with the same name as one in the book updates it, keeping the book's name, since the PDF is newer.
- It reads the PDF with Poppler's `pdftotext`, installed in the pipeline's Docker image, which keeps Hebrew in reading order better than the Python PDF libraries we tried (pypdf jumbles it).
- It downloads the PDF from the municipality's site, so it runs on your own computer, or reads a copy you downloaded yourself.
- The stories credit the municipality, as for the book.

## Alternatives considered

- **Wikidata and Wikipedia, as 0018 planned.** The municipality's own entries are written for the street names, in the same voice as the book, and need no licence beyond the credit we give already.
- **A separate file for the PDF's entries.** Translation, matching and the checks all read one guide file, and the entries are the same shape, so they'd all have to read both.
- **Committing the PDF.** The parsed text is what's reviewed, as with the book, where we keep no copy of the pages.

## Consequences

- The PDF's entries are translated, respelled and given openings by `translate-street-guide` like the book's.
- About 60 of its entries are for streets OpenStreetMap doesn't have yet; a refresh that brings them in matches them by name.
- When the municipality adds streets to the PDF, someone fetches the guide again on their own computer.

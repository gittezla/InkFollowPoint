# Changelog

All notable changes to this project. Dates are in YYYY-MM-DD.

## Unreleased

### Added

- `inkfollowpoint-convert` 0.1.0: turns a Storyteller readaloud EPUB into a reader edition without audio and
  with a sentence time table (`META-INF/inkfollowpoint.ifp`). Command line and Docker image, Python standard
  library only. Subcommands `convert` (files or folders), `info` and `lookup`. Reports suspicious alignment
  (very short sentences, sentences at the start of a foreign audio file, overlaps).
- Time table format IFP1 ([docs/timetable-format.md](docs/timetable-format.md)).
- Draft of the phone to reader protocol ([docs/protocol.md](docs/protocol.md)).
- Private data check for commits and pushes (`scripts/check_private_data.py`, `.githooks/`), also run in CI.

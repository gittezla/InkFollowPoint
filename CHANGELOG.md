# Changelog

All notable changes to this project. Dates are in YYYY-MM-DD.

## Unreleased

### Added

- `inkfollowpoint-convert` 0.1.0: turns a Storyteller readaloud EPUB into a reader edition without audio and
  with a sentence time table (`META-INF/inkfollowpoint.ifp`). Command line and Docker image, Python standard
  library only. Subcommands `convert` (files or folders), `info` and `lookup`. Reports suspicious alignment
  (very short sentences, sentences at the start of a foreign audio file, overlaps).
- Time table format IFP1 ([docs/timetable-format.md](docs/timetable-format.md)).
- Phone to reader protocol version 1 ([docs/protocol.md](docs/protocol.md)) with fixed UUIDs and check values.
- Companion app 0.1.0 for Android 12 and newer (`companion/`): reads the Storyteller app's playback state
  through its media session and offers it to the reader over Bluetooth LE. Foreground service, English and
  German, no internet permission. CI builds a debug APK and runs the protocol unit tests.

### Changed

- Title normalisation for `book_id` keeps only letters and decimal digits (Unicode categories L* and Nd), so
  the Android app computes the same id with the standard library. Other digits such as Roman numerals or
  superscripts are dropped. Books converted before this change should be converted again.
- Private data check for commits and pushes (`scripts/check_private_data.py`, `.githooks/`), also run in CI.

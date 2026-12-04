# Changelog

All notable changes to this project. Dates are in YYYY-MM-DD.

## 0.1.0 (2026-12-04)

The first release: companion app 0.5.1, the firmware for the Xteink X4 Pro (CrossPoint 2.1.0-rc with follow
mode) and converter 0.2.1. The entries below are the work that led up to it.

### Added

- `inkfollowpoint-convert` 0.1.0: turns a Storyteller readaloud EPUB into a reader edition without audio and
  with a sentence time table (`META-INF/inkfollowpoint.ifp`). Command line and Docker image, Python standard
  library only. Subcommands `convert` (files or folders), `info` and `lookup`. Reports suspicious alignment
  (very short sentences, sentences at the start of a foreign audio file, overlaps).
- Time table format ([docs/timetable-format.md](docs/timetable-format.md)).
- Phone to reader protocol version 1 ([docs/protocol.md](docs/protocol.md)) with fixed UUIDs and check values.
- Companion app 0.1.0 for Android 12 and newer (`companion/`): reads the Storyteller app's playback state
  through its media session and offers it to the reader over Bluetooth LE. Foreground service, English and
  German, no internet permission. CI builds a debug APK and runs the protocol unit tests.
- Private data check for commits and pushes (`scripts/check_private_data.py`, `.githooks/`), also run in CI.
- Documentation for people who want to use it and for people who want to understand it: a new README, guides
  for setting up, using and troubleshooting (`docs/setup.md`, `docs/usage.md`, `docs/troubleshooting.md`),
  and technical documents on the architecture, the converter, the companion app, the firmware and development
  (`docs/architecture.md`, `docs/converter.md`, `docs/companion-app.md`, `docs/firmware.md`,
  `docs/development.md`). Places that still need a picture or a video are marked in the text and listed in
  `docs/media/README.md`.
- The first recording, V1: the reader next to the phone, following an audiobook over two page turns
  (`docs/media/demo-follow.gif`, and `demo-follow.mp4` with sound). It stands at the top of the README and
  in the usage and firmware documents.
- Screenshot S2, the companion app right after the first start (`docs/media/app-off.png`), in the README and
  in the setup guide. Screenshots go into the repository without the phone's Exif block.
- Recordings V3 (first start), V4 (mark styles) and V5 (a jump) as GIFs, and the photos P2 (reader menu) and
  P4 to P7 (the four mark styles, also put together as `docs/media/mark-styles.jpg` in the README).
- The setup guides say plainly which three files you need and where they come from: the app and the firmware
  from the Releases page, the converter from the source code of the release. The converter steps start from
  where the readaloud EPUB lies and what Python needs on Windows.
- Releases: the workflow `Release` builds the app signed with a release key on a tag `v*` and opens a draft
  release with the APK and checksums; the firmware file is added by hand. The key comes from two repository
  secrets and never enters the repository. How to make the key and a release: `docs/development.md`. Notes
  for the first release, 0.1.0, are in `.github/release-notes/v0.1.0.md`.
- Installing the firmware: one way, the tested one. First the official CrossPoint (for example 2.0.0),
  then InkFollowPoint once from the SD card. Other ways, such as "Custom .bin" in CrossPoint's web
  installer, are named as not tried.
- The remaining places that waited for pictures (P1, P3, P8 to P11, S1, S3 to S8) were dropped; the
  documentation is complete without them. `docs/media/README.md` now lists what is there and the rules for
  new pictures, among them: no metadata, no notifications, no wallpaper.
- The video of the firmware update (V2) was dropped: its marked places in the README and the setup guide are
  gone. The photo of the update screen (P1) stays; the other numbers are unchanged.
- `docs/bluetooth.md`: how the Bluetooth link works, explained without assuming knowledge of Bluetooth.
  `docs/firmware.md` now lists how the fork differs from CrossPoint, file by file with line counts. The
  pictures and videos the documentation waits for are numbered (V1 to V5, P1 to P11, S1 to S8). V1
  is the presentation video at the top of the README; photos and screenshots are numbered in the order in
  which they are recorded.
- The README is now the whole explanation on one page: setting up, using it, how the Bluetooth link
  works, how the reader finds the sentence and the page, how the firmware differs from CrossPoint, and what
  to do when it does not work. The documents in `docs/` remain as the deeper reference.
- `docs/security.md` and a section "Security" in the README: who can listen to the Bluetooth link, who can
  interfere with it, what a bad file can do, what is left open and what could be added.

### Changed

- `inkfollowpoint-convert` 0.2.1 counts named entities exactly like the reader: the HTML 4 set and `&apos;` as
  one character, any other as written. A golden chapter is shared with the firmware's host test.
- Companion app 0.1.1: advertises four times a second so the reader finds the phone within seconds, sends a
  fresh state when a reader subscribes, repeats a notification Android did not accept, and reports "paused"
  when the player disappears while playing.
- Companion app 0.2.0: the single screen is now an overview. A status chip, a card for the audiobook (book,
  audio file, position with a progress bar, speed), a card for the reader (connection, last message, messages
  sent, book id) and the three steps, ticked off as they are done. Follows the system's light and dark mode.
- Companion app 0.3.0: choose how the reader marks the spoken text (line, bar in the margin, frame, gray
  background or none) and how much (whole sentence or about six words); a play and pause button for the
  audiobook; a link to the source. Protocol: the choice travels in flags bits 2 to 5, older apps and readers
  keep working.
- Companion app 0.3.1: English only. The German translation is gone, and numbers no longer follow the
  phone's language.
- Companion app 0.4.0: buttons to jump 15 seconds back and forward (across audio files where the player
  allows it) next to play and pause, a button that opens Storyteller, and the mark styles in a new order
  (line, frame, gray background, bar in the margin, none).
- Companion app 0.5.0: a timing slider that moves the mark up to two seconds earlier or later (the app
  sends a shifted position, the protocol is unchanged); three buttons in the notification (15 seconds back,
  play or pause, stop following); a Quick Settings tile that switches following on and off; a sleep timer
  that pauses the audiobook after 15 to 60 minutes or at the end of the audio file that is playing. Built
  and unit-tested, not yet tried on a phone.
- Companion app 0.5.1: while the gray background is chosen, a note under the styles says that letters of
  the previous page can show through it on the reader. The style stays; nothing else changes.
- Firmware (separate repository), built and not yet tested on a device:
  - The reader lays out the first pages of the next chapter while the current one is read, so the change of
    chapter does not wait for the layout.
  - A connected phone that plays another book is dropped after three seconds and the reader looks for
    another phone; with one phone around it returns to it and tries again at most once a minute.
  - The online update is no longer offered in the settings: it pointed at CrossPoint's releases and would
    have replaced InkFollowPoint. Updates come from the SD card.
  - A new host test feeds the time table reader and the message decoder damaged input (every truncation,
    fields out of range, random changes) under the address and undefined-behaviour sanitizers.
  - Time tables above 4 MB are refused. Tables as large as those of books of 50 to 300 hours were built
    with the converter's code and measured: about 16 KB per hour of audio, 0.8 MB for 50 hours and 3.1 MB
    for 200 hours, which the X4 Pro's 8 MB of extra memory holds easily; the table therefore stays in
    memory, and the limit is at some 250 hours. A host test reads and searches a table of that size. The
    measurement file also says how long the reader took to load the table.
  - Figures for sizing are collected in every session and appended to `inkfollowpoint-log.txt` on the SD
    card, if the listener has put a file of that name there (readers with a locked USB port show no log);
    they also go to the serial log: the size of the table, free memory when follow mode
    starts and when Bluetooth is up, the unused part of the Bluetooth task's stack, and the battery level
    at the start and the end of a session.
- Firmware (separate repository): the version the reader shows now names the commit of the fork that was
  built (`2.1.0-rc+ifp-` and seven characters), not the commit of CrossPoint it is based on. Before, every
  build showed the same version.
- Firmware (separate repository): mark styles tested on a device. On the X4 Pro the gray background is now
  the panel's own gray instead of a dot pattern, which showed letters of the previous page in white. First
  device test of the new gray: letters of the previous page show through it too.
- Firmware (separate repository): underlining tested on a device; the mark styles above.
- Firmware (separate repository): first device test of page following passed; the spoken sentence is now
  underlined (not yet tested on a device). No change to the converter, the app or the formats.
- Protocol notes: the reader trusts "playing" only while the 5 second messages keep coming, and estimates the
  place inside the sentence so that pages turn where the voice is.
- `inkfollowpoint-convert` 0.2.0 writes time table format version 2: every sentence also carries its
  visible text offset in the chapter (start and end), counted like CrossPoint's chapter parser. The reader
  finds the page from it, because CrossPoint does not record ids on `span` elements as page anchors. Books
  converted with 0.1.0 must be converted again.
- Title normalisation for `book_id` keeps only letters and decimal digits (Unicode categories L* and Nd), so
  the Android app computes the same id with the standard library. Other digits such as Roman numerals or
  superscripts are dropped.

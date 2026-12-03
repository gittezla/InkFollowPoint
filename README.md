# InkFollowPoint

Listen to an audiobook and read along on an e-ink reader. Your phone plays the audiobook in the
[Storyteller](https://storyteller-platform.gitlab.io/storyteller/) app. The e-reader, running a firmware
based on [CrossPoint](https://github.com/crosspoint-reader/crosspoint-reader), follows the voice: it turns to
the right page by itself and marks the sentence that is being spoken. The reader plays no sound of its own.

> **Media to add [V3], video `docs/media/demo-follow.gif`:** the reader next to the phone, the audiobook
> audible, the mark moving from sentence to sentence and one page turning by itself. 20 to 30 seconds. This is
> the first thing a visitor sees. Details for every picture and video are in
> [docs/media/README.md](docs/media/README.md).

> **Status: early work in progress.** Everything described here has run on one device, an Xteink X4 Pro, and
> has had first successful tests there. There are no releases yet, and nothing is ready for everyday use.
> What exactly has been tested is listed under [State of the project](#state-of-the-project).

## What it does

- **The reader turns the pages.** When the voice reaches the end of a page, the next page appears, also across
  chapters.
- **The spoken text is marked.** You choose how in the app: a line under the text, a frame, a gray
  background, a bar in the margin, or no mark at all. The mark covers the whole sentence or about six words
  around the voice.
- **Jumps are followed.** Skip 15 seconds, pick another chapter, change the speed, pause: the reader goes
  where the audiobook is.
- **Nothing leaves your devices.** The app has no internet permission. Over Bluetooth it sends a number for
  the book and the playback position, never titles or text.
- **Your reader stays your reader.** The firmware adds one menu entry, "Follow Audiobook", and changes nothing
  else. Going back to plain CrossPoint is one firmware update from the SD card.

> **Media to add [P4 to P7], picture `docs/media/mark-styles.jpg`:** the four mark styles side by side (line,
> frame, gray background, bar in the margin), put together from the four close-ups P4 to P7.

## What you need

| | |
| --- | --- |
| An e-reader | Xteink X4 Pro. Other devices that run CrossPoint are not built or tested yet. |
| A phone | Android 12 or newer with Bluetooth LE. There is no app for iOS. |
| The audiobook with its ebook | Aligned by a [Storyteller](https://storyteller-platform.gitlab.io/storyteller/) server, which you run yourself. Storyteller makes a *readaloud* EPUB: text, audio, and the time of every sentence. |
| The Storyteller app | On the phone, to play the book. |
| A computer | Once per book, to run the converter (Python 3.10 or newer, or Docker). |

## How it works

```
Storyteller server ──► readaloud EPUB (text + audio + sentence timing, EPUB 3 Media Overlays)
        │                     │
        │                     └──► Storyteller app on the phone (plays the audiobook)
        ▼                                        │ playback position
inkfollowpoint-convert                           ▼
        │ reader EPUB: text only,    InkFollowPoint companion app ── Bluetooth LE ──┐
        │ sentence ids + time table                                                 ▼
        └────────────────────────────── copy to the SD card ──────────────►  e-reader with the
                                                                              InkFollowPoint firmware
```

1. **Storyteller** aligns an ebook with its audiobook. The result is a readaloud EPUB in which every sentence
   has an id and a start and end time.
2. **`inkfollowpoint-convert`** makes a small edition of that book for the reader: the audio is removed, and
   a compact time table is added. A 2 h 50 min book shrinks from 82 MB to 346 KB.
3. **The companion app** on the phone watches the Storyteller app and sends "this book, this audio file, this
   second, this speed" to the reader over Bluetooth LE, on every change and every five seconds.
4. **The reader** looks the position up in the time table, shows the page that holds the sentence and marks
   it. Between two messages it keeps time with its own clock.

The design in detail, and why it is built this way: [docs/architecture.md](docs/architecture.md).

## Quick start

The full walk-through with every step is [docs/setup.md](docs/setup.md). In short:

1. Install the InkFollowPoint firmware on the reader from the SD card (and keep the plain CrossPoint firmware
   file on the card, as the way back).
2. Convert the book and copy the result to the reader:

   ```sh
   cd convert
   python -m inkfollowpoint_convert "My Book (readaloud).epub"
   # writes "My Book (follow).epub" next to it
   ```

3. Install the companion app on the phone, open it and tap "Start following".
4. Play the audiobook in Storyteller.
5. On the reader, open the converted book and choose "Follow Audiobook" in the reader menu.

> **Media to add [V2], video `docs/media/demo-start.gif`:** steps 3 to 5 in one take, from "Start following"
> in the app to the first marked sentence on the reader. About 40 seconds.

> **Media to add [S4], screenshot `docs/media/app-following.png`:** the app while it follows: status
> "Active", an audiobook playing, "1 reader connected", all three steps ticked.

## State of the project

| Component | Where | Version | State |
| --- | --- | --- | --- |
| Converter `inkfollowpoint-convert` | [convert/](convert/) | 0.2.1 | Works on readaloud EPUBs from Storyteller 2.14. |
| Time table format | [docs/timetable-format.md](docs/timetable-format.md) | 2 | Stable for now; readers refuse other versions. |
| Phone to reader protocol | [docs/protocol.md](docs/protocol.md) | 1 | Stable for now. |
| Companion app for Android | [companion/](companion/) | 0.4.0 | 0.3.1 tested with a reader. The buttons added in 0.4.0 (15 seconds back and forward, Open Storyteller) are built and unit-tested, not yet tried with a reader. |
| Reader firmware (CrossPoint fork) | separate repository | based on CrossPoint 2.1.0-rc | Page following and the mark styles tested on a device (X4 Pro). The gray background as real gray: built, untested. |

Known limits:

- One device model, one tester. Expect rough edges.
- The mark follows sentences. Storyteller's alignment decides how exact that is; where the alignment is off,
  the mark is off.
- Pages with pictures are turned but get no mark.
- Follow mode and CrossPoint's Bluetooth page turner cannot run at the same time.
- No releases yet: the app comes out of CI as a debug build, the firmware as a build of the fork.

## Documentation

For using it:

| Document | What is in it |
| --- | --- |
| [docs/setup.md](docs/setup.md) | From nothing to the first followed page: firmware, converter, app, and the way back to plain CrossPoint. |
| [docs/usage.md](docs/usage.md) | Everyday use: the app screen, the mark styles, pausing, jumping, sleep, what the notes on the reader mean. |
| [docs/troubleshooting.md](docs/troubleshooting.md) | When it does not follow: symptoms, causes, fixes. |

For understanding and changing it:

| Document | What is in it |
| --- | --- |
| [docs/architecture.md](docs/architecture.md) | The parts, the data that flows between them, and the reasons for the design. |
| [docs/converter.md](docs/converter.md) | How the converter reads a readaloud EPUB and builds the reader edition. |
| [docs/timetable-format.md](docs/timetable-format.md) | The binary time table inside the book, byte by byte. |
| [docs/bluetooth.md](docs/bluetooth.md) | How the Bluetooth link works, explained from the ground up: finding each other, connecting, what is sent, what happens when the link breaks. |
| [docs/protocol.md](docs/protocol.md) | The 16 bytes the phone sends, and how the reader uses them. |
| [docs/companion-app.md](docs/companion-app.md) | How the Android app reads Storyteller and talks Bluetooth LE. |
| [docs/firmware.md](docs/firmware.md) | How the fork differs from CrossPoint, file by file, and how follow mode works inside: radio, timing, page finding, drawing the mark. |
| [docs/development.md](docs/development.md) | Building and testing every part, CI, the privacy check. |
| [docs/media/README.md](docs/media/README.md) | The list of pictures and videos this documentation still needs. |
| [CHANGELOG.md](CHANGELOG.md) | What changed. |

## Repository layout

```
convert/      inkfollowpoint-convert: Python package, tests, Dockerfile
companion/    companion app for Android (Kotlin, Gradle)
docs/         documentation, formats, media
examples/     Docker Compose example for the converter
scripts/      privacy check for commits and pushes
.githooks/    git hooks that run the privacy check
```

The firmware is a fork of CrossPoint and lives in its own repository, because it carries CrossPoint's
history and licenses. It changes 20 of CrossPoint's roughly 1,200 files and adds about 1,600 lines;
[docs/firmware.md](docs/firmware.md#how-the-fork-differs-from-crosspoint) lists every one of them.

## Privacy

- The companion app asks for Bluetooth and, optionally, for permission to show its notification. It has no
  internet permission, no analytics, no accounts, and it stores nothing but your choice of mark.
- Over the air go a 32-bit number computed from the book title, a 16-bit number for the audio file, the
  position, the speed and the mark style. Titles and text stay on the devices. The link is not encrypted;
  someone nearby with a Bluetooth scanner could read these numbers while following is on.
- The converter works offline. The Docker examples run it without network access.

## Contributing

The project is young and the interfaces may still move. If you want to try it on another CrossPoint device
or with another player, start with [docs/architecture.md](docs/architecture.md) and
[docs/development.md](docs/development.md). The history of this repository is meant to be public, so a check
refuses commits and pushes that contain private data; how to switch it on is in
[docs/development.md](docs/development.md#privacy-check).

## Credits

- [Storyteller](https://gitlab.com/storyteller-platform/storyteller) by Shane Friedman and contributors (MIT)
  creates the readaloud books and plays them.
- [CrossPoint Reader](https://github.com/crosspoint-reader/crosspoint-reader) by the CrossPoint Reader
  organization (MIT; its firmware builds are GPLv3 as a whole) is the base of the firmware.

InkFollowPoint is not affiliated with either project.

## License

MIT, see [LICENSE](LICENSE). Firmware builds based on CrossPoint carry CrossPoint's licenses.

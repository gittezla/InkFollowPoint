# InkFollowPoint

Read along with an audiobook on an e-ink reader. Your phone plays the audiobook in the
[Storyteller](https://storyteller-platform.gitlab.io/storyteller/) app, and an e-reader running a
[CrossPoint](https://github.com/crosspoint-reader/crosspoint-reader) based firmware follows along: it turns
to the right page and underlines the sentence that is being spoken. The reader has no audio of its own.

> **Status: early work in progress.** The converter, the companion app, page following and underlining the
> spoken sentence have had a first successful test on an Xteink X4 Pro. Nothing here is ready for everyday
> use.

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

1. [Storyteller](https://storyteller-platform.gitlab.io/storyteller/) aligns an ebook with its audiobook and
   produces a *readaloud* EPUB in which every sentence has an id and a start and end time.
2. `inkfollowpoint-convert` strips the audio and writes a compact time table into the book, so the reader can
   look up "which sentence is spoken at minute 12:34 of audio file 3" with very little memory.
3. The companion app reads the playback position of the Storyteller app on Android and sends it
   to the reader over Bluetooth LE ([protocol](docs/protocol.md)).
4. The firmware (a fork of CrossPoint) finds the sentence in the time table, turns to its page and
   underlines the sentence.

## Components

| Component | Folder | State |
| --- | --- | --- |
| `inkfollowpoint-convert` | [convert/](convert/) | 0.2.1, works on Storyteller 2.14 readaloud EPUBs |
| Time table format | [docs/timetable-format.md](docs/timetable-format.md) | version 2 |
| Phone to reader protocol | [docs/protocol.md](docs/protocol.md) | version 1 |
| Companion app for Android | [companion/](companion/) | 0.4.0; 0.3.1 tested with a reader |
| Reader firmware (CrossPoint fork) | separate repository | page following and the mark styles tested on a device (X4 Pro); the gray background as real gray: build, untested |

## inkfollowpoint-convert

Needs Python 3.10 or newer and nothing else, or Docker.

```sh
# one book, result next to it as "<title> (follow).epub"
python -m inkfollowpoint_convert "My Book (readaloud).epub"        # run inside convert/

# every "* (readaloud).epub" below a folder, results into another folder, skip books that are up to date
python -m inkfollowpoint_convert /path/to/library -d /path/to/reader-books --skip-existing

# show the time table, and look up a position the way the reader will
python -m inkfollowpoint_convert info "My Book (follow).epub"
python -m inkfollowpoint_convert lookup "My Book (follow).epub" --track 00003-00001.mp3 --time 754.2
```

With Docker:

```sh
docker build -t inkfollowpoint-convert convert/
docker run --rm --network none --user "$(id -u):$(id -g)" \
  -v /path/to/library:/books:ro -v /path/to/reader-books:/out \
  inkfollowpoint-convert /books -d /out --skip-existing
```

An example Compose service that runs next to a Storyteller installation is in
[examples/docker-compose.convert.yaml](examples/docker-compose.convert.yaml).

What the converter does:

- removes the audio files and SMIL documents and the Media Overlay entries from the package document;
  text, images, styles and the sentence `span` ids stay untouched
- writes `META-INF/inkfollowpoint.ifp` (uncompressed, about 36 bytes per sentence) with the timing and the
  position of every sentence in the visible text of its chapter
- checks that every sentence id exists in the text and that no two audio files collide
- warns about alignment that looks wrong: sentences shorter than 300 ms, sentences at the very start of an
  audio file that otherwise belongs to another chapter (often a narrator's announcement), overlaps

A 2 h 50 min public domain test book (1,241 sentences) shrinks from 82 MB to 346 KB; the time table is 43 KB.

## Companion app (Android)

Android 12 or newer with Bluetooth LE, and the Storyteller app. The app has no internet permission and
collects nothing. It connects to the media session of the Storyteller app, so it needs no notification
access, and it offers one Bluetooth LE service that the reader connects to.

1. Install the APK. Until there are releases, CI builds a debug APK for every push (workflow
   "Companion app", artifact `inkfollowpoint-companion-debug`). Debug builds are signed with a throwaway
   key; to install a later build you may have to uninstall the earlier one first.
2. Open InkFollowPoint, tap "Start following" and allow the Bluetooth (and, if you like, notification)
   permission. A permanent notification shows while it runs.
3. Play the book in Storyteller. The app shows the book, the audio file, the position and speed, whether a
   reader is connected, when the last message went out, and the book id the reader compares with its book.
   It can start and pause the audiobook, jump 15 seconds back or forward, open Storyteller, and it sets how
   the reader marks the spoken text.

Build it yourself with JDK 17 and Gradle 8.11:

```sh
gradle -p companion testDebugUnitTest assembleDebug
# APK: companion/app/build/outputs/apk/debug/app-debug.apk
```

## Reader firmware

The firmware is a fork of CrossPoint and lives in its own repository; it adds a follow mode and changes
nothing else. Follow mode is offered in the reader menu ("Follow Audiobook") only for books made with
`inkfollowpoint-convert`. It is never active after a restart, and it needs the Bluetooth page turner of
CrossPoint to be off, because both would use the same radio.

Installing and going back works like any CrossPoint update from the SD card: copy the firmware file
(`.bin`) to the card and choose it under Settings, General, "SD Card Firmware Update". Keep the official CrossPoint firmware file for your device
on the card as well; installing it the same way brings the reader back to plain CrossPoint. Your books,
settings and reading positions stay where they are.

## Supported devices

Development and testing happen on an Xteink X4 Pro; only that device is built for now. Other devices that
run CrossPoint may follow later but will be untested.

## Privacy check for contributors

The history of this repository is public. A check refuses commits and pushes that contain private IP
addresses, home directories, e-mail addresses, keys or tokens, and optionally a personal list of terms that
you keep outside the repository:

```sh
git config core.hooksPath .githooks
git config inkfollowpoint.privateTermsFile ~/somewhere-private/terms.txt   # one term per line
python scripts/check_private_data.py --self-test
```

CI runs the same check over the whole history.

## Credits

- [Storyteller](https://gitlab.com/storyteller-platform/storyteller) by Shane Friedman and contributors (MIT)
  creates the readaloud books and plays them.
- [CrossPoint Reader](https://github.com/crosspoint-reader/crosspoint-reader) by the CrossPoint Reader
  organization (MIT; its firmware builds are GPLv3 as a whole) is the base of the firmware.

InkFollowPoint is not affiliated with either project.

## License

MIT, see [LICENSE](LICENSE). Firmware builds based on CrossPoint will carry CrossPoint's licenses.

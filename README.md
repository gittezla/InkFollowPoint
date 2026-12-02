# InkFollowPoint

Read along with an audiobook on an e-ink reader. Your phone plays the audiobook in the
[Storyteller](https://storyteller-platform.gitlab.io/storyteller/) app, and an e-reader running a
[CrossPoint](https://github.com/crosspoint-reader/crosspoint-reader) based firmware follows along: it turns
to the right page and underlines the sentence that is being spoken. The reader has no audio of its own.

> **Status: early work in progress.** The converter works. The companion app and the firmware do not exist
> yet. Nothing here is ready for everyday use.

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
3. The companion app (planned) reads the playback position of the Storyteller app on Android and sends it
   to the reader over Bluetooth LE ([protocol draft](docs/protocol.md)).
4. The firmware (planned, a fork of CrossPoint) finds the sentence in the time table, jumps to its page and
   underlines it.

## Components

| Component | Folder | State |
| --- | --- | --- |
| `inkfollowpoint-convert` | [convert/](convert/) | 0.1.0, works on Storyteller 2.14 readaloud EPUBs |
| Time table format | [docs/timetable-format.md](docs/timetable-format.md) | version 1 |
| Phone to reader protocol | [docs/protocol.md](docs/protocol.md) | draft |
| Companion app for Android | – | planned |
| Reader firmware (CrossPoint fork) | separate repository | planned |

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
- writes `META-INF/inkfollowpoint.ifp` (uncompressed, about 28 bytes per sentence)
- checks that every sentence id exists in the text and that no two audio files collide
- warns about alignment that looks wrong: sentences shorter than 300 ms, sentences at the very start of an
  audio file that otherwise belongs to another chapter (often a narrator's announcement), overlaps

A 2 h 50 min public domain test book (1,241 sentences) shrinks from 82 MB to 336 KB; the time table is 34 KB.

## Supported devices

The firmware is not written yet. Development and testing will happen on an Xteink X4 Pro. Other devices that
run CrossPoint may work later but will be untested.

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
  organization (MIT; its firmware builds are GPLv3 as a whole) is the base of the planned firmware.

InkFollowPoint is not affiliated with either project.

## License

MIT, see [LICENSE](LICENSE). Firmware builds based on CrossPoint will carry CrossPoint's licenses.

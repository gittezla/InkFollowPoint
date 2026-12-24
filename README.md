# InkFollowPoint

<img src="docs/media/inkfollowpoint.gif" width="100%" alt="A tour in 29 seconds. The reader follows the audiobook, marks the spoken words, turns the page, and what is sent over Bluetooth">

Listen to an audiobook and read along on an e-ink reader. Your phone plays the audiobook in the
[Storyteller](https://storyteller.sh) app, and the reader follows the voice. It turns to the right page by itself and marks the
sentence that is being spoken.

It consists of a firmware for the reader, a small Android app and a converter for your books. The firmware is
[CrossPoint](https://github.com/crosspoint-reader/crosspoint-reader) with one addition. Here is
[28 seconds of a normal session with sound](docs/media/demo-follow.mp4).

## What it does

- **The reader turns the pages.** When the voice reaches the end of a page, the next one appears, also across chapters.
- **The spoken text is marked.** You choose a line, a frame, a gray background, a bar in the margin or no mark at all. The mark
  covers the whole sentence or about six words around the voice.
- **Jumps are followed.** Skip 15 seconds, pick another chapter, change the speed or pause. The reader goes where the audiobook
  is.
- **Nothing leaves your devices.** The app has no internet permission. Over Bluetooth it sends the position and a number for the
  book, never titles or text.
- **Your reader stays your reader.** The firmware adds one menu entry and leaves out the online update. Going back to plain
  CrossPoint is one firmware update from the SD card.

<img src="docs/media/mark-styles.jpg" alt="The same sentence on the reader in four mark styles, a line under the text, a frame, a gray background and a bar in the margin">

## What you need

| | |
| --- | --- |
| An e-reader | Xteink X4 Pro. Other devices that run CrossPoint are not built or tested yet. |
| A phone | Android 12 or newer with Bluetooth LE. There is no app for iOS. |
| A Storyteller server | You run it yourself. It combines audiobook and e-book into one EPUB with the time of every sentence. |
| The Storyteller app | On the phone, to play the book. |
| A computer | Once per book, to run the converter. It needs Python 3.10 or newer, or Docker. |

## Let an AI agent do it

Open Claude Code, Codex, GitHub Copilot or a similar tool on your computer and paste this.

```
Read https://raw.githubusercontent.com/gittezla/InkFollowPoint/main/docs/setup-with-an-agent.md and set up InkFollowPoint with me.
```

It downloads the files, converts your first book and guides you through the reader and the phone. If you prefer to do it by hand, follow the steps below.

## Step by step

Plan about half an hour for the first book. After that, every new book is one command and one copy. The same steps with more
explanation are in [docs/setup.md](docs/setup.md).

### 1. Download the files

Three of them are on the [releases page](../../releases/latest) of this repository.

| What | File | Goes onto |
| --- | --- | --- |
| The companion app | `inkfollowpoint-companion-<version>.apk` | the phone |
| The InkFollowPoint firmware | `inkfollowpoint-<version>-x4pro.bin` | the SD card of the reader |
| The converter | the folder `convert` in "Source code (zip)" | your computer |

Also download the official CrossPoint firmware for the X4 Pro from the
[CrossPoint releases](https://github.com/crosspoint-reader/crosspoint-reader/releases). It is your way back.

### 2. Put the firmware on the reader

Your books, settings and reading positions stay where they are.

1. Install the official CrossPoint first, if your reader does not run it yet. The
   [CrossPoint project](https://github.com/crosspoint-reader/crosspoint-reader#install-firmware) describes how.
2. Copy both `.bin` files, InkFollowPoint and CrossPoint, to the SD card. On the reader open Settings, General, "SD Card Firmware
   Update", choose the InkFollowPoint file and confirm. The reader checks the file, writes it and restarts.

Leave the CrossPoint file on the card. You go back the same way.

### 3. Convert a book

The EPUB from Storyteller carries the whole audiobook and is far too large for the reader. The converter makes a small one.

1. Find the file whose name ends in `(readaloud).epub`. Storyteller keeps it in its library folder on the server.
2. Unpack the source code from the release and open a terminal in its folder `convert`.
3. Run the converter.

   ```sh
   python -m inkfollowpoint_convert "/path/to/My Book (readaloud).epub"
   ```

4. Copy the new file `My Book (follow).epub` to the SD card of the reader like any other book.

Convert the same file your phone plays, and convert it again when Storyteller has aligned the book again. How to convert a whole
folder and how to use Docker is in [docs/setup.md](docs/setup.md#3-convert-a-book).

### 4. Install the companion app

1. Open the APK on the phone. Android asks once whether your browser or file manager may install apps. A warning about an unknown
   developer is normal for apps from outside the Play Store.
2. Open **InkFollowPoint** and tap **Start following**.
3. Allow **Nearby devices**. That is Android's name for the Bluetooth permission. Notifications are optional.

<p>
  <img src="docs/media/app-off.png" width="32%" alt="The companion app right after the first start, following is still off">
  <img src="docs/media/reader-menu.jpg" width="32%" alt="The menu of the reader with the entry Follow Audiobook set to On">
</p>

### 5. Listen and read

1. Play the book in Storyteller on your phone.
2. On the reader open `My Book (follow)`, open the menu and choose **Follow Audiobook**.

The reader shows "Waiting for the phone" and a few seconds later "Phone connected". It jumps to the page the voice is on and marks
the sentence.

![The first start. Following is on in the app, the book plays in Storyteller, and the reader marks the sentence](docs/media/demo-start.gif)

## Using it

- **Pause.** The mark stays on the sentence where the voice stopped.
- **Turn pages by hand.** You can look ahead or back. The reader leaves you there until the voice reaches the next page.
- **Move the mark.** If it is always a little early or late, use the slider in the app. It moves the mark by up to two seconds.
- **Leave the app closed.** The notification has buttons for 15 seconds back, play and pause, and for the end. There is also a
  tile for the Quick Settings and a sleep timer.
- **Stop.** Choose Follow Audiobook again or just stop listening. After ten minutes without news from the phone the reader
  switches it off by itself. After sleep or a restart it is always off.

Everything about the app, the marks and the messages on the reader is in [docs/usage.md](docs/usage.md).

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

1. **Storyteller** finds out when each sentence is spoken and writes it into an EPUB.
2. **The converter** removes the audio and adds a small time table. A book of 2 h 50 min shrinks from 82 MB to 346 KB.
3. **The companion app** sends the reader which book is playing, at which second and how fast. It does that on every change and
   every five seconds.
4. **The reader** looks up the sentence in the time table, shows its page and marks it. Between two messages it keeps time with
   its own clock.

So the phone never needs the text, the reader never needs the audio, and only 16 bytes at a time go over the air.

These documents go deeper.

| Document | What is in it |
| --- | --- |
| [docs/how-it-works.md](docs/how-it-works.md) | The Bluetooth link, how the reader finds the page, and how the firmware differs from CrossPoint |
| [docs/architecture.md](docs/architecture.md) | The reasons for the design, decision by decision |
| [docs/bluetooth.md](docs/bluetooth.md), [docs/protocol.md](docs/protocol.md) | The Bluetooth link in full and the 16 bytes the phone sends |
| [docs/converter.md](docs/converter.md), [docs/timetable-format.md](docs/timetable-format.md) | The converter with its options and warnings, and the time table inside the book |
| [docs/companion-app.md](docs/companion-app.md) | How the Android app reads Storyteller and talks to the reader |
| [docs/firmware.md](docs/firmware.md) | Every file the firmware changes, and follow mode inside |
| [docs/development.md](docs/development.md) | Building and testing every part, and the check for private data |
| [docs/media/README.md](docs/media/README.md) | The pictures and videos, and the rules for new ones |
| [CHANGELOG.md](CHANGELOG.md) | What changed |

## When it does not work

Start with the app. The card "How it works" ticks three steps, and the first one without a tick is where to look. The full list is
in [docs/troubleshooting.md](docs/troubleshooting.md).

| Symptom | Likely cause and fix |
| --- | --- |
| Nothing happens after "Start following" | The permission "Nearby devices" is missing. Allow it in the phone's settings for the app. |
| "Follow Audiobook" is not in the menu of the reader | The open book has no time table. Open the file ending in `(follow).epub`. Or the reader runs plain CrossPoint. |
| The reader says "Turn off the page turner first" | Switch CrossPoint's Bluetooth page turner off, wait a few seconds and try again. |
| The reader stays on "Waiting for the phone" | The app must say "Waiting for the reader". Bring the devices close together. Stop and start following. |
| The reader says "Phone plays another book" | The titles differ. Convert the file that Storyteller plays and copy it again. |
| Connected, but nothing moves | The book is paused, the voice is in a part without text, or the page has a picture. |

## What it cannot do

- It works with Android and Storyteller only.
- The reader plays no sound of its own.
- The mark is only as exact as the times from Storyteller. The short mark is an estimate inside the sentence.
- Pages with pictures are turned but get no mark.
- Follow mode and CrossPoint's Bluetooth page turner cannot run at the same time.
- There are no automatic updates. You download and install a new version by hand.

## State of the project

This is release 0.1.0 and early work. Everything has run on one Xteink X4 Pro with one tester, so expect rough edges.

| Component | Where | Version | State |
| --- | --- | --- | --- |
| Converter | [convert/](convert/) | 0.2.1 | Works on readaloud EPUBs from Storyteller 2.14. |
| Time table format | [docs/timetable-format.md](docs/timetable-format.md) | 2 | Stable for now. Readers refuse other versions. |
| Phone to reader protocol | [docs/protocol.md](docs/protocol.md) | 1 | Stable for now. |
| Companion app for Android | [companion/](companion/) | 0.5.1 | 0.3.1 tested with a reader. Built and unit-tested, but without a systematic test on a phone, are the 15 second buttons and Open Storyteller from 0.4.0 and everything new in 0.5.0 and 0.5.1. That is the timing slider, the notification buttons, the Quick Settings tile, the sleep timer and the note under the gray background. |
| Reader firmware | [InkFollowPoint-Firmware](../../../InkFollowPoint-Firmware), a separate repository | based on CrossPoint 2.1.0-rc | Following and the mark styles tested on an X4 Pro. In the gray background, letters of the previous page show through. Built, but without a systematic test on a device, are the next chapter laid out ahead, leaving a phone that plays another book, and the settings without the online update. |

If you want to try it on another CrossPoint device or with another player, start with
[docs/architecture.md](docs/architecture.md) and [docs/development.md](docs/development.md). If something does not work, please open
an issue.

## Privacy and security

- The app asks for Bluetooth and, if you like, for notifications. It has no internet permission, no accounts and no tracking.
- Over the air go a number computed from the book title, a number for the audio file, the position, the speed and the mark style.
  Titles and text stay on your devices.
- The link is not encrypted and has no pairing. While following is on, someone within roughly ten metres could read these numbers
  or pretend to be your phone and make the reader turn pages of the open book. From the number they could check whether you listen
  to a book they already suspect.
- Nobody can connect to the reader, and nobody can steer your audiobook over Bluetooth.

Tap "Stop following" when you are done. This is my own review of the code, not an independent audit. The details are in
[docs/security.md](docs/security.md).

## License

[MIT](LICENSE). [Storyteller](https://gitlab.com/storyteller-platform/storyteller) by Shane Friedman and contributors (MIT) makes
and plays the books. [CrossPoint Reader](https://github.com/crosspoint-reader/crosspoint-reader) (MIT) is the base of the firmware,
and firmware builds are GPLv3 as a whole. InkFollowPoint is not affiliated with either project. The pictures show *The Strange Case
of Dr. Jekyll and Mr. Hyde* (Project Gutenberg), read by Kristin Hughes for LibriVox.

# InkFollowPoint

<img src="docs/media/inkfollowpoint.gif" width="100%" alt="A tour in 29 seconds. The reader follows the audiobook, marks the spoken words, turns the page, and what is sent over Bluetooth">

Listen to an audiobook and read along on an e-ink reader. Your phone plays the audiobook in the
[Storyteller](https://storyteller-platform.gitlab.io/storyteller/) app. The e-reader, running a firmware
based on [CrossPoint](https://github.com/crosspoint-reader/crosspoint-reader), follows the voice: it turns to
the right page by itself and marks the sentence that is being spoken. The reader plays no sound of its own.

![The reader next to the phone: a frame on the reader follows the words the audiobook speaks, and the page turns by itself](docs/media/demo-follow.gif)

28 seconds of a normal session, here without sound; [the same clip with sound](docs/media/demo-follow.mp4)
lets you hear the sentence that is marked. On the right the phone plays the audiobook in Storyteller, which
highlights the sentence in yellow. On the left the reader marks the words being spoken with a frame and
turns two pages by itself. The book is *The Strange Case of Dr. Jekyll and Mr. Hyde* (Project Gutenberg),
read by Kristin Hughes for LibriVox.

> **Status: early work in progress.** Everything described here has run on one device, an Xteink X4 Pro, and
> has had first successful tests there. The first release, 0.1.0, is on the [Releases](../../releases) page;
> expect rough edges, it is not polished for everyday use.
> What exactly has been tested is listed under [State of the project](#state-of-the-project).

This page explains the whole project: what it does, how to set it up and use it, and how it works inside.
The documents in [docs/](docs/) go deeper into single parts; you do not need them to understand it.

**Contents**

- [What it does](#what-it-does)
- [What you need](#what-you-need)
- [How it works](#how-it-works)
- [Setting it up](#setting-it-up)
- [Using it](#using-it)
- [How the Bluetooth link works](#how-the-bluetooth-link-works)
- [How the reader finds the sentence and the page](#how-the-reader-finds-the-sentence-and-the-page)
- [How the firmware differs from CrossPoint](#how-the-firmware-differs-from-crosspoint)
- [When it does not work](#when-it-does-not-work)
- [Privacy](#privacy)
- [Security](#security)
- [State of the project](#state-of-the-project)
- [More detail](#more-detail)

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

<img src="docs/media/mark-styles.jpg" alt="The same sentence on the reader in four mark styles: line under the text, frame, gray background, bar in the margin">

The four mark styles on the same sentence: line under the text, frame, gray background, bar in the margin.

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

The idea behind it: there are two kinds of data, and they take two paths.

- **Which sentence is spoken when** never changes while you listen. It is worked out once per book and
  travels with the book on the SD card. This is the large part: about 36 bytes per sentence.
- **Where the audiobook is right now** changes all the time but is tiny: 16 bytes. Only this goes over the
  air.

So the phone never needs the text of the book, the reader never needs the audio, and nothing readable is
sent by radio.

## Setting it up

About half an hour for the first book; after that, every new book is one command and one copy. The same
steps with more explanation are in [docs/setup.md](docs/setup.md).

### What you download

| What | File | Goes onto | Where from |
| --- | --- | --- | --- |
| The companion app | `inkfollowpoint-companion-<version>.apk` | the phone | the [Releases](../../releases) page of this repository |
| The InkFollowPoint firmware | `inkfollowpoint-<version>-x4pro.bin` | the reader's SD card | the same release |
| The converter | the folder `convert` in "Source code (zip)" | your computer | the same release |
| Your way back | the official CrossPoint firmware for the X4 Pro | the reader's SD card | CrossPoint's [releases](https://github.com/crosspoint-reader/crosspoint-reader/releases) |

Building the app and the firmware yourself instead is described in
[docs/development.md](docs/development.md#companion-app) and [docs/firmware.md](docs/firmware.md#building).

### 1. Put the firmware on the reader

The InkFollowPoint firmware is CrossPoint with one addition. The safe way, and the one that has been tested,
has two steps; books, settings and reading positions stay where they are.

1. **The official CrossPoint first**, for example version 2.0.0. If your reader does not run it yet, install
   it as the [CrossPoint project](https://github.com/crosspoint-reader/crosspoint-reader#install-firmware)
   describes: with its web installer over USB, or with its "Xteink Unlocker" on a reader that is locked
   against USB.
2. **Then InkFollowPoint, once, from the SD card.** Copy both `.bin` files, InkFollowPoint and CrossPoint, to
   the card. On the reader open Settings, General, "SD Card Firmware Update", choose the InkFollowPoint file
   and confirm. The reader checks the file, writes it and restarts.

Leave the CrossPoint file on the card: it is your way back, installed the same way. Step by step:
[docs/setup.md](docs/setup.md#2-put-the-firmware-on-the-reader).

### 2. Convert a book

The reader cannot use the book Storyteller makes: that file carries the whole audiobook and is far too large.
The converter makes a small edition of it for the reader. It runs on your computer and needs
[Python](https://www.python.org/downloads/) 3.10 or newer (on Windows, tick "Add python.exe to PATH" when
installing it), or Docker.

1. Find the book Storyteller made: the file whose name ends in `(readaloud).epub`, for example
   `My Book (readaloud).epub`. Storyteller keeps it in its library folder on the server.
2. Unpack "Source code (zip)" from the release and open a terminal in its folder `convert`.
3. Run the converter on the book:

   ```sh
   python -m inkfollowpoint_convert "/path/to/My Book (readaloud).epub"
   ```

   The result lies next to the book: `My Book (follow).epub`. A whole folder of books works too:
   `python -m inkfollowpoint_convert /path/to/library -d /path/to/reader-books --skip-existing`.
4. Copy `My Book (follow).epub` to the reader's SD card like any other book.

Two rules: convert the same file your phone plays, and convert again whenever Storyteller has aligned the
book again, because the times change. Running the converter with Docker instead of Python is described in
[docs/setup.md](docs/setup.md#3-convert-a-book).

### 3. Install the companion app

1. Open the APK on the phone. Android asks once whether your browser or file manager may install apps;
   allow it. A warning that the app comes from an unknown developer is normal for apps from outside the Play
   Store.
2. Open **InkFollowPoint** and tap **Start following**.
3. Allow **Nearby devices**. That is Android's name for the Bluetooth permission; the app needs it to be
   found by the reader. Notifications are optional.

<img src="docs/media/app-off.png" width="300" alt="The companion app right after the first start: following is off, the reader is not searched for, the mark style is Frame">

The app right after the first start, before **Start following**.

### 4. Follow for the first time

1. **Phone:** following is on in InkFollowPoint (the chip at the top says "Active").
2. **Phone:** play the book in Storyteller.
3. **Reader:** open `My Book (follow)`, open the reader menu and choose **Follow Audiobook**.

The reader shows "Waiting for the phone" and, a few seconds later, "Phone connected". It jumps to the page
the voice is on and marks the sentence.

![The first start: following on in the app, the book playing in Storyteller, "Follow Audiobook" on the reader, and the reader marks the sentence](docs/media/demo-start.gif)

These steps in one take: following on in the app, the book playing in Storyteller, "Follow Audiobook" on the
reader, and the reader marks the sentence that Storyteller highlights. Two short pieces where the phone
switches apps are cut out.

<img src="docs/media/reader-menu.jpg" width="300" alt="The reader menu of a book with the entry Follow Audiobook set to On">

The reader menu with **Follow Audiobook** switched on.

## Using it

More about everyday use is in [docs/usage.md](docs/usage.md).

### The app

The app has one screen: the main switch, a card for the audiobook, a card for the reader, the choice of
mark, and the three steps of a session, ticked as they are fulfilled.

- **Audiobook** shows what Storyteller is doing: book, audio file, position, speed. The buttons **−15 s**,
  **Play / Pause** and **+15 s** steer Storyteller's player, like the buttons of a headset. **Open
  Storyteller** brings the Storyteller app to the front.
- **Sleep timer** pauses the audiobook in 15, 30, 45 or 60 minutes, or at the end of the audio file that is
  playing, which in most books is the end of the chapter. Following stays on.
- **Reader** shows whether a reader is connected, when the last message went out, and the book id the reader
  compares with its own book.
- The colored dots follow one rule: green is good, amber is waiting, gray is off.

**Without opening the app.** While following is on, the app's notification has three buttons: **−15 s**,
**Play / Pause** and **Stop following**. A tile for the Quick Settings, "Follow audiobook", switches
following on and off; add it once through the pencil in the Quick Settings.

### The mark

| Style | What the reader draws |
| --- | --- |
| Line under the text | A line under every line of the spoken text. The calmest style, and the default. |
| Frame | A frame around the spoken text, one per text line. |
| Gray background | The spoken text on gray, like a text marker. Letters of the previous page can show through the gray; the app says so when you choose it. |
| Bar in the margin | A bar in the left margin next to the lines that hold the spoken text. |
| None, only turn pages | No mark. The reader only turns the pages. |

The length is either the **whole sentence** or **about six words** around the voice. The short mark is an
estimate: the book has times for sentences, not for words, so the reader assumes a sentence is spoken
evenly. Inside a long sentence it can be a few words early or late.

A change in the app shows on the reader at once. The mark moves at most once a second. Pages with a picture
are turned but get no mark, because repainting them takes too long.

**Timing.** If the mark lags behind the voice or runs ahead of it, the slider under the styles moves it up
to two seconds earlier or later, in steps of a tenth of a second. Page turns move with it.

![Tapping through the mark styles in the app while the reader changes the mark each time](docs/media/demo-mark-styles.gif)

### While you listen

- **Pause:** the mark stays on the sentence where the voice stopped.
- **Jump, another chapter, another speed:** the reader goes there. A chapter it has not shown before takes
  a moment longer, because CrossPoint lays it out first.
- **The next chapter:** while you listen, the reader lays out the first pages of the chapter that comes
  next, so the change of chapter does not make you wait.
- **Two phones in the room:** a phone that plays another book is dropped after three seconds, and the reader
  looks for one that plays the open book.
- **Turning pages by hand:** you can look ahead or back. The reader leaves you there until the voice reaches
  the next page, then returns to the voice.
- **Sleep:** while the book plays, the reader does not fall asleep by itself. When it does sleep, follow mode
  ends; after waking up, choose "Follow Audiobook" again. Follow mode is never on after a restart.
- **Ending:** choose "Follow Audiobook" again, or just stop listening. After ten minutes without news from
  the phone the reader switches follow mode off.

![A jump: "+15 s" tapped in the app, and the reader turns to the new page and marks the sentence](docs/media/demo-jump.gif)

### Notes on the reader

| Note | Meaning |
| --- | --- |
| Waiting for the phone | Follow mode is on and looks for a phone with the companion app. |
| Phone connected | Found one. From now on the reader follows. |
| Phone plays another book | The phone plays a book other than the one open here. The reader lets go of it and looks for another phone. |
| Turn off the page turner first | CrossPoint's Bluetooth page turner is on. Both use the same radio, so only one can run. |
| Following not possible | Bluetooth could not be started, or the book's time table could not be read. |
| Follow audiobook off | Follow mode has ended, by your choice or after ten minutes of silence. |

## How the Bluetooth link works

For everyone who wants to know what happens between the two devices. The same explanation with more detail
is in [docs/bluetooth.md](docs/bluetooth.md), the exact bytes in [docs/protocol.md](docs/protocol.md).

**The kind of Bluetooth.** It is Bluetooth Low Energy (BLE), the energy-saving kind that fitness bands and
sensors use, not the classic Bluetooth of headphones.

**Who does what.** In BLE, a device that wants to be found sends short radio packets a few times a second
(it *advertises*); a device that looks for it listens (it *scans*). After connecting, one side holds data
and the other reads it.

| | Phone (companion app) | Reader (follow mode) |
| --- | --- | --- |
| Finding | advertises | scans |
| Connection | accepts it | opens it |
| Data | holds it | reads it, and asks to be told about changes |

That is the other way round than usual, where the small device advertises and the phone connects. It is
done this way so that the reader decides by itself when its radio is on: outside follow mode its Bluetooth
is not even started, which saves battery and memory.

**What the phone offers.** One *service* (a named group of data) with one *characteristic* (a single value
in it): the playback state, 16 bytes.

| | UUID |
| --- | --- |
| Service | `6e770001-b24d-478c-b179-a619d9e01d94` |
| State characteristic (read, notify) | `6e770002-b24d-478c-b179-a619d9e01d94` |

A complete message, taken from the tests:

```
01 01 f3 c9 09 52 b1 29 40 e2 01 00 e2 04 07 00
│  │  └────┬────┘ └─┬─┘ └────┬────┘ └─┬─┘ └─┬─┘
│  │   book id    audio   position   speed  counter
│  │  0x5209C9F3  file    123456 ms  1.25×    7
│  │              0x29B1
│  └ flags: playing (also: a seek happened, the mark style, short mark)
└ protocol version 1
```

The book id is a checksum of the book title, the audio file number a checksum of the file name. The reader
has both numbers in the book's time table and compares.

**A session.**

```mermaid
sequenceDiagram
    participant S as Storyteller app
    participant C as Companion app
    participant R as Reader
    Note over C: Start following. The phone advertises<br/>the InkFollowPoint service
    Note over R: Follow Audiobook. Load the time table,<br/>start Bluetooth, scan for the service
    R->>C: connect, subscribe to the state
    C->>R: state (read once, so the reader knows at once)
    S->>C: playback starts
    C->>R: state (playing, book, audio file, position, speed)
    Note over R: look up the sentence, show its page, mark it
    loop every 5 s while playing
        C->>R: state (heartbeat)
        Note over R: between messages, own clock times speed
    end
    S->>C: user jumps
    C->>R: state with the seek flag
    Note over R: go to the new place
    S->>C: pause
    C->>R: state (paused)
    Note over R: the mark stays where the voice stopped
```

**Finding each other.** The phone sends about four advertisements a second, each with the service UUID and
without the name of the phone. The reader listens in rounds: one second of scanning, then two seconds of
rest if nothing was found. It usually hears the phone within a few seconds. The reader stores no address;
every time it needs a phone, it looks for the service again. It takes the first phone it finds.

**No pairing.** There is no PIN and no list of devices. Pairing would be needed to encrypt the link or to
recognise a device later; InkFollowPoint needs neither, and what it sends is not readable text.

**The connection.** A BLE connection is not a permanent stream. The two devices agree on a rhythm and meet
on the radio once per interval; in between both radios sleep. The reader asks for a slow rhythm (every 100
to 200 ms), because only about twelve short messages a minute travel on this link. A message therefore
arrives within about a fifth of a second.

**What is sent when.** The phone sends a new state when something changes (play, pause, a jump, the next
audio file, the speed, the mark style) and every five seconds while the book plays. The reader does not need
a message per sentence: it knows the times of all sentences and counts forward with its own clock,
multiplied by the playback speed. The five-second heartbeat corrects the drift between the two clocks and
proves that the phone is still there.

**When the link breaks.**

| What happens | What the reader does |
| --- | --- |
| A message is lost | The next heartbeat corrects it within five seconds. |
| No message for 20 seconds | Treats playback as paused: the page stands, no turning by its own clock. |
| The phone goes out of range | Notices after 6 seconds, scans again, follows again when the phone is back. |
| No message about the open book for 10 minutes | Switches follow mode off, and its Bluetooth with it. |
| The audiobook player is closed while playing | The app sends the last state once more as "paused"; the reader stays on the sentence. |

**Sharing the radio.** The reader's chip has one radio for Wi-Fi, CrossPoint's Bluetooth page turner and
follow mode, and the Bluetooth software needs about 50 KB of the reader's scarce memory while it runs. So
follow mode starts Bluetooth when it is switched on and shuts it down completely when it ends, refuses to
start while the page turner is on, and ends before the reader sleeps or uses Wi-Fi.

**Watching it yourself.** A BLE scanner app on a second phone shows all of this: a device without a name
that advertises the service above, one characteristic, 16 bytes that change every five seconds while the
book plays. [docs/bluetooth.md](docs/bluetooth.md#watching-it-yourself) says how.

## How the reader finds the sentence and the page

**The time table.** The converter writes a small binary file into the book, `META-INF/inkfollowpoint.ifp`.
For every sentence it holds the start and end time in its audio file, and where the sentence is in the text
of its chapter. The records have a fixed size and are sorted by audio file and start time, so the reader
finds "the sentence spoken at minute 12:34 of audio file 3" with a binary search. The firmware loads the
table into memory when follow mode starts: 43 KB for a three-hour book, about 16 KB per hour of audio,
which makes 0.8 MB for a book of 50 hours. The X4 Pro has 8 MB of extra memory for such things, so the
length of a book is not a limit in practice; a table above 4 MB (some 250 hours) is refused. Format:
[docs/timetable-format.md](docs/timetable-format.md).

**Text offsets instead of pages.** An EPUB has no pages; they depend on the font and size you chose. So the
time table does not say "page 12" but "this sentence starts at character 5,310 of the visible text of
chapter 3". CrossPoint already keeps this number for every page it lays out, for its own reading position.
The reader asks its layout which page holds that character, and gets the right answer for your font. For
this to work the converter counts characters exactly as CrossPoint does; both sides are tested against the
same chapter.

**From a message to a page.** Several times a second, follow mode does this:

1. Take the last reported position. If the book plays, add the time since the message arrived, multiplied
   by the speed, and half a second of lead for the way of the message and the slow screen.
2. Look up the sentence for that position in the time table.
3. Estimate the place inside the sentence: a third into its time is a third into its characters. That is
   why a sentence that runs over a page break turns the page when the voice gets there, not at its start.
4. If that place is on another page, show that page. If only the sentence changed, draw the same page again
   with the mark at the new place.

**The next chapter, ahead of time.** A chapter has to be unpacked and laid out before its first page can be
shown, and that takes a moment. The time table says which chapter the voice reaches next, so the reader
lays out its first pages in a quiet moment while the current chapter is being read, and keeps them on the
card. When the voice gets there, the page is ready.

**Drawing the mark.** Moving the mark is an ordinary render of the same page with CrossPoint's fast refresh,
at most once a second, without the black flash of a full refresh. The line, the frame and the bar are drawn
over the text. The gray background is a fine pattern of black dots under the text; on the X4 Pro with text
anti-aliasing on, it is instead the screen's own gray, which the panel can show in the same pass as the
smoothed edges of letters (in a first test on a device, letters of the previous page showed through this gray too; the gray
background is the weakest style for now).

More about each step: [docs/architecture.md](docs/architecture.md) for the reasons behind the design,
[docs/firmware.md](docs/firmware.md) for follow mode, [docs/converter.md](docs/converter.md) and
[docs/companion-app.md](docs/companion-app.md) for the other two parts.

## How the firmware differs from CrossPoint

In one sentence: the fork is CrossPoint 2.1.0-rc plus follow mode, without the menu entry for the online
update, and nothing else. It lives in its own repository, [InkFollowPoint-Firmware](../../../InkFollowPoint-Firmware),
because it carries CrossPoint's history and licenses.

Compared with the CrossPoint commit it is based on, the fork

- touches **26 of about 1,200 files**
- adds **2,612 lines** and removes 25
- of these, 1,983 lines are in 14 new files and 629 lines are additions to 12 existing files
- about a third of the added lines, 904, are tests that run on a computer and never reach the reader
- CrossPoint's own code is about 247,000 lines of C and C++, so what the fork adds to the firmware itself
  is well under one percent of it

| Part | Files | Lines added / removed | What |
| --- | --- | --- | --- |
| New library `lib/FollowAlong` | 7 new | 689 / 0 | The Bluetooth link to the phone; decoding its message; reading and searching the time table |
| New `FollowMode` | 2 new | 392 / 0 | Follow mode for one open book: answers "where is the voice now" |
| New host tests | 5 new | 902 / 0 | CrossPoint counts text exactly like the converter; time table and message are read correctly and broken ones are refused |
| Reader screen and its menu | 4 changed | 529 / 23 | Asking follow mode, turning to the page, drawing the mark, laying out the next chapter ahead, the menu entry |
| Settings screen | 1 changed | 4 / 0 | Leaves out "Check for Updates" |
| Drawing (`GfxRenderer`) | 2 changed | 44 / 0 | One new function for the gray mark |
| `main.cpp` | 1 changed | 31 / 2 | Keeps page turner, Wi-Fi, sleep and CPU scaling off the radio while follow mode has it |
| Texts (English, German) | 2 changed | 16 / 0 | The menu entry and six notes |
| Build files | 2 changed | 5 / 0 | The build flag, registering the tests |

Everything the fork adds is inside `#if INKFOLLOWPOINT`. Only the X4 Pro builds set that flag; without it
the source builds plain CrossPoint.

**The one thing it takes away:** CrossPoint's "Check for Updates" in the settings. It installs CrossPoint's
newest release, which would replace InkFollowPoint with plain CrossPoint without saying so. Updates, and
the way back to CrossPoint, go through the SD card.

**What it does not touch:** the start of the firmware, the partition layout, the update from the SD card,
the settings file, the book cache, reading positions, every file format on the SD card, the display driver,
fonts and page layout, CrossPoint's own Bluetooth page turner, Wi-Fi, sync and all other screens. Follow
mode keeps no setting and writes no file of its own, unless you ask it for
[measurements](docs/firmware.md#measuring-on-the-device); the pages it lays out ahead are CrossPoint's ordinary
cache files.

**What you notice:** with a book that has a time table, the reader menu has one more entry. The settings
have no "Check for Updates". While follow mode is off, the reader behaves like CrossPoint. The firmware
version carries `ifp`.

The table with every single file is in
[docs/firmware.md](docs/firmware.md#how-the-fork-differs-from-crosspoint).

## When it does not work

Start with the app: the card "How it works" ticks three steps, and the first one without a tick is where to
look. The full list is in [docs/troubleshooting.md](docs/troubleshooting.md).

| Symptom | Likely cause and fix |
| --- | --- |
| Nothing happens after "Start following" | The permission "Nearby devices" is missing. Allow it in the phone's settings for the app. |
| App: "Storyteller is not running" | Open Storyteller. The app looks for it every ten seconds. |
| Reader: "Follow Audiobook" is not in the menu | The open book has no time table. Open the file ending in `(follow).epub`. Or the reader runs plain CrossPoint. |
| Reader: "Turn off the page turner first" | Switch CrossPoint's Bluetooth page turner off, wait a few seconds, try again. |
| Reader: "Following not possible" | Right after switching off and on: wait ten seconds. With one book only: convert it again. Always: restart the reader. |
| Reader stays on "Waiting for the phone" | The app must say "Waiting for the reader". Bring the devices close together. Stop and start following. |
| Reader: "Phone plays another book" | The titles differ. Convert the file that Storyteller plays and copy it again. With a second phone nearby that plays the right book, the reader finds it by itself within about ten seconds. |
| The mark is always a little late or early | Move the timing slider in the app, under "Mark on the reader". |
| Connected, but nothing moves | The book is paused, the voice is in a part without text (music, introduction), or the page has a picture. |
| The mark is a sentence off in places | That is Storyteller's alignment. The converter warns about doubtful places. |
| White letter shapes in the gray background | Letters of the previous page show through the dot pattern. Set "Refresh Frequency" on the reader to 1 page, or choose another style. |

## Privacy

- The companion app asks for Bluetooth and, optionally, for permission to show its notification. It has no
  internet permission, no analytics, no accounts, and it stores nothing but your choice of mark.
- Over the air go a 32-bit number computed from the book title, a 16-bit number for the audio file, the
  position, the speed and the mark style. Titles and text stay on the devices.
- The link is not encrypted. Someone nearby with a Bluetooth tool could read these numbers while following
  is on. A title cannot be read off the book number, but someone who suspects a certain title can compute
  its number and compare.
- The converter works offline. The Docker examples run it without network access.

## Security

Nothing in this project reaches your files, your accounts or the internet, and in its own code no way was
found to read data from the phone or the reader over Bluetooth or to run code on them. The Bluetooth link
itself is open on purpose, without pairing and without encryption. That has a price, and it needs someone
within radio range (roughly ten metres) while following is on:

| Weakness | What someone nearby can do |
| --- | --- |
| No encryption, no pairing | Read the book number, the position, the speed and the mark style. |
| The book number is a checksum of the title | Guess the book by computing the number for a list of titles. |
| A fixed service UUID | See that the phone runs InkFollowPoint and recognise it again by book and position. |
| The reader takes the first phone it finds that plays its book | Pretend to be the phone while the reader is searching: make it turn to other pages of the open book, change the mark, keep it awake. |
| The phone advertises until you stop it | Find a phone on which "Stop following" was forgotten. |

What keeps it small: nobody can connect to the reader, because it never advertises and its Bluetooth is off
outside follow mode. The phone offers one value that can only be read, so a stranger cannot steer the
audiobook. The reader takes nothing but 16 bytes of numbers, and wrong numbers find no sentence. The time
table in a book is checked completely before it is used. Both readers of foreign bytes, the one for the
time table and the one for the 16 bytes, are tested with damaged input: every truncation, fields out of
range and many thousand random changes, with tools that catch any read outside the data.

What you can do: tap "Stop following" when you are done, and do not follow where it matters what
strangers a few metres away learn. This is a review of the code by reading it, not an independent audit;
the details, the limits of a fake phone and what could be added (a shared key, pairing) are in
[docs/security.md](docs/security.md).

## State of the project

| Component | Where | Version | State |
| --- | --- | --- | --- |
| Converter `inkfollowpoint-convert` | [convert/](convert/) | 0.2.1 | Works on readaloud EPUBs from Storyteller 2.14. |
| Time table format | [docs/timetable-format.md](docs/timetable-format.md) | 2 | Stable for now; readers refuse other versions. |
| Phone to reader protocol | [docs/protocol.md](docs/protocol.md) | 1 | Stable for now. |
| Companion app for Android | [companion/](companion/) | 0.5.1 | 0.3.1 tested with a reader. Built and unit-tested, without a systematic test on a phone: the buttons of 0.4.0 (15 seconds back and forward, Open Storyteller) and everything new in 0.5.0 and 0.5.1 (timing slider, notification buttons, Quick Settings tile, sleep timer, the note under the gray background). |
| Reader firmware (CrossPoint fork) | [InkFollowPoint-Firmware](../../../InkFollowPoint-Firmware), a separate repository | based on CrossPoint 2.1.0-rc | Page following and the mark styles tested on a device (X4 Pro). In the gray background, letters of the previous page show through, as a dot pattern and, in a first test, as the panel's own gray too. Built, with host tests where they apply, and without a systematic test on a device: the next chapter laid out ahead, leaving a phone that plays another book, the settings without the online update. |

Known limits:

- One device model, one tester. Expect rough edges.
- The mark follows sentences. Storyteller's alignment decides how exact that is; where the alignment is off,
  the mark is off.
- Pages with pictures are turned but get no mark.
- Follow mode and CrossPoint's Bluetooth page turner cannot run at the same time.
- Android only, Storyteller only.
- No update channel: a new version of the app or the firmware is downloaded and installed by hand.

## More detail

Everything above is complete in itself. These documents go deeper:

| Document | What is in it |
| --- | --- |
| [docs/setup.md](docs/setup.md) | Setting up with every step explained, and the way back to plain CrossPoint. |
| [docs/usage.md](docs/usage.md) | The app screen line by line, the mark styles, pausing, jumping, sleep. |
| [docs/troubleshooting.md](docs/troubleshooting.md) | Every symptom with causes and fixes, and what to put into a report. |
| [docs/architecture.md](docs/architecture.md) | The reasons for the design, decision by decision. |
| [docs/bluetooth.md](docs/bluetooth.md) | The Bluetooth link in full: every step, every number, how to watch it. |
| [docs/security.md](docs/security.md) | Who can listen, who can interfere, what a bad file can do, and what is left open. |
| [docs/protocol.md](docs/protocol.md) | The 16 bytes the phone sends, and how the reader uses them. |
| [docs/timetable-format.md](docs/timetable-format.md) | The binary time table inside the book, byte by byte. |
| [docs/converter.md](docs/converter.md) | How the converter reads a readaloud EPUB; its options, warnings and errors. |
| [docs/companion-app.md](docs/companion-app.md) | How the Android app reads Storyteller and talks Bluetooth LE. |
| [docs/firmware.md](docs/firmware.md) | Every file the fork touches, and follow mode inside: radio, timing, page finding, drawing the mark. |
| [docs/development.md](docs/development.md) | Building and testing every part, CI, the privacy check. |
| [docs/media/README.md](docs/media/README.md) | The pictures and videos, and the rules for new ones. |
| [CHANGELOG.md](CHANGELOG.md) | What changed. |

Repository layout:

```
convert/      inkfollowpoint-convert: Python package, tests, Dockerfile
companion/    companion app for Android (Kotlin, Gradle)
docs/         documentation, formats, media
examples/     Docker Compose example for the converter
scripts/      privacy check for commits and pushes
.githooks/    git hooks that run the privacy check
```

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

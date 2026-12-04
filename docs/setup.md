# Setting up

From nothing to the first page that turns by itself. Plan about half an hour for the first book; every
further book is one command and one copy.

The steps:

1. [Check what you have](#1-check-what-you-have)
2. [Put the firmware on the reader](#2-put-the-firmware-on-the-reader)
3. [Convert a book](#3-convert-a-book)
4. [Copy the book to the reader](#4-copy-the-book-to-the-reader)
5. [Install the companion app](#5-install-the-companion-app)
6. [Follow for the first time](#6-follow-for-the-first-time)

and, whenever you want, [the way back to plain CrossPoint](#going-back-to-plain-crosspoint).

![The first start in one take: following on in the app, the book playing in Storyteller, "Follow Audiobook" on the reader, and the reader marks the sentence](media/demo-start.gif)

The whole first start in one take, as described in step 6. The book is *The Strange Case of Dr. Jekyll and Mr. Hyde* (Project Gutenberg), read by Kristin Hughes for LibriVox.

## 1. Check what you have

- An **Xteink X4 Pro** that runs CrossPoint. If yours still runs the firmware it came with, read
  [Coming from the original firmware](#coming-from-the-original-firmware) first. A card reader for the
  computer helps.
- A phone with **Android 12 or newer**.
- A running **Storyteller server** and the **Storyteller app** on the phone, with at least one book that
  Storyteller has aligned ("synced"). How to set Storyteller up is in the
  [Storyteller documentation](https://storyteller-platform.gitlab.io/storyteller/).
- A computer with **Python 3.10 or newer**, or with **Docker**. The converter needs nothing else.

A good first book is one in the public domain, for example a LibriVox recording with its Project Gutenberg
text: you can share pictures and videos of it without thinking about rights.

The files you need come from the Releases page of this repository on GitHub (the link "Releases" on the right
of the main page). Each release has three things:

| File | What it is | Goes onto |
| --- | --- | --- |
| `inkfollowpoint-companion-<version>.apk` | the companion app | the phone |
| `inkfollowpoint-<version>-x4pro.bin` | the InkFollowPoint firmware | the reader's SD card |
| Source code (zip) | this repository; you need its folder `convert` | your computer |

There is no release yet. Until the first one, build the app as in
[development.md](development.md#companion-app) and the firmware as in [firmware.md](firmware.md#building).

## 2. Put the firmware on the reader

The InkFollowPoint firmware is CrossPoint with one addition, follow mode. Installing it is an ordinary
CrossPoint update from the SD card. Your books, settings and reading positions stay where they are.

You need two files:

- the **InkFollowPoint firmware** for the X4 Pro, `inkfollowpoint-<version>-x4pro.bin`, from the release.
- the **official CrossPoint firmware** for the X4 Pro, from CrossPoint's
  [releases](https://github.com/crosspoint-reader/crosspoint-reader/releases). This is your way back. The
  version you ran until now is a good choice.

Then:

1. Copy both files to the SD card, anywhere you will find them again.
2. Put the card into the reader and open Settings, General, "SD Card Firmware Update".
3. Choose the InkFollowPoint file and confirm. The reader checks the file, writes it and restarts. Do not
   switch it off while it writes.
4. Leave the CrossPoint file on the card.

A newer InkFollowPoint build is installed the same way. The settings of InkFollowPoint have no "Check for
Updates": CrossPoint's online update would fetch CrossPoint's own release and replace InkFollowPoint with
it, so the fork leaves that entry out.

### Coming from the original firmware

InkFollowPoint is a CrossPoint build: the same kind of file, installed the same way. In principle, every way
that brings CrossPoint onto a reader works for it too. The recommended way is still two steps:

1. Install the official CrossPoint, the way the
   [CrossPoint project](https://github.com/crosspoint-reader/crosspoint-reader) describes for your device.
   Readers from third-party shops can be locked against flashing over USB; for those the CrossPoint project
   offers its own ways, among them a tool that serves its official builds through the reader's update
   channel.
2. From the running CrossPoint, install InkFollowPoint from the SD card as described above.

The reasons:

- It is the only way that has been tested. Installing InkFollowPoint straight from the original firmware has
  not been tried.
- On a locked reader, the step away from the original firmware is the one with the least room for mistakes.
  The CrossPoint project warns that other firmware on such a device can leave it without a way back. Take
  that step with the official build.
- Afterwards you know that CrossPoint runs on your reader, and you have its file on the card as the way
  back.

### Good to know before you start


- The firmware is built for the X4 Pro only. The reader refuses a file for another device ("Firmware is for
  a different device").
- There is no automatic way back. If the new firmware does not suit you, you install the CrossPoint file the
  same way. That is why it stays on the card.
- If the reader does not start at all after an update, CrossPoint has a recovery mode that installs a file
  named `firmware.bin` from the top folder of the SD card; see the CrossPoint documentation for your device.

## 3. Convert a book

Storyteller keeps each aligned book as one file whose name ends in `(readaloud).epub`. It holds the text,
the audio and the timing, and is far too large for the reader. The converter makes a small edition for the
reader from it: without audio, with a time table.

The converter runs on your computer and needs [Python](https://www.python.org/downloads/) 3.10 or newer (on
Windows, tick "Add python.exe to PATH" when installing it), or Docker. Storyteller keeps the
`(readaloud).epub` files in its library folder on the server.

Unpack "Source code (zip)" from the release, open a terminal in its folder `convert`, then:

```sh

# one book; the result is written next to it as "<name> (follow).epub"
python -m inkfollowpoint_convert "/path/to/My Book (readaloud).epub"

# or a whole library: every "* (readaloud).epub" below a folder, results into another folder,
# books that are already up to date are skipped
python -m inkfollowpoint_convert /path/to/library -d /path/to/reader-books --skip-existing
```

The converter reports what it did. This is its output for the tiny book of the test suite:

```
ok     Sample Book (readaloud).epub -> Sample Book (follow).epub
       8 sentences, 2 chapters, 2 audio files, book id b4fbd6c7, removed 4 files (0.0 MB), 2 KB written
       warning: 1 sentence(s) shorter than 300 ms, the alignment probably merged them with a neighbour (first: c1-s3)
       warning: c2-s2 sits at 0.0 s of 00002-00001.mp3 although its chapter is in 00001-00001.mp3; check the alignment there
```

A real book looks the same with larger numbers: a 2 h 50 min test book has 1,241 sentences in 10 chapters
and 10 audio files, and shrinks from 82 MB to 346 KB.

Lines that start with `warning:` point at places where the alignment looks wrong. The book still works; at
those places the mark may jump or lag. What each warning means is in [converter.md](converter.md#warnings).

With Docker instead of Python:

```sh
docker build -t inkfollowpoint-convert convert/
docker run --rm --network none --user "$(id -u):$(id -g)" \
  -v /path/to/library:/books:ro -v /path/to/reader-books:/out \
  inkfollowpoint-convert /books -d /out --skip-existing
```

If Storyteller runs with Docker Compose, the converter can sit next to it as a service that only runs when
you call it: [examples/docker-compose.convert.yaml](../examples/docker-compose.convert.yaml).

Two rules:

- **Convert the file your phone plays.** The reader recognises the book by its title and the audio files by
  their names. Both come from the readaloud EPUB.
- **Convert again after Storyteller aligned the book again.** The times change with every alignment, and so
  must the time table.

## 4. Copy the book to the reader

Copy `My Book (follow).epub` to the SD card of the reader, into the folder where your books are, like any
other EPUB. It is an ordinary EPUB: it also opens on a reader without InkFollowPoint, which simply ignores the
time table.

## 5. Install the companion app

The companion app is the small app that tells the reader where the audiobook is.

1. Download `inkfollowpoint-companion-<version>.apk` from the release on the phone, or copy it there.
2. Open the APK on the phone and allow the installation. Android asks once whether your browser or file
   manager may install apps. A warning that the app comes from an unknown developer is normal for apps from
   outside the Play Store. A newer version installs over the old one; your settings stay.
3. Open **InkFollowPoint** and tap **Start following**.
4. Allow **Nearby devices** (this is Android's name for the Bluetooth permission; the app needs it to be
   found by the reader). Allow notifications if you want to see the note that the app is running.

<img src="media/app-off.png" width="300" alt="The companion app right after the first start: following is off, the reader is not searched for, the mark style is Frame">

The app right after the first start, before **Start following**: the chip says "Off", the Audiobook card
"Following is off", the Reader card "Not searching".

While following is on, a permanent notification says "Sending the audiobook position to the reader". It is
there because Android only lets an app keep a Bluetooth service open in the background while it shows one.
It has buttons for 15 seconds back, play or pause, and "Stop following".

If you like, add the tile "Follow audiobook" to the Quick Settings (pull them fully down, tap the pencil,
drag the tile up). It switches following on and off without opening the app; see
[usage.md](usage.md#without-opening-the-app).

## 6. Follow for the first time

1. **Phone:** in InkFollowPoint, following is on (the chip at the top says "Active").
2. **Phone:** open Storyteller and play the book. InkFollowPoint now shows the book, the audio file and the
   running position.
3. **Reader:** open `My Book (follow)`. Open the reader menu and choose **Follow Audiobook**.
4. The reader shows "Waiting for the phone" and, a few seconds later, "Phone connected". It jumps to the page
   the voice is on and marks the sentence.

<img src="media/reader-menu.jpg" width="300" alt="The reader menu of a book with the entry Follow Audiobook set to On">

If the entry "Follow Audiobook" is missing, or the reader keeps waiting, see
[troubleshooting.md](troubleshooting.md). How to use it from here on is in [usage.md](usage.md).

## Going back to plain CrossPoint

1. On the reader: Settings, General, "SD Card Firmware Update".
2. Choose the official CrossPoint file you kept on the card and confirm.

Books, settings and reading positions stay. The converted books keep working as ordinary EPUBs. With plain
CrossPoint the entry "Check for Updates" is back in the settings.

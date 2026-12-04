# Architecture

How the parts fit together, what travels between them, and why it is built this way. The details of each
part are in their own documents, linked at the end of every section.

## The parts

```mermaid
flowchart LR
    subgraph server [Your server]
        ST[Storyteller server]
        CV[inkfollowpoint-convert]
    end
    subgraph phone [Phone]
        APP[Storyteller app]
        CO[InkFollowPoint companion app]
    end
    subgraph reader [E-reader]
        FW[CrossPoint + follow mode]
    end
    ST -- "readaloud EPUB<br/>text, audio, timing" --> APP
    ST -- "readaloud EPUB" --> CV
    CV -- "reader EPUB<br/>text + time table<br/>via SD card" --> FW
    APP -- "media session:<br/>title, audio file, position, speed" --> CO
    CO -- "Bluetooth LE<br/>16 bytes" --> FW
```

| Part | Runs on | Job | Language |
| --- | --- | --- | --- |
| Storyteller server | your server | Aligns ebook and audiobook, writes the readaloud EPUB. Not part of this project. | |
| `inkfollowpoint-convert` | any computer | Makes the reader edition: removes audio, adds the time table. | Python, standard library only |
| Storyteller app | phone | Plays the audiobook. Not part of this project. | |
| Companion app | phone (Android) | Reads Storyteller's playback state, offers it over Bluetooth LE. | Kotlin |
| Follow mode | e-reader | Finds the sentence for a playback position, shows its page, marks it. | C++ (ESP32-S3, CrossPoint fork) |

> **Media to add [P11], photo `media/setup-overview.jpg`:** phone, reader and, if you like, the computer with
> the converter's output on the screen, arranged in the order of the diagram. Optional, for people who skip
> diagrams.

## Two kinds of data, two paths

**Once per book: the time table.** Which sentence is spoken when does not change while you listen. It is
computed once, by the converter, and travels with the book on the SD card. It is the large part of the data:
36 to 38 bytes per sentence, 43 KB for a book of three hours.

**All the time: the playback state.** Where the audiobook is right now changes constantly, but it is tiny:
which book, which audio file, which millisecond, how fast, playing or not. That is what goes over the air,
16 bytes at a time.

This split is the core of the design. Its consequences:

- The phone never needs the text of the book, and the reader never needs the audio.
- The companion app needs no access to Storyteller's files or server, only to its player.
- Nothing readable travels over Bluetooth: no title, no text.
- The reader can keep following for a few seconds without any message, because it knows the times of all
  sentences and has a clock.

## A session, step by step

```mermaid
sequenceDiagram
    participant S as Storyteller app
    participant C as Companion app
    participant R as Reader
    Note over C: Start following. GATT server up,<br/>advertising the service UUID
    Note over R: Follow Audiobook. Load the time table,<br/>start Bluetooth, scan for the service UUID
    R->>C: connect, subscribe to the state characteristic
    C->>R: state (read once, so the reader knows at once)
    S->>C: playback starts
    C->>R: state (playing, book, audio file, position, speed)
    Note over R: look up the sentence, show its page, mark it
    loop every 5 s while playing
        C->>R: state (heartbeat)
        Note over R: between messages, own clock times speed
    end
    S->>C: user seeks
    C->>R: state with the seek flag
    Note over R: jump to the new place
    S->>C: pause
    C->>R: state (paused)
    Note over R: the mark stays where the voice stopped
```

What the reader does with each message is specified in [protocol.md](protocol.md#how-the-reader-uses-it).

## Design decisions

### The reader looks up the sentence, not the phone

The phone could work out the sentence and send "go to sentence 4711". Instead it sends the raw playback
position and the reader does the lookup.

- The phone app stays small and needs nothing but the player state: no book files, no parsing, no storage
  permission.
- The reader can interpolate. With the times of all sentences on board, it advances on its own clock between
  messages. A phone that sent sentence numbers would have to send every sentence change in time, and every
  delayed message would be a late page.
- A lost message costs nothing as long as the next one arrives.

### Positions are per audio file

A readaloud EPUB has one audio file per chapter or part, and its timing (EPUB 3 Media Overlays, SMIL) refers
to positions inside these files. The player reports its position the same way. So the protocol carries the
audio file and the position inside it, and nobody has to add up durations. The audio file is identified by a
16-bit checksum of its name; the converter refuses a book in which two names collide.

### The book is identified by its title

The phone and the reader must agree on which book is meant without a shared database. Both sides have the
title: the reader from the EPUB, the phone from the player's metadata. The book id is a CRC-32 of the
normalised title (lower case, letters and digits only), so differences in spacing or punctuation do not
matter. It is a check against following the wrong book, not a secret and not a unique id for all books of
the world.

### The time table is a binary file inside the EPUB

The reader is a microcontroller with little memory. The time table is built for it:

- fixed-size records, so sentence *n* is at a known place
- sorted by audio file and start time, so a position is found by binary search
- stored uncompressed in the EPUB (a zip file), so the reader loads it with one read, without unpacking
- strings (ids, file names) in a separate area that the lookup never touches

The firmware keeps the whole table in memory while follow mode is on: 43 KB for the three-hour test book,
about 16 KB per hour of audio. A book of 50 hours comes to 0.8 MB, one of 100 hours to 1.6 MB. The X4 Pro
has 8 MB of extra memory (PSRAM) that such a block goes into, so this was left as it is; the alternative,
keeping only the header in memory and searching the file on the card, would matter on a device without
that memory. A table above 4 MB, some 250 hours, is refused.

It lives in `META-INF/`, where EPUB allows extra files, so the book stays a valid EPUB for every other
reader. Format: [timetable-format.md](timetable-format.md).

### Sentences are located by text offset, not by page

Pages do not exist in an EPUB; they depend on font, size and margins of the reader. So the time table does
not say "page 12" but "the sentence starts at character 5,310 of the visible text of chapter 3". CrossPoint
already keeps exactly this number for every page it lays out, for its own reading position. The reader asks
its layout "which page holds character 5,310" and gets the answer for the font you chose.

For this to work, the converter must count characters exactly as CrossPoint does, including the odd cases
(entities, white space, text in `head`). Both sides test against the same chapter; see
[timetable-format.md](timetable-format.md#visible-text-offset).

### The phone is the Bluetooth peripheral, the reader the central

It may look the wrong way round: usually the small device advertises and the phone connects. Here the phone
advertises and the reader connects.

- The reader decides when its radio is on. Outside follow mode the Bluetooth stack is not even loaded, which
  saves battery and, more important on this device, memory.
- On Android, advertising and serving one characteristic works from a foreground service and needs no
  permission to scan for devices.
- The reader scans for one service UUID and connects to whoever offers it. No pairing, no device list, no
  typing on an e-ink screen.

### Changes at once, heartbeat every five seconds

The phone sends when something changes (play, pause, seek, audio file, speed, mark style) and every five
seconds while playing. The heartbeat does two things: it corrects the drift between the two clocks, and it
tells the reader that the phone is still there. Twenty seconds without one, and the reader stops advancing
on its own: a lost "paused" message must not make it turn pages forever.

### The mark style travels with every message

The listener chooses the mark in the app, because a phone has a better screen for settings than an e-reader.
The choice sits in three spare bits of every message. The reader keeps no setting, needs no settings screen,
and changes at once.

### The mark is an ordinary page render

E-ink is slow, and partial updates of a small area need careful handling of the panel. Follow mode avoids
all of that: moving the mark is rendering the same page again with the mark at another place, using
CrossPoint's normal fast refresh, without the black flash of a full refresh, and at most once a second. It
was the simplest thing that could work, and on the X4 Pro it works well enough to read along.

## When things go wrong

| Situation | What happens |
| --- | --- |
| A message is lost | The next heartbeat corrects the reader within five seconds. |
| The phone goes out of range | After 20 seconds the reader treats playback as paused and searches for the phone again. After 10 minutes it switches follow mode off. |
| The player is closed while playing | The companion app sends the last state once more as "paused". |
| The phone plays another book | The reader shows a note, lets go of that phone after three seconds and looks for another one. |
| The voice is about to reach the next chapter | Nothing to wait for: the reader laid out the chapter's first pages while the current one was read. |
| The time table does not fit the text | The reader finds no page for the offset, tries a chapter reload at most every 3 seconds, and otherwise stays where it is. |
| The reader has too little memory for Bluetooth | Follow mode refuses to start and says so. |
| The reader goes to sleep | Follow mode ends first and releases the radio. It is off after waking up. |

## What it costs

| | |
| --- | --- |
| Book size | The audio is gone; the time table adds about 36 bytes per sentence. |
| Reader memory | The Bluetooth stack (about 50 KB of heap) only while follow mode is on, plus the time table in RAM (43 KB for a three-hour book, about 16 KB per hour). |
| Radio | A slow connection (100 to 200 ms interval, the reader may skip events), a few messages a minute. |
| Phone | One foreground service with a one-second timer, low-power advertising, no wake locks of its own. |

## Where to read on

- The converter: [converter.md](converter.md)
- The time table: [timetable-format.md](timetable-format.md)
- The Bluetooth link, step by step: [bluetooth.md](bluetooth.md)
- Who can listen and who can interfere: [security.md](security.md)
- The protocol: [protocol.md](protocol.md)
- The companion app: [companion-app.md](companion-app.md)
- The firmware: [firmware.md](firmware.md)

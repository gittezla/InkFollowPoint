# How it works inside

What happens between the phone and the reader, how the reader finds the page, and how the firmware differs from CrossPoint, on one page. The other documents in this folder go deeper into single parts.

## How the Bluetooth link works

For everyone who wants to know what happens between the two devices. The same explanation with more detail
is in [bluetooth.md](bluetooth.md), the exact bytes in [protocol.md](protocol.md).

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
book plays. [bluetooth.md](bluetooth.md#watching-it-yourself) says how.

## How the reader finds the sentence and the page

**The time table.** The converter writes a small binary file into the book, `META-INF/inkfollowpoint.ifp`.
For every sentence it holds the start and end time in its audio file, and where the sentence is in the text
of its chapter. The records have a fixed size and are sorted by audio file and start time, so the reader
finds "the sentence spoken at minute 12:34 of audio file 3" with a binary search. The firmware loads the
table into memory when follow mode starts: 43 KB for a three-hour book, about 16 KB per hour of audio,
which makes 0.8 MB for a book of 50 hours. The X4 Pro has 8 MB of extra memory for such things, so the
length of a book is not a limit in practice; a table above 4 MB (some 250 hours) is refused. Format:
[timetable-format.md](timetable-format.md).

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

More about each step: [architecture.md](architecture.md) for the reasons behind the design,
[firmware.md](firmware.md) for follow mode, [converter.md](converter.md) and
[companion-app.md](companion-app.md) for the other two parts.

## How the firmware differs from CrossPoint

In one sentence: the fork is CrossPoint 2.1.0-rc plus follow mode, without the menu entry for the online
update, and nothing else. It lives in its own repository, [InkFollowPoint-Firmware](../../../../InkFollowPoint-Firmware),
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
[measurements](firmware.md#measuring-on-the-device); the pages it lays out ahead are CrossPoint's ordinary
cache files.

**What you notice:** with a book that has a time table, the reader menu has one more entry. The settings
have no "Check for Updates". While follow mode is off, the reader behaves like CrossPoint. The firmware
version carries `ifp`.

The table with every single file is in
[firmware.md](firmware.md#how-the-fork-differs-from-crosspoint).

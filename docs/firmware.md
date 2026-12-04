# The reader firmware

The firmware is a fork of [CrossPoint](https://github.com/crosspoint-reader/crosspoint-reader) with one
addition: **follow mode**. It lives in its own repository, because it carries CrossPoint's full history and
licenses. This page describes what the fork adds and how it works, so the design can be understood, reviewed
and ported without reading the code first.

What follow mode looks like from the outside is in [usage.md](usage.md). The data it works on is specified
in [timetable-format.md](timetable-format.md) and [protocol.md](protocol.md).

![The reader next to the phone: a frame on the reader follows the words the audiobook speaks, and the page turns by itself](media/demo-follow.gif)

What the rest of this page explains, in 28 seconds ([with sound](media/demo-follow.mp4)): the mark moves
with the voice, the first page turn is a fast refresh, the second a full one. The book is *The Strange Case of Dr. Jekyll and Mr. Hyde* (Project Gutenberg), read by Kristin Hughes
for LibriVox.

![A jump: "+15 s" tapped in the app, and the reader turns to the new page](media/demo-jump.gif)

A jump: "+15 s" tapped a few times in the app, and the reader lands on the new page. This is the path "seek, message, lookup, page".

## How the fork differs from CrossPoint

In one sentence: the fork is CrossPoint 2.1.0-rc plus follow mode, without the menu entry for the online
update, and nothing else.

**The numbers.** Compared with the CrossPoint commit it is based on (`a2b0d48`), the fork

- touches 26 of about 1,200 files
- adds 2,612 lines and removes 25
- of these, 1,983 lines are in 14 new files, and 629 lines are additions to 12 existing files
- about a third of the added lines, 904, are tests that run on a computer and never reach the reader
- CrossPoint's own code in `src/` and `lib/` is about 247,000 lines of C and C++, so what the fork adds to
  the firmware itself is well under one percent of it

**Line by line.** Every file the fork touches:

| File | New or changed | Lines added / removed | What |
| --- | --- | --- | --- |
| `lib/FollowAlong/src/FollowLink.cpp` | new | 311 / 0 | The Bluetooth link to the phone |
| `lib/FollowAlong/include/FollowLink.h` | new | 92 / 0 | |
| `lib/FollowAlong/src/FollowState.cpp` | new | 42 / 0 | Decoding the phone's 16-byte message |
| `lib/FollowAlong/include/FollowState.h` | new | 33 / 0 | |
| `lib/FollowAlong/src/FollowTimeTable.cpp` | new | 128 / 0 | Reading and searching the time table |
| `lib/FollowAlong/include/FollowTimeTable.h` | new | 72 / 0 | |
| `lib/FollowAlong/library.json` | new | 11 / 0 | Declares the library to the build |
| `src/activities/reader/FollowMode.cpp` | new | 289 / 0 | Follow mode for one open book, and its figures for the measurement file |
| `src/activities/reader/FollowMode.h` | new | 103 / 0 | |
| `test/follow_offsets/FollowOffsetsTest.cpp` | new | 165 / 0 | Host test against the converter |
| `test/follow_offsets/CMakeLists.txt` | new | 51 / 0 | |
| `test/follow_table/FollowTableTest.cpp` | new | 650 / 0 | Host test: time table and message, also with broken input |
| `test/follow_table/CMakeLists.txt` | new | 31 / 0 | |
| `test/follow_table/stubs/Logging.h` | new | 5 / 0 | Empty log macros for the host test |
| `src/activities/reader/EpubReaderActivity.cpp` | changed | 450 / 17 | The reader screen: asking follow mode, turning to the page, drawing the mark, laying out the next chapter ahead, stopping before sleep and Wi-Fi |
| `src/activities/reader/EpubReaderActivity.h` | changed | 48 / 0 | |
| `src/activities/reader/EpubReaderMenuActivity.cpp` | changed | 20 / 3 | The menu entry "Follow Audiobook" |
| `src/activities/reader/EpubReaderMenuActivity.h` | changed | 11 / 3 | |
| `src/activities/settings/SettingsActivity.cpp` | changed | 4 / 0 | Leaves the online update out of the settings |
| `lib/GfxRenderer/GfxRenderer.cpp` | changed | 38 / 0 | One new drawing function for the gray mark |
| `lib/GfxRenderer/GfxRenderer.h` | changed | 6 / 0 | |
| `src/main.cpp` | changed | 31 / 2 | Keeps page turner, Wi-Fi, sleep and CPU scaling off the radio while follow mode has it |
| `lib/I18n/translations/english.yaml` | changed | 8 / 0 | Seven new texts |
| `lib/I18n/translations/german.yaml` | changed | 8 / 0 | The same in German |
| `platformio.ini` | changed | 3 / 0 | The build flag, in the three X4 Pro environments |
| `test/CMakeLists.txt` | changed | 2 / 0 | Registers the two host tests |

**How it is kept apart.** Everything the fork adds is inside `#if INKFOLLOWPOINT`. Only the X4 Pro
environments set `INKFOLLOWPOINT=1`; for every other device, and without the flag, the source builds plain
CrossPoint. The 25 removed lines are lines that had to change shape, for example function signatures that
got a parameter.

**The one thing the fork takes away.** CrossPoint's settings have an entry "Check for Updates" that
downloads and installs CrossPoint's newest release. In this fork that would replace InkFollowPoint with
plain CrossPoint without saying so. The entry is therefore left out (four lines in `SettingsActivity.cpp`);
the update code itself is untouched and unused. Updates, and the way back to CrossPoint, go through the SD
card.

**What the fork does not touch.**

- The start of the firmware, the partition layout and the update from the SD card. That is why going back
  to CrossPoint works the same way as getting here.
- Settings and their file, the book cache, reading positions, and every file format on the SD card. Follow
  mode keeps no setting and writes no file of its own (the one exception is the
  [measurement file](#measuring-on-the-device), and only if you put it on the card); a reader that goes
  back to CrossPoint finds everything as it was.
- The display driver, the fonts, the layout of pages. The mark is drawn with CrossPoint's ordinary drawing
  functions, plus the one new function for the gray planes.
- CrossPoint's Bluetooth page turner. Follow mode has its own small Bluetooth code and only makes sure the
  two never use the radio at the same time.
- Wi-Fi, sync, the web server, plugins, all other screens.

**What you notice as a user.**

- With a book that has a time table, the reader menu has one more entry, "Follow Audiobook". With every
  other book the menu is as before.
- While follow mode is off, the reader behaves like CrossPoint. The added code does nothing until follow
  mode is switched on, apart from checking, when a book is opened, whether it has a time table.
- The firmware version the reader shows carries `ifp`.
- The settings have no "Check for Updates". "SD Card Firmware Update" is where it was.

**Device.** Xteink X4 Pro (ESP32-S3 with PSRAM, SSD1677 e-ink controller).

## Where the code is

| File | Content |
| --- | --- |
| `lib/FollowAlong/include/FollowTimeTable.h`, `src/FollowTimeTable.cpp` | Reads and searches the time table. No dependencies on the rest of the firmware. |
| `lib/FollowAlong/include/FollowState.h`, `src/FollowState.cpp` | The phone's message: the 16 bytes decoded into a playback state. No dependencies either, so both can be tested on a computer. |
| `lib/FollowAlong/include/FollowLink.h`, `src/FollowLink.cpp` | The Bluetooth side: a worker task that scans, connects, subscribes and hands messages over. |
| `src/activities/reader/FollowMode.h`, `FollowMode.cpp` | Follow mode for one open book: glues time table and link together and answers "where is the voice now". |
| `src/activities/reader/EpubReaderActivity.cpp`, `.h` | The reader screen: asks follow mode several times a second, turns to the page, draws the mark, lays out the next chapter ahead. |
| `src/activities/reader/EpubReaderMenuActivity.cpp`, `.h` | The menu entry "Follow Audiobook" with its on/off state. |
| `src/activities/settings/SettingsActivity.cpp` | The settings without "Check for Updates". |
| `lib/GfxRenderer/GfxRenderer.cpp`, `.h` | One new function that writes part of the page into the panel's gray planes (for the gray mark). |
| `src/main.cpp` | Keeps the page turner, Wi-Fi, sleep and CPU scaling away from the radio while follow mode owns it. |
| `lib/I18n/translations/english.yaml`, `german.yaml` | The texts of the menu entry and the notes. |
| `test/follow_offsets/` | Host test: CrossPoint's chapter parser against the converter's golden chapter. |
| `test/follow_table/` | Host test: the time table reader and the message decoder, with valid and with broken input. |

## Lifecycle

```
menu "Follow Audiobook"
   │  refuse if the page turner wants the radio, or the last session is still closing
   ▼
load META-INF/inkfollowpoint.ifp into memory (at most 4 MB), check every offset once
map each chapter of the table to its place in the book's spine
start the link task ──► note "Waiting for the phone"
   │
   ▼            every 150 ms, from the reader's loop
 poll ──► place known? ──► turn to the page / move the mark
   │
   ▼
stop: menu again, page turner switched on, 10 minutes of silence, sleep, leaving the book
   └─► free the table, ask the link task to release the radio
```

The menu entry is offered only when the open book contains a time table. Follow mode is a property of the
open reader screen, not a setting: it is never on after a restart or after sleep.

## The time table in memory

`follow::TimeTable::parse()` takes the whole file as one buffer and checks it once: magic and version, that
every table lies inside the buffer, that every string offset points at a terminated string, that every
track's run of sentences lies inside the sentence table, and that every sentence names a valid track and
chapter. After that, lookups read the buffer directly without further checks. A table that fails a check is
rejected as a whole.

`find(trackKey, positionMs)` is the lookup from the format document: find the track with this key, then
binary-search its run of sentences for the last one that starts at or before the position. Before the first
sentence of a track the answer is "none".

**How much memory.** The table is held in memory as a whole while follow mode is on. The test book of 2.8
hours has 1,241 sentences in 10 audio files, and its table is 44,133 bytes. For longer books the table was
not estimated but built: the converter's own code wrote tables with the test book's sentences repeated
under further audio file names, every sentence with an id of its own, until the audio added up to 50, 100,
200 and 300 hours.

| Audiobook | Audio files | Sentences | Time table |
| --- | --- | --- | --- |
| 2.8 hours (the test book) | 10 | 1,241 | 44,133 bytes |
| 50 hours | 179 | 22,112 | 816,565 bytes (0.78 MB) |
| 100 hours | 355 | 43,947 | 1,636,368 bytes (1.56 MB) |
| 200 hours | 709 | 87,885 | 3,286,100 bytes (3.13 MB) |
| 300 hours | 1,060 | 131,546 | 4,932,885 bytes (4.70 MB), refused |

That is 36 to 38 bytes per sentence, or about 16 KB per hour of audio. A book with shorter sentences or a
faster narrator has more sentences per hour and a larger table.

The X4 Pro has 8 MB of PSRAM, and the buffer is taken from there, so even very long books fit. The firmware
refuses tables above 4 MB (`MAX_TABLE_BYTES`), some 250 hours, before reading them and says "Following not
possible". Nothing in the format gives way earlier: sentences are counted in 32 bits, audio files and
chapters in 16 bits. The host test reads a table of 88,200 sentences in 700 audio files and looks up three
places in every file. How long the reader takes to load a table is in the measurement file below. Reading
the table piece by piece from the card was considered and not built: with these numbers it would only help a
device without PSRAM, and it would put a card access into every lookup.

## The radio

The ESP32 has one radio, and CrossPoint already uses it for two things that must not run together with
anything else: Wi-Fi (sync, updates, plugins) and its own Bluetooth page turner. Follow mode is the third
user, so most of `FollowLink` is about ownership. The same story from the outside, with the Bluetooth terms
explained, is in [bluetooth.md](bluetooth.md).

- **A worker task does all radio work.** `start()` and `stop()` only set flags. The task brings the NimBLE
  stack up, scans, connects, and at the end takes everything down again. The reader's loop never waits for
  Bluetooth, except in `stop()` with a time limit.
- **Memory gate.** The task starts the stack only if the heap has room for it (about 50 KB) and still has a
  largest free block of 24 KB afterwards, so page layout keeps working. The numbers are the ones CrossPoint
  measured for its page turner on the ESP32-S3. If the heap is too small, follow mode gives up with
  "Following not possible" instead of starving the reader.
- **Finding the phone.** Passive scan in slices of one second for the InkFollowPoint service UUID, which is
  in the advertisement itself. The first connectable advertiser wins. No scan results are stored, so a room
  full of Bluetooth devices costs no memory. Between unsuccessful slices the task pauses two seconds.
- **The wrong phone.** Two phones in one room may both run the companion app, and the first advertiser may
  be the one that plays another book. When the connected phone has reported another book for three seconds,
  follow mode calls `Link::tryAnother()`: the task disconnects and scans again, and for eight seconds the
  scan passes over the address it just left. A second phone is found in that time; with only one phone
  around, the same one is taken again after the eight seconds, and it is not dropped again for a minute. A
  phone that has sent nothing yet (the app sends nothing while no book is loaded) is never dropped. The note
  "Phone connected" after such a change appears only once the right book is heard.
- **The connection.** Connect (3 s timeout), find service and characteristic, subscribe, read the
  characteristic once so the first state is there at once. Connection interval 100 to 200 ms, the reader may
  skip up to four connection events, supervision timeout 6 s: a slow, cheap link, because only a few messages
  a minute travel on it.
- **Handing over messages.** The notification callback runs on NimBLE's task. It decodes the 16 bytes,
  stamps them with the time of arrival and stores them as "latest" under a short lock. The reader's loop
  takes the latest message when it polls; older ones are simply overwritten.
- **Letting go.** On `stop()` the task disconnects, waits until NimBLE confirms it (up to 10 s, the stack
  cannot be hurried), deletes its client and shuts the stack down. Until that is done, `radioBusy()` is true.
- **Everyone else asks first.** `main.cpp` wires `radioBusy()` into the places where the page turner would
  start its stack, where Wi-Fi would start before sleep, and where the CPU would slow down when idle. A new
  follow session also refuses to start while the previous one is still closing.
- **Two waits.** Leaving follow mode while reading waits 300 ms and lets the task finish in the background.
  Before sleep and before anything that needs Wi-Fi, the reader waits up to 15 s for the radio to be free.

## From a message to a place in the text

`FollowMode::poll()` runs every 150 ms and answers one question: where in the text is the voice now? Its
steps, in order:

1. **Still allowed?** If the page turner was switched on, or the link gave up, follow mode ends with a note.
2. **New message?** Take it. A message about the open book restarts the silence timer.
3. **Silence.** Ten minutes without a message about this book: follow mode ends.
4. **Wrong book.** If the phone's book id is not the table's, show "Phone plays another book" once and
   answer "unknown". After three seconds of that, ask the link to try another phone (see "The wrong phone"
   above).
5. **Can the position be trusted?** While the message says "playing", the reader only advances if the link
   is up and the last message is younger than 20 seconds. Otherwise it answers "unknown" and the page stands.
6. **Where is playback now?** Paused: the reported position. Playing: the reported position, plus the time
   since the message arrived multiplied by the speed, plus half a second of lead. The lead covers the way of
   the message and the time the screen needs.
7. **Which sentence?** `find()` in the time table. None: answer "unknown".
8. **Where inside the sentence?** The text of the sentence is taken as spoken evenly: a third into its time
   is a third into its characters. This gives one visible text offset, the *place of the voice*.
9. **What to mark?** The whole sentence, as a range of visible text offsets. With the short mark, the
   sentence is cut into equal stretches of about 36 characters (about six English words) and the stretch that
   holds the place of the voice is marked; sentences shorter than 54 characters are marked whole.

The answer is a chapter (as a spine index), the place of the voice, the range to mark and the mark style.

Step 8 is why a sentence that runs over a page break turns the page in the middle of the sentence, when the
voice gets there, and not at its start or end.

## From a place in the text to a page

`EpubReaderActivity::followJump()` gets that answer and decides what the screen has to do. CrossPoint
already knows, for every page it has laid out, which visible text offset the page starts at; that is how it
stores reading positions. Follow mode uses the same functions as CrossPoint's progress sync.

- **Still on the page follow mode put up?** Follow mode remembers the offset range of the page it last
  showed. While the place of the voice is inside it, no page turn is needed; at most the mark moves.
  Small steps back (up to 40 characters before the page start) are tolerated: they come from the timing of
  messages, not from the listener, and must not flip the page back and forth.
- **Another page of this chapter?** Ask the layout for the page that holds the offset, show it, remember its
  range.
- **Another chapter, or text that is not laid out yet?** Reload the chapter with the offset as its target;
  CrossPoint's render task lays the chapter out up to that offset and shows the page. At most once every
  three seconds, so a table that does not fit the text cannot make the screen flicker forever.
- **The listener turned a page by hand?** Then the shown page is not the remembered one, and follow mode
  leaves it alone until the voice leaves the remembered page.

`followJump()` never waits. If the render task is busy, it returns and the next poll tries again.

## The next chapter, ahead of time

CrossPoint lays a chapter out when it is opened for the first time and keeps the result on the card. For a
listener that would mean a wait at every chapter change, with the voice already in the new chapter. So the
reader does part of that work early.

- **Which chapter.** Once per chapter, `FollowMode::poll()` walks the time table forward from the sentence
  being spoken to the first sentence of another chapter. That is the chapter the voice reaches next, which
  is not always the next file of the book: chapters without narration are skipped.
- **When.** `EpubReaderActivity::followPrepareTick()` runs from the reader's loop when nothing else is to do,
  and only in the 400 ms after a render of the page being followed. The mark moves at most once a second,
  so the reader has just been drawn and has time. It does nothing while a button is held, a menu is open,
  the chapter on screen is still being laid out, the page turner holds memory, or the heap is below the
  limits CrossPoint uses for its own background layout.
- **How much.** One bounded piece of work: up to 6 pages or 700 ms, whichever comes first, with CrossPoint's
  own layout code and a section object that exists only for this call. When it is destroyed, CrossPoint
  writes what was laid out to the card as a partial section file, the same kind it writes when the listener
  leaves a chapter while it is being laid out.
- **How often.** Once per chapter if at least 2 pages came out of it, otherwise a second try after the next
  render, and then no more. A chapter that is already on the card costs one look at its file.
- **What it buys.** At the chapter change the reader finds the first pages laid out, shows the page with the
  voice at once and lays out the rest in the background, as it does for every partial chapter.

The price is a mark that can stand still for up to about a second, once per chapter. Built and not yet
measured on a device.

## Drawing the mark

The mark is drawn while the page is rendered, by `drawFollowMark()`. It walks the lines of the page and, in
each line, the words whose position in the text lies inside the marked range (CrossPoint keeps the source
position of every laid-out word; its clipping highlights use the same geometry). A word belongs to the range
it starts in. The marked words of one line give one rectangle. Per style:

| Style | Drawn |
| --- | --- |
| Line under the text | A line 2 px thick, 3 px below the baseline, from the first to the last marked word of the line. Over the text. |
| Frame | A rectangle 2 px thick around the marked words of the line, 3 px wider than the text on each side. Over the text. |
| Bar in the margin | A bar 4 px wide, 5 px left of the text column, as high as the line. Over the text. |
| Gray background | The rectangle filled with gray under the text; two ways, see below. |
| None | Nothing. |

Moving the mark is a normal render of the same page. Two things keep that cheap and calm:

- At most one such render a second. Sentences that follow each other faster share one.
- A render that only moves the mark does not count as a page turn: it does not use up the pages until
  CrossPoint's next cleaning refresh, and it is never that refresh itself, which would flash the screen at
  every sentence.

Pages with images get no mark. Their render needs a base refresh and a gray pass, which is too slow and too
restless to repeat for every sentence.

### The two grays

E-ink has no cheap gray. CrossPoint offers two ways to get one, and the gray mark uses both.

**Dot pattern.** A fine regular pattern of single black pixels, drawn into the black-and-white page under
the text. Works on every panel and in every mode. Its weakness showed in the first device test: where the
previous page had letters, the old letters can show through the pattern as white shapes. The likely cause,
derived from the display driver and not measured: there the white pixels of the pattern are driven harder
than elsewhere, which washes out the single black pixels between them.

> **Media to add [P10], photo `media/gray-ghosting.jpg`:** close-up of that effect. The same picture as in
> troubleshooting.md.

**The panel's own gray.** On the X4 Pro, with text anti-aliasing on, CrossPoint renders a text page with a
waveform that can drive each pixel to black, white or gray in one go; it uses the grays for the smoothed
edges of letters. The page reaches the panel as a black-and-white image plus two *gray planes* that say
which pixels become gray. For the gray mark, a new function `GfxRenderer::copyPageToGrayPlanes()` writes
the mark's rectangle into those planes: paper becomes gray, ink stays black. The black-and-white page keeps
white paper there, so nothing is dithered. Inside the mark the letters lose their smoothed edges and look
slightly bolder.

The panel gray is used when all of these hold: the device is an X4 Pro, the page is rendered with the
combined gray waveform (text anti-aliasing on), light mode, no images on the page. In every other case the
dot pattern is used. A first test on a device was not convincing: letters of the previous page
show through the panel gray as well. Why, and whether they can be driven away, is not examined yet.

> **Media to add [P9], photo `media/mark-gray-closeup.jpg`:** a macro shot of the gray mark, close enough
> to tell dots from real gray. Once the new build is tested: one picture of each, side by side.

## Timing constants

All in one place. They are plain constants in the code; none is a setting.

| Constant | Value | Meaning |
| --- | --- | --- |
| Poll interval | 150 ms | How often the reader screen asks follow mode. |
| `TURN_LEAD_MS` | 500 ms | How far ahead of the voice the page is chosen. |
| `STALE_PLAYING_MS` | 20 s | Without a message for this long, playback counts as paused. Four missed heartbeats. |
| `PAUSED_AWAKE_MS` | 2 min | The reader stays awake this long after the last message about its book. |
| `SILENCE_STOP_MS` | 10 min | Without a message about its book for this long, follow mode ends. |
| `UNDERLINE_PAUSE_MS` | 1 s | Shortest time between two moves of the mark. |
| `BACK_TOLERANCE_CHARS` | 40 | Steps back up to this many characters turn no page. |
| `SHORT_MARK_CHARS` | 36 | Length of a stretch of the short mark. |
| `RELOAD_PAUSE_MS` | 3 s | Shortest time between two chapter reloads. |
| `OPEN_END_RECHECK_MS` | 2 s | While the end of the shown page is not laid out yet, look again this often. |
| `SCAN_SLICE_MS` | 1 s | Length of one scan for the phone. |
| `RETRY_PAUSE_MS` | 2 s | Pause after a scan that found nothing. |
| `CONNECT_TIMEOUT_MS` | 3 s | Longest wait for a connection. |
| `RELEASE_WAIT_MS` | 10 s | Longest wait for NimBLE to confirm a disconnect. |
| `QUICK_STOP_MS` / `FULL_STOP_MS` | 300 ms / 15 s | How long the reader waits for the radio when follow mode ends while reading / before sleep and Wi-Fi. |
| `HOP_AFTER_MS` | 3 s | A connected phone that plays another book is dropped after this long. |
| `AVOID_MS` | 8 s | The scan passes over the phone it just dropped for this long. |
| `HOP_AGAIN_MS` | 1 min | Shortest time between two such drops while the right book is not heard. |
| `MAX_TABLE_BYTES` | 4 MB | Largest time table that is read. |
| `PREPARE_PAGES` / `PREPARE_BUDGET_MS` | 6 / 700 ms | How much of the next chapter is laid out ahead in one go. |
| `AFTER_RENDER_MS` | 400 ms | Laying out ahead starts only this soon after a render. |

## Measuring on the device

Three figures were chosen from CrossPoint's numbers or by estimate and are not measured yet: the stack of
the link task, the memory Bluetooth takes, and the battery follow mode costs. The firmware collects them
during every session and gives them out in two ways.

**A file on the card, if you ask for it.** Put an empty text file named `inkfollowpoint-log.txt` into the
top folder of the SD card. From then on every follow session appends a few lines to it when it ends:

```
InkFollowPoint 2.1.0-rc+ifp-3b5543e: follow session of 62 min
  time table: 44133 bytes, 1241 sentences, ready in 180 ms
  free memory at start: 181234 bytes internal, 7012345 bytes PSRAM
  Bluetooth: took 51234 bytes of internal memory, largest free block then 65536 bytes
  link task stack: 5120 of 8192 bytes never used
  next chapter laid out ahead: 3 times, 14 pages, longest 640 ms
  battery: 80% -> 71%
```

(The numbers here are made up.) Follow mode never creates the file; without it nothing is written. Delete
the file to stop. This is the way for readers whose USB port is locked and shows no log.

| Line | Says |
| --- | --- |
| time table | The size of this book's table in memory, and how long it took to read it from the book, check it and find its chapters. |
| free memory at start | The heap before Bluetooth starts. |
| Bluetooth | What starting the Bluetooth stack took from the internal heap, and the largest block left for page layout. |
| link task stack | The stack's reserve. A small number means the stack must grow, a large one that it can shrink. If follow mode ended while the reader went on (not before sleep), the task may still have been closing; the line says so. |
| next chapter laid out ahead | How often the reader prepared a chapter, and the longest time it was busy with it. |
| battery | Battery over the session. Only meaningful for sessions of an hour or more, and without charging. |

**The log.** The same figures go to the firmware's log on the USB serial port (115200 baud), on devices
where that port is open: `Follow mode on: …`, `Bluetooth up: …`, `Next chapter (spine …) laid out ahead: …`,
`Follow mode ran … min; battery …`, `Bluetooth released; … of 8192 bytes of the link task's stack were never
used`.

## Tests

- **Host test `FollowOffsetsMatchConverter`** (`test/follow_offsets/`). Runs CrossPoint's real chapter
  parser over the converter's golden chapter and compares the visible text offset of every sentence with the
  numbers the converter computed. If a rebase onto a newer CrossPoint changes how the parser counts, this
  test fails before a book does.
- **Host test `FollowTableTest`** (`test/follow_table/`). The two parsers that read data from outside, built
  with the address and undefined-behaviour sanitizers so a read past the end of a buffer stops the test.
  - The time table: a valid table is read and searched; then the same table is rejected when it is empty,
    cut off at every possible length, of another format version, or when its sections, strings, tracks or
    sentences point outside the file. A table as large as a 200-hour audiobook's (88,200 sentences in 700
    audio files, a little over 3 MB) is read and searched in every file. A last test flips random bytes
    20,000 times and searches every table that is still accepted.
  - The message: the example from [protocol.md](protocol.md) decodes to the documented values; short
    messages and other versions are rejected and leave the last state alone; 200,000 random messages are
    decoded without a fault.
- **The converter's `lookup`** is the reference for `TimeTable::find()`.
- **On the device.** Everything that involves the radio and the screen is tested by hand on an X4 Pro. What
  was tested with which build is noted in the [changelog](../CHANGELOG.md) and in the state table of the
  [README](../README.md#state-of-the-project).

## Building

The fork builds like CrossPoint, with PlatformIO:

```sh
CROSSPOINT_RC_HASH="ifp-$(git rev-parse --short=7 HEAD)" pio run -e x4pro-gh_release_rc
# result: .pio/build/x4pro-gh_release_rc/firmware.bin
```

`CROSSPOINT_RC_HASH` ends up in the version the reader shows (in the settings and under "About"): `ifp-` plus
the commit of the fork that was built, for example `2.1.0-rc+ifp-3b5543e`. That way the reader itself says
which build it runs. Earlier builds all carried the commit of CrossPoint they are based on, `ifp-a2b0d48`,
and could not be told apart on the device.

The host tests:

```sh
cmake -S test -B build/test -G Ninja -DCMAKE_BUILD_TYPE=Release
cmake --build build/test --target FollowOffsetsTest FollowTableTest
build/test/follow_offsets/FollowOffsetsTest
build/test/follow_table/FollowTableTest
```

Install the result from the SD card as described in [setup.md](setup.md#2-put-the-firmware-on-the-reader).

## Keeping up with CrossPoint

The fork is meant to be rebased onto newer CrossPoint versions. The places most likely to need attention
then:

- `EpubReaderActivity.cpp`, where most of the integration lives and where CrossPoint itself changes often.
- The chapter parser's way of counting visible text. The host test guards it; if it changes, the converter
  must change with it and books must be converted again.
- The display driver's gray path, which the panel gray depends on.
- The page turner's memory limits, which follow mode copies.

## Porting to another device

Untested, but this is what it would take for another device CrossPoint supports:

- Set `INKFOLLOWPOINT=1` for its environment. It needs Bluetooth LE and enough heap for the NimBLE stack;
  the memory gate uses numbers measured on the ESP32-S3.
- Page following and all marks except the panel gray use only CrossPoint's ordinary drawing and should work
  as they are. The panel gray is specific to the X4 Pro and falls back to the dot pattern elsewhere.
- Check how long a page render takes on that panel. The one-second limit for mark moves was chosen for the
  X4 Pro.

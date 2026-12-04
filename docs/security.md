# Security

What could go wrong on purpose: who can listen, who can interfere, what a bad file can do, and what has
deliberately been left open. [Privacy](bluetooth.md#privacy) says what is sent; this page says what someone
else can do with it.

This is a review of the project's own code by reading it, not an independent audit. None of the attacks
below has been tried in practice. One part is tested: the two places where the reader takes in bytes that
someone else made are run against damaged input on a computer (see below).

## The short version

- Nothing in this project reaches your files, your accounts or the internet. In the project's own code no
  way was found to read data from the phone or the reader over Bluetooth, or to run code on them.
- The Bluetooth link is open on purpose: no pairing, no encryption. Someone within radio range can read the
  16 bytes the phone sends, and can pretend to be a phone towards a reader that is looking for one.
- The worst realistic outcomes are a loss of privacy (someone learns what you listen to and where you are in
  it) and a nuisance (your reader turns to pages you did not ask for).
- All of it needs someone close by, roughly within ten metres, more with a good antenna, and only while
  following is switched on.

## What keeps the attack surface small

- **Nobody can connect to the reader.** It never advertises. It listens passively and opens the connection
  itself, and outside follow mode its Bluetooth is not started at all.
- **The phone offers one value, read only.** The characteristic can be read and subscribed to, not written.
  A stranger's device cannot send the phone anything the app would act on, and cannot steer the audiobook.
- **The message is rigid.** The reader accepts 16 bytes with the right version number and reads nothing but
  numbers from them: no text, no lengths, no paths. Shorter messages and other versions are dropped.
- **Wrong numbers are harmless numbers.** A position outside the book finds no sentence. A chapter that does
  not exist is ignored. An unknown mark style is drawn as the line under the text.
- **The time table is checked before use.** Every section, index and string of the file is checked against
  its size once; a table that fails is rejected as a whole and follow mode does not start.
- **Both readers of foreign bytes are tested with damaged input.** A test in the firmware repository feeds
  the time table reader every truncated version of a valid table, fields set to values that like to break
  bounds checks, and 20,000 random changes, and does every lookup on each table that is still accepted. It
  feeds the message decoder short messages, other versions and 200,000 random messages. The test runs with
  the compiler's address and undefined-behaviour checks, which stop at the first read outside the data. It
  covers these two functions, not the Bluetooth software underneath.
- **No online update.** The fork leaves out CrossPoint's menu entry for the online update. The firmware on
  the reader changes only when you choose a file on the SD card.
- **The app has no internet permission**, no account, and its background service is not open to other apps.
  The service of its Quick Settings tile can be bound by Android alone, and the buttons of its notification
  address the app's own service by name.
- **Nothing is stored about the other side.** No keys, no addresses, no list of devices: there is nothing to
  steal and nothing that goes stale.

## The Bluetooth link

| Weakness | What someone nearby can do | How serious |
| --- | --- | --- |
| No encryption, no pairing | Read the book number, the position, the speed and the mark style. Any device may connect to the phone and ask for the value. | Certain to work, little harm |
| The book number is a checksum of the title | Guess the book: compute the number for a list of titles and compare. | Easy for well-known titles |
| A fixed service UUID in the advertisement | See that this phone runs InkFollowPoint, and recognise it again by book number and position, although Android changes the radio address regularly. | The most realistic weakness |
| The reader takes the first phone it finds that plays its book | Pretend to be the phone while the reader is searching: make it turn to other pages, change the mark, keep it awake. | A nuisance; needs intent and nearness |
| Messages are not signed | Inject messages into a running connection. | Possible in theory, needs special radio equipment |
| The phone advertises until you stop it | Find a phone on which "Stop following" was forgotten. | A matter of habit |

### Listening

The 16 bytes are sent in the clear, and the phone answers every device that connects and asks. What they
say is listed under [Privacy](bluetooth.md#privacy). A listener learns that you are listening, how fast, and
where in the book you are, and can tell two sessions with the same book apart from sessions with another.

The book number is a CRC-32 of the title in lower case without spaces and punctuation. That is a checksum,
not a disguise: whoever has a list of titles can compute their numbers and look yours up.

### Being recognised

Android changes the address a phone advertises with, so the address alone does not follow you around. The
service UUID is the same for everyone and says "InkFollowPoint is running here". The book number and a
position that grows from day to day are enough to recognise one listener among few.

### A fake phone

The reader has no way to tell your phone from another device that advertises the same service. While it is
searching ("Waiting for the phone"), a device that answers first gets the connection. With the right book
number, which it can read from your real phone or compute from the title, it can then

- make the reader turn to any place in the open book, and so move the reading position the reader saves,
  exactly as following normally does
- change the mark style
- keep the reader awake by sending messages, which costs battery
- keep the reader busy, so that it does not connect to your phone

With a wrong book number the reader shows "Phone plays another book", lets go of the device after three
seconds and looks for another phone. It returns to such a device at most once a minute, and only when it
finds no other, so a device with the wrong number cannot keep the reader away from your phone. With the
right number it can. Without any message about the open book, follow mode switches itself off after ten
minutes.

What a fake phone cannot do: open another book, read anything from the reader, write files, reach the
reader's settings or its Wi-Fi, or keep follow mode on after you switch it off. Page changes are limited by
the reader itself: the mark moves at most once a second, a chapter is reloaded at most every three seconds.

A sign that something else is connected: the app shows the number of readers that subscribed. "2 readers
connected" with one reader in the room deserves a look. A device that only reads the value once does not
show up there.

### The stacks underneath

Under the project's code sit the Bluetooth software of the reader's chip (NimBLE) and of Android. A flaw
there would be reachable from the air like in any other Bluetooth product, on the reader only while follow
mode is on, on the phone while Bluetooth is on at all.

## Files

**The book on the SD card.** The time table inside the EPUB is data from whoever converted the book. The
firmware checks it completely before the first lookup, loads it into memory as a whole (a file above 4 MB
is refused before it is read, and follow mode does not start), and afterwards only reads numbers and
chapter names from it. Text positions that do not fit the chapter find no page, and the reader stays where
it is. The rest of the EPUB is handled by CrossPoint as always. One thing is new there: while a chapter is
read, the reader lays out the start of the chapter the table names as the next one. That is the same work
CrossPoint does when you turn into that chapter, only earlier.

**The converter.** It reads a readaloud EPUB and writes a new EPUB. It unpacks nothing onto the disk, so
file names inside the book cannot escape into your folders. It does not limit sizes, so a file built to
blow up when unpacked could use a lot of memory; convert books from your own Storyteller server. The Docker
examples run it without network, as an unprivileged user, with the library mounted read only.

**The Storyteller app.** The companion app reads Storyteller's player through the media session that
Storyteller offers to every app on the phone. The companion app adds no new way in: its own buttons, on the
screen and in its notification, and its sleep timer are the only things that make it send a command there,
and the commands are play, pause and seek.

## Installing

Each release carries the app signed with a release key, the firmware file, and a file `SHA256SUMS.txt` with
the checksums of both. The first release is being prepared.

- The release key of the app lives only with the maintainer and, encrypted, in the repository's secrets; the
  release workflow uses it and deletes its copy afterwards. Android installs an update only if it carries the
  same key as the installed app.
- Test builds of the app from CI are signed with a different, debug key that lives in CI. Anyone who can
  write to the repository can produce such a build. Use the APK from a release.
- The reader installs any firmware file you choose from the SD card; it checks that the file is a firmware,
  not who made it. Compare the checksum with `SHA256SUMS.txt`, and install only builds you made or trust.
- CrossPoint's online update is not offered. It would fetch CrossPoint's release and replace InkFollowPoint
  without saying so.

## What you can do today

- Tap "Stop following" when you are done: in the app, in its notification or on the Quick Settings tile.
  The phone then stops advertising, and the reader switches its Bluetooth off by itself.
- Where strangers are within a few metres and it matters to you what they learn, do not follow.
- If the reader jumps around without reason, switch follow mode off and on again, and look at the number
  of readers in the app.

## What could be added

None of this is built. It is listed so that the open points are visible.

1. **Stop advertising by itself.** The app could end following when nothing has played and no reader has
   been connected for a while. Small, and it closes the "forgotten" case.
2. **A shared key that travels on the SD card.** The converter could put a random key into the book, and
   the app would get the same key. Messages could then be signed and the book number disguised, without a
   pairing dialog on a reader with a handful of buttons. A new protocol version.
3. **Pairing with encryption.** The standard answer. It costs memory on the reader, needs a way to confirm
   the pairing there, and stores keys on both sides.

## Reporting a problem

There is no formal process yet. Open an issue; if you think the problem is serious, describe what is
affected and leave out the details that would help someone misuse it until it is fixed.

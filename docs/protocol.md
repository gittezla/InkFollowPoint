# Phone to reader protocol

Version 1. The companion app 0.1.0 and the first firmware build use it.

The companion app on the phone reads the playback state of the Storyteller app and sends it to the reader
over Bluetooth Low Energy. The reader finds the sentence on its own, using the time table of the book
(see [timetable-format.md](timetable-format.md)).

## Roles

- Phone: GATT server and peripheral. While following is switched on in the app, it advertises the
  InkFollowPoint service UUID, connectable, without a device name.
- Reader: central. It scans for the service UUID only while follow mode is on, connects to the first phone
  that offers it, subscribes to the state characteristic and reads it once. After a drop it scans again.

| What | UUID |
| --- | --- |
| Service | `6e770001-b24d-478c-b179-a619d9e01d94` |
| State characteristic (read, notify) | `6e770002-b24d-478c-b179-a619d9e01d94` |

## State characteristic, 16 bytes, little endian

| Byte | Field | Meaning |
| --- | --- | --- |
| 0 | version | 1; the reader ignores other versions |
| 1 | flags | bit 0: playing; bit 1: seek happened since the last message |
| 2–5 | book_id | CRC-32 of the normalised book title, as in the time table |
| 6–7 | track | CRC-16 key of the audio file name, as in the time table |
| 8–11 | position_ms | playback position inside that audio file |
| 12–13 | speed | playback speed in thousandths (1000 = 1.0×); 0 is read as 1000 |
| 14–15 | seq | running number, wraps at 65535 |

Before the first message the characteristic holds 16 zero bytes, which the reader ignores (version 0).

The phone sends a message on play, pause, seek, track change and speed change, and every 5 seconds while
playing. When the player disappears while it was playing, the phone sends the last state once more as
paused. A message Android did not accept is sent again a second later. Between messages the reader
advances the position with its own clock and the speed, for as long as the 5 second messages keep coming. No titles,
text or other personal data travel over the air.

Positions are per audio file, because that is what the player reports and what the time stamps in the
EPUB refer to. The phone takes the audio file name from the media item id that the Storyteller app
reports (the path of the audio file inside the EPUB), percent-decodes it and keeps only the part after the
last `/`.

## How the reader uses it

- A different `book_id` than the open book's time table: the reader shows a note once and does nothing.
- The sentence is the last one in that audio file whose start time is at or before the position. In a pause
  between two sentences the previous one stays. Before the first sentence of a file there is none.
- Inside the sentence the reader estimates the place from the time into it (the text is taken as spoken
  evenly), half a second ahead of the voice, and shows the page that holds that visible text offset
  (see [timetable-format.md](timetable-format.md)), also across chapters. A sentence that runs over a page
  break therefore turns the page when the voice gets there. Steps back of a few words turn no page.
- The spoken sentence is underlined on the page. A sentence change on the same page repaints that page, at
  most once a second; pages with pictures get no line, because their repaint is too slow for every sentence.
- While the link is down, or when no message has come for 20 seconds, the reader treats playback as paused:
  it does not turn pages from its own clock.
- Without a message about the open book for 10 minutes the reader switches follow mode off. While this book
  is playing, and for 2 minutes after its last message, the reader does not go to sleep on its own.

## Check values

Both sides have unit tests with these values:

| Input | Result |
| --- | --- |
| CRC-16/CCITT-FALSE of `123456789` | `0x29B1` |
| book_id of `The strange case of Dr. Jekyll and Mr. Hyde` | `0x5209C9F3` |
| playing, book `0x5209C9F3`, track `0x29B1`, 123456 ms, speed 1.25, seq 7 | `01 01 f3 c9 09 52 b1 29 40 e2 01 00 e2 04 07 00` |

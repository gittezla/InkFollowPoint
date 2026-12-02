# Phone to reader protocol (draft)

Status: draft. It will be fixed when the companion app and the firmware are written.

The companion app on the phone reads the playback state of the Storyteller app and sends it to the reader
over Bluetooth Low Energy. The reader finds the sentence on its own, using the time table of the book
(see [timetable-format.md](timetable-format.md)).

## Roles

- Phone: GATT server and peripheral, advertises the InkFollowPoint service UUID.
- Reader: central. It connects only while follow mode is switched on.

## State characteristic (read, notify), 16 bytes, little endian

| Byte | Field | Meaning |
| --- | --- | --- |
| 0 | version | 1 |
| 1 | flags | bit 0: playing; bit 1: seek happened since the last message |
| 2–5 | book_id | CRC-32 of the normalised book title |
| 6–7 | track | CRC-16 key of the audio file name |
| 8–11 | position_ms | playback position inside that audio file |
| 12–13 | speed | playback speed in thousandths (1000 = 1.0×) |
| 14–15 | seq | running number, lets the reader drop stale messages |

The phone sends a message on play, pause, seek, track change and speed change, and every 5 seconds while
playing. Between messages the reader advances the position with its own clock and the speed. No titles,
text or other personal data travel over the air.

Positions are per audio file, because that is what the player reports and what the time stamps in the
EPUB refer to.

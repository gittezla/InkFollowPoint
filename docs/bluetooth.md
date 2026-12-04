# How the Bluetooth link works

For everyone who wants to know what happens between the phone and the reader: who talks to whom, what is
sent, how the two find each other, and what happens when the link breaks. No knowledge of Bluetooth is
assumed; the terms are explained as they come up.

The exact bytes of a message are specified in [protocol.md](protocol.md). The code on each side is described
in [companion-app.md](companion-app.md#talking-to-the-reader) and [firmware.md](firmware.md#the-radio).

![The first start: the reader card in the app goes from "Waiting for the reader" to "1 reader connected"](media/demo-start.gif)

The first start, the same clip as in the setup guide. It shows the part of this page that one can see: the reader card in the app goes from "Waiting for the reader" to "1 reader connected".

## The short version

- It is **Bluetooth Low Energy** (BLE), the energy-saving kind of Bluetooth that fitness bands and sensors
  use, not the classic Bluetooth of headphones.
- The **phone offers** one tiny piece of data: the playback state, 16 bytes. The **reader fetches** it and
  asks to be told whenever it changes.
- The phone sends a new state when something changes and every five seconds while the book plays. That is
  about twelve short messages a minute.
- There is no pairing, no PIN and no list of devices. The reader looks for a phone that offers the
  InkFollowPoint service and takes the first one it finds; if that phone plays another book, it lets go and
  looks for the next.
- The reader's Bluetooth is on only while follow mode is on.

## Who does what

BLE knows two pairs of roles, and it helps to keep them apart.

**Finding each other: advertiser and scanner.** A device that wants to be found sends short radio packets,
*advertisements*, a few times a second. A device that looks for others listens for them: it *scans*.

**Talking: server and client.** Once connected, one side holds data and the other reads it. The side with
the data is the *GATT server*, the other the *client*. The data is organised in *services* (a group that
belongs together) and *characteristics* (single values in it), each named by a UUID, a long number.

In InkFollowPoint:

| | Phone (companion app) | Reader (follow mode) |
| --- | --- | --- |
| Finding | advertises | scans |
| Connection | accepts it ("peripheral") | opens it ("central") |
| Data | holds it (server) | reads it (client) |

That is the other way round than usual, where the small device advertises and the phone connects. The
reasons are in [architecture.md](architecture.md#the-phone-is-the-bluetooth-peripheral-the-reader-the-central);
the most important one is that the reader then decides by itself when its radio is on.

## What the phone offers

One service with one characteristic:

| | UUID | |
| --- | --- | --- |
| Service | `6e770001-b24d-478c-b179-a619d9e01d94` | "this phone runs the InkFollowPoint companion app" |
| State characteristic | `6e770002-b24d-478c-b179-a619d9e01d94` | the playback state, 16 bytes |

The characteristic can be used in two ways:

- **Read.** The client asks, the server answers with the current value.
- **Notify.** The client says once "tell me about changes"; from then on the server sends every new value by
  itself. Technically the client switches this on by writing to a small companion value of the
  characteristic, its *client configuration descriptor*.

The reader uses both: it subscribes to notifications and then reads once, so it has the current state at
once and does not have to wait for the next change.

The 16 bytes hold a version number, a few flags (playing, a seek happened, the mark style), a number for
the book, a number for the audio file, the position in milliseconds, the speed and a running counter. A
complete example, taken from the tests:

```
01 01 f3 c9 09 52 b1 29 40 e2 01 00 e2 04 07 00
│  │  └────┬────┘ └─┬─┘ └────┬────┘ └─┬─┘ └─┬─┘
│  │   book id    audio   position   speed  counter
│  │  0x5209C9F3  file    123456 ms  1.25×    7
│  │              0x29B1
│  └ flags: playing
└ protocol version 1
```

All 16 bytes fit into a single BLE packet, so nothing has to be split or put together again.

## How they find each other

**The phone advertises.** While following is on in the app, the phone sends about four advertisements a
second. Each one contains the service UUID and says that the phone accepts connections. It does not contain
the name of the phone. The transmit power is set to low; the two devices are expected to lie next to each
other.

**The reader scans.** While follow mode is on and no phone is connected, the reader listens in rounds: one
second of scanning, and if nothing was found, two seconds of rest. During the scanning second its radio
actually listens about a third of the time (30 ms out of every 100 ms). It only listens; it does not ask
advertisers for more information, because everything it needs, the service UUID, is in the advertisement
itself.

With four advertisements a second on one side and a listening third on the other, the reader usually hears
the phone within the first rounds, a few seconds after follow mode is switched on.

**No addresses are remembered.** Android changes the Bluetooth address a phone advertises with regularly,
for privacy. That does not matter here: the reader never stores an address. Every time it needs a phone, it
looks for the service UUID again.

**The first phone wins, unless it plays another book.** The reader connects to the first advertiser of the
service it hears. In a home with two phones that both have following switched on, that may be the wrong
one. The reader sees that by the book id in the first messages. After three seconds of another book it
shows "Phone plays another book", disconnects, and scans again; for the next eight seconds it passes that
phone over, so another phone gets its turn. If no other phone answers, it returns to the first and stays
with it; it tries again at most once a minute. A phone that has no book loaded sends nothing and is not
dropped. Two phones that play the same book cannot be told apart; there, switching following off on one of
them settles it.

## Connecting

Once the reader has heard a phone:

1. **Connect.** The reader opens the connection; it gives up after three seconds and scans again.
2. **Find the service and the characteristic** on the phone.
3. **Subscribe** to notifications of the state characteristic.
4. **Read** the characteristic once.
5. The reader shows "Phone connected". On the phone, the app counts a reader as connected from the moment
   it has subscribed, and sends a fresh state right away.

There is **no pairing**. Pairing is BLE's way of exchanging keys so that a link can be encrypted and a
device recognised later. InkFollowPoint does not need to recognise devices, and what it sends is not
readable text. The price: anyone within radio range with a BLE tool could read the same 16 bytes while
following is on; see [Privacy](#privacy).

## The connection itself

A BLE connection is not a permanent stream. The two devices agree on a rhythm, the *connection interval*,
and meet on the radio once per interval for a moment. In between, both radios sleep.

The reader asks for a slow rhythm, because only a few messages a minute travel on this link:

| Setting | Value | Meaning |
| --- | --- | --- |
| Connection interval | 100 to 200 ms | How often the two meet. A message from the phone waits at most this long. |
| Peripheral latency | 4 | How many meetings in a row may be skipped when there is nothing to say. |
| Supervision timeout | 6 s | After this long without a successful meeting, both sides consider the link lost. |

A notification therefore reaches the reader within about a fifth of a second. That delay, plus the time the
e-ink screen needs, is why the reader chooses the page half a second ahead of the voice.

## What is sent when

The phone sends a new state:

- when something changes: play, pause, a jump, the next audio file, the speed, the mark style
- every five seconds while the book plays, as a heartbeat
- at once when a reader subscribes
- again a second later if Android did not accept a notification (it takes one at a time)

The reader does not need a message for every sentence. It knows the times of all sentences from the book's
time table and has a clock: from the last reported position, it counts forward by itself, multiplied by the
playback speed. The heartbeat corrects the small drift between the two clocks and proves that the phone is
still there.

Messages are *notifications*, which the receiver does not confirm one by one. BLE itself repeats packets
that were not received, as long as the connection stands. If a message is lost anyway, the next heartbeat
brings the reader back in line within five seconds.

## When the link breaks

| What happens | Phone | Reader |
| --- | --- | --- |
| The devices move apart, or one radio is disturbed | notices after the supervision timeout, removes the reader from its count, keeps advertising | notices after the supervision timeout (6 s), closes the connection cleanly, scans again |
| No message for 20 seconds, for whatever reason | | treats playback as paused: the page stands, no turning by its own clock |
| They come back into range | the reader connects again, gets a fresh state | follows again, without a tap |
| No message about the open book for 10 minutes | | switches follow mode off and its Bluetooth with it |
| The audiobook player is closed while playing | sends the last state once more, marked as paused | stays on the sentence |
| "Stop following" in the app | stops advertising, closes the service | sees the link drop, scans again, gives up after 10 minutes |
| Follow mode is switched off on the reader | sees the reader leave | disconnects and shuts its Bluetooth down |

## Sharing the radio

The reader's chip has one radio for everything: Wi-Fi, CrossPoint's Bluetooth page turner, and follow mode.
They cannot be used at the same time, and the Bluetooth software needs about 50 KB of the reader's scarce
memory while it runs. So follow mode treats the radio as something it borrows:

- Bluetooth is started when follow mode is switched on and shut down completely when it ends. Outside
  follow mode it costs no memory and no battery.
- Follow mode refuses to start while the page turner is on, and ends when the page turner is switched on.
- Before the reader sleeps, and before anything that needs Wi-Fi, follow mode ends and the reader waits
  until the radio is free. Closing a BLE connection cleanly can take a few seconds; the reader waits up to
  15 seconds for it.
- If the reader's memory is too full to start Bluetooth safely, follow mode does not start and says
  "Following not possible", instead of risking the page layout running out of memory.

## Privacy

What travels over the air while following is on:

| Sent | Not sent |
| --- | --- |
| a 32-bit number computed from the book title | the title, the author, any text of the book |
| a 16-bit number computed from the audio file name | file names |
| position, speed, playing or paused | your library, your account, your server |
| the chosen mark style | the name of the phone |

The link is not encrypted. Someone nearby with a BLE tool can see that a phone offers the InkFollowPoint
service, and can read the numbers above. From the book number alone a title cannot be read off, but someone
who suspects a certain title can compute its number and compare. If that matters to you, switch following
off where others are within a few metres.

Nothing is sent to the internet by any part of this project. The app does not have the permission.

What someone can do beyond listening, such as pretending to be the phone, is in [security.md](security.md).

## Watching it yourself

A BLE scanner app on a second phone shows the whole thing. Such apps are free in the app stores; they list
advertising devices and let you connect and look at their services.

1. Switch following on in the companion app. Leave the reader's follow mode off for now, so the scanner is
   the only client.
2. In the scanner, look for a device without a name that advertises the service `6e770001-...`.
3. Connect. The service has one characteristic, `6e770002-...`, with the properties *read* and *notify*.
4. Read it: 16 bytes. Before anything has played they are all zero.
5. Switch notifications on and play the audiobook: a new value arrives every five seconds, and at once when
   you pause, jump or change the mark style in the companion app.
6. Decode a value with the table in [protocol.md](protocol.md#state-characteristic-16-bytes-little-endian).
   The numbers are *little endian*: the lowest byte comes first, so the position `40 e2 01 00` is
   0x0001E240, which is 123,456 ms.

The companion app counts the scanner as a reader ("1 reader connected") as soon as it has switched
notifications on. For the app, a reader is whoever subscribes.

> **Media to add [S7], screenshot `media/ble-scanner.png`:** optional. A BLE scanner app showing the
> InkFollowPoint service with its characteristic and a 16-byte value. Take it with the public-domain test
> book playing.

## The numbers in one place

| | Value |
| --- | --- |
| Advertising rate of the phone | about 4 per second, low transmit power |
| Scan round of the reader | 1 s scanning (30 ms of every 100 ms), then 2 s rest if nothing was found |
| Connect timeout | 3 s |
| Connection interval | 100 to 200 ms |
| Peripheral latency | 4 |
| Supervision timeout | 6 s |
| Heartbeat | every 5 s while playing |
| Reader treats playback as paused after | 20 s without a message |
| Reader ends follow mode after | 10 min without a message about its book |
| Longest wait for a clean disconnect | 10 s |
| Memory for Bluetooth on the reader | about 50 KB of heap, only while follow mode is on |
| Size of a message | 16 bytes |

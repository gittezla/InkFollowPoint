# The companion app

The companion app is the bridge between the Storyteller app and the reader. It reads what Storyteller's
player is doing and offers it to the reader over Bluetooth LE. It is a small Android app in
[companion/](../companion/): one screen, one background service, a Quick Settings tile, about 1,300 lines
of Kotlin, no libraries apart from AndroidX (core and Media3).

What the screen shows and how to use it is in [usage.md](usage.md#the-app-screen). This page explains how it
works inside.

> **Media to add [S4] and [S5], screenshots `media/app-following.png` and `media/app-mark.png`:** the two
> halves of the screen, the same pictures as in usage.md.

> **Media to add [S6], screenshot `media/app-notification.png`:** the pulled-down notification shade with
> the app's permanent notification "Sending the audiobook position to the reader" and its three buttons.

## Requirements and permissions

| | |
| --- | --- |
| Android | 12 or newer (API 31); built against API 35 |
| Hardware | Bluetooth LE with advertising |
| `BLUETOOTH_ADVERTISE`, `BLUETOOTH_CONNECT` | To be found by the reader and to answer it. Android shows both as "Nearby devices". |
| `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_CONNECTED_DEVICE` | To keep the Bluetooth service running while the screen is off. |
| `POST_NOTIFICATIONS` | To show the notification of that service. Optional; following works without it. |

The app does not ask for internet, location, storage or notification access, and it does not scan for
Bluetooth devices. Its manifest declares that it wants to see one other app, Storyteller; without that
declaration Android hides other apps and their services from it. The Quick Settings tile needs no
permission of the app's own: its service can only be bound by Android itself.

## The pieces

```
MainActivity ──────(start / stop, buttons)──────┐
FollowTileService ──(start / stop)──────────────┼──► FollowService ──(status)──► screen, tile
the notification's buttons ─────────────────────┘         │
                                                          │  Timing, SleepTimer
                        ┌─────────────────────────────────┼─────────────────────┐
                        ▼                                 ▼                     ▼
               StorytellerWatcher                     Protocol            BleBroadcaster
               Media3 controller                   16-byte message      GATT server, advertising
```

| Class | Job |
| --- | --- |
| `MainActivity` | The screen. Draws the status it gets from the service and forwards taps. No logic of its own. |
| `FollowService` | Foreground service that exists while following is on. Owns the watcher and the broadcaster, decides when a message goes out, builds the notification with its buttons and asks the sleep timer. |
| `FollowTileService` | The Quick Settings tile: starts and stops `FollowService`, shows its state. |
| `StorytellerWatcher` | Connects to Storyteller's player and reports its state. Also sends play, pause and seek commands. |
| `BleBroadcaster` | The Bluetooth side: one GATT service with one characteristic, advertising, notifications. |
| `Protocol` | Builds the 16-byte message, computes book id and track key. Pure functions, unit-tested. |
| `SeekPlan` | Works out where a jump of ±15 seconds lands when it crosses the border of an audio file. Pure function, unit-tested. |
| `Timing` | Moves the position that is sent, so the mark comes earlier or later. Pure functions, unit-tested. |
| `SleepTimer` | Decides when the audiobook has to pause: after a time, or when another audio file begins. No Android inside, unit-tested. |
| `MarkSettings` | Stores the chosen mark style, length and timing in the app's preferences. |
| `Permissions` | The list of permissions the app asks for, for the screen and the tile. |

## Reading Storyteller

Storyteller plays audio through a Media3 `MediaSessionService`. Such a service can be controlled by other
apps, which is how headset buttons, car displays and watches work. The companion app builds a
`MediaController` for Storyteller's playback service (`dev.smoores.Storyteller`,
`expo.modules.readium.PlaybackService`) and from then on sees what any media controller sees:

| The app reads | From |
| --- | --- |
| Book title | The album title of the playing item, or its title if there is no album title |
| Audio file | The media id of the playing item. Storyteller uses the path of the audio file inside the EPUB. |
| Position in that audio file, its duration | The player |
| Playing or paused, speed | The player |
| Whether play, pause and seeking are allowed | The commands the session offers |

This is the only thing the app knows about Storyteller. It needs no account, no server address and no access
to the book files. It also means the app depends on two details of the Storyteller app: the name of its
playback service, and that the media id is the audio file's path. If a Storyteller update changes either,
the app shows "Storyteller is not running" or the reader shows nothing, and the app has to follow.

The watcher listens for player events and passes each one on, with a flag when the event was a seek. If
Storyteller is not running, or its service goes away, the watcher tries again every ten seconds.

Commands go the same way: play and pause, and the jumps. A jump first asks `SeekPlan` where it lands. Inside
the current audio file it is a plain seek. Across a border it is a seek to a position in the neighbouring
file, which the app can only do when the session offers the commands for it; otherwise the jump stops at the
border.

## Talking to the reader

The phone is the Bluetooth LE *peripheral*: it advertises, the reader connects.

- **Service.** One primary service with one characteristic, readable and notifying, plus the standard
  descriptor a client writes to switch notifications on. UUIDs in [protocol.md](protocol.md#roles).
- **Advertising.** The service UUID, connectable, without the device name, at low transmit power, in
  Android's "balanced" mode: about four advertisements a second. With the slowest mode the reader, which
  listens in short slices, needed up to half a minute to find the phone.
- **Readers.** A reader counts as connected once it has switched notifications on. The app keeps the set of
  such readers; "1 reader connected" on the screen is the size of that set.
- **Sending.** A message is stored as the value of the characteristic (for readers that read) and sent as a
  notification to every subscribed reader. Android accepts one notification at a time per device; if it
  refuses one, the service sends the state again a second later.
- **A new reader.** When a reader subscribes, the service sends a fresh state at once, so the reader does
  not start from an old value.

There is no pairing and no encryption. What that means for privacy, and the whole link explained step by
step, is in [bluetooth.md](bluetooth.md).

## When a message goes out

`FollowService` runs a one-second timer and also wakes on every player event. Each time it compares the
current state with the last one sent and sends when:

- something changed: playing or paused, the book, the audio file, the speed, a seek, the mark style or length
- the listener moved the timing slider
- a reader has just subscribed
- the last notification was refused
- the book is playing and the last message is five seconds old (the heartbeat)

The position itself is not a reason to send. While a book plays, the position changes all the time; the
reader advances it with its own clock and the heartbeat corrects it.

One case needs care. If Storyteller disappears while it was playing (closed, crashed, stopped by the
system), no player event says "paused". The service notices that the player is gone and sends the last state
once more with "playing" cleared. Without that the reader would turn pages on its own clock until its own
safety net, 20 seconds without a heartbeat, caught it.

Every message carries a running number. The message layout is in
[protocol.md](protocol.md#state-characteristic-16-bytes-little-endian).

## Timing

The reader marks the sentence that belongs to the position it is told. To move the mark, the app therefore
tells it another position: with the slider at "0.3 s later" it sends the player's position minus 300 ms,
with "0.3 s earlier" plus 300 ms, never less than zero. Nothing else changes; the message has the same 16
bytes, and a reader cannot tell a shifted position from a real one. That is why this setting needs no new
protocol version and works with every firmware build.

The range is two seconds each way in steps of 100 ms. The value is stored on the phone with the mark
settings. The position the app shows on its own screen is always the player's real position.

The firmware has a fixed lead of its own, half a second, for the way of the message and the slow screen.
The slider comes on top of that.

## Buttons in the notification and the tile

The notification of the foreground service carries up to three actions. Each is a `PendingIntent` that
delivers an intent with an action name to `FollowService` itself: back 15 seconds, play or pause, stop
following. The service handles them in `onStartCommand`; the first two go to Storyteller through the
watcher, the third ends the service. The intents are explicit and the service is not exported, so no other
app can send them. The notification is posted again only when something it shows has changed: a book
loaded or not, playing or paused, the sleep timer's text.

`FollowTileService` is a `TileService`. While the Quick Settings are open it listens to the service's status
and shows "Off", "On" or "Reader connected". A tap stops the service or starts it. Starting needs the
Bluetooth permission, which only a screen can ask for, and Android may refuse to start a foreground service
from where the tile runs; in both cases the tile opens the app instead of failing silently.

## The sleep timer

`SleepTimer` knows two ways to end the evening. By time: a deadline on the clock that keeps running while
the phone sleeps. By audio file: it remembers the media id of the file that is playing and fires when the
player reports another one. The service asks the timer once a second and on every player event, so the
pause comes within a moment of the new file's start; continuing later starts that file from its beginning.

A jump by the listener must not count as "the file ended". The watcher marks events that were seeks, and the
service then tells the timer that the file to wait for is the one the listener is in now.

When the timer fires and the book is playing, the service sends pause to Storyteller. The pause comes back
as a player event and reaches the reader like any other pause. The timer does not stop following.

## Book id and track key

The reader identifies the book and the audio file by two checksums, and the app must compute them exactly
as the converter did:

- **Book id**: the title, Unicode-normalised (NFC), in lower case, reduced to letters and digits, as UTF-8,
  CRC-32.
- **Track key**: the media id without query and fragment, percent-decoded, reduced to the part after the
  last `/`, as UTF-8, CRC-16/CCITT-FALSE.

`ProtocolTest` checks both against the values in [protocol.md](protocol.md#check-values), the same values
the converter's and the firmware's tests use. `SeekPlanTest`, `TimingTest` and `SleepTimerTest` cover the
other three pieces of logic that need no phone.

## The service's life

- It starts when the user taps "Start following" in the app or the Quick Settings tile and the Bluetooth
  permission is granted, as a foreground service of type `connectedDevice`, with its notification.
- It ends when the user taps "Stop following" in the app or in the notification, or the tile. It is not
  restarted by Android after being killed (`START_NOT_STICKY`), because Android may refuse to start a
  foreground service from the background.
- It does not start at boot.
- Screen, tile and service talk through a status object and listeners inside the process. The only
  exported components are the screen and the tile's service, which Android alone may bind.

## Building

```sh
gradle -p companion testDebugUnitTest lintDebug assembleDebug
# APK: companion/app/build/outputs/apk/debug/app-debug.apk
```

JDK 17 and Gradle 8.11. Lint errors fail the build. The link "Source code on GitHub" at the bottom of the
screen appears only when the build is given the address in the environment variable `IFP_PROJECT_URL`; CI
sets it to the repository it builds from. More in [development.md](development.md#companion-app).

## Limits

- Android only.
- Storyteller only. Another player would need its own watcher and a book whose audio files have the names
  the time table knows.
- The app relies on Storyteller's media session as described above.
- The sleep timer knows audio files, not chapters. Where a book has one audio file for several chapters, or
  several for one, "the end of this audio file" is not the end of the chapter.
- The notification has three buttons, because that is what Android shows.
- Phones that stop background services aggressively can stop following; see
  [troubleshooting.md](troubleshooting.md#the-app-does-not-start-following).

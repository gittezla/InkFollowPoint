# Pictures and videos for the documentation

The documentation has marked places that still need a picture or a video. This page is the numbered shot
list: what to record, how, and where each file goes.

Every recording has a number: **V1 to V5** are videos, **P1 to P11** are photos of the reader, **S1 to S8**
are screenshots from the phone. V1 is the presentation video at the top of the main page; the other videos
follow in the order in which they appear there. Photos and screenshots are numbered in the order in which
they are easiest to make.
A marked place in a document names the number it waits for:

> **Media to add [S4], screenshot `media/app-following.png`:** what the picture should show.

To find all open places: `git grep -n "Media to add"`.

## From a recording to the documentation

1. Record in the order of [a recording session](#the-order-of-a-recording-session) below.
2. Name each raw file by its number and nothing else: `V1.mp4`, `V2.mp4`, `P1.jpg`, `P4.jpg`, `S1.png`. A
   second attempt replaces the first; a recording that is left out simply leaves its number empty.
3. Keep the raw files **outside** this repository until they have been looked at (see the rules below).
4. Each checked file is converted if needed (videos to GIF), saved in this folder under the file name from
   the list, and every marked place with its number is replaced by the picture:

   ```markdown
   ![The companion app while it follows](media/app-following.png)
   ```

   In the top-level README the path is `docs/media/...`, in the documents inside `docs/` it is `media/...`.
   Narrow pictures next to each other (phone screenshots, the mark styles) work with HTML:
   `<img src="media/app-following.png" width="300">`.
5. Tick the number off in the list at the end of this page.

## Rules for every recording

**Use a public-domain book.** The screen of the reader shows the text of the book, the app shows its title,
and a video carries the voice of the narrator. Use a book whose text and recording are free, for example a
Project Gutenberg text with its LibriVox recording. The project's test book is *The Strange Case of Dr.
Jekyll and Mr. Hyde*. Name book and recording in the caption.

**Show nothing private.** Before a file goes into this folder, look at it at full size:

- the status bar of the phone: no notifications of other apps ("Do not disturb" plus a cleared notification
  shade helps)
- the Storyteller app: no server address, no account name, no other books of your library
- the room: nothing personal in the background, no reflections of people in the phone screen
- the computer: no paths with your user name in a terminal

The privacy check of this repository reads text, not pictures. Nobody checks a picture but you.

**Make e-ink look like e-ink.**

- Even, soft light from the side; no flash, no lamp reflected in the screen. Daylight by a window is best.
- Camera square to the screen, close enough that the text is readable. For details, closer still.
- Put the reader on a plain, matt surface. A tripod or a stack of books for the camera; nothing handheld.
- Keep the same paragraph, font and font size in all pictures that are meant to be compared.
- E-ink changes in steps. Do not speed videos up; cut instead.

**Formats.**

| Kind | Raw file | In the repository |
| --- | --- | --- |
| Videos | MP4, 1080p, with sound | GIF, 800 px wide, 10 to 15 frames a second, under 10 MB each |
| Photos of the reader | JPEG as the camera saves it | JPEG, long edge about 2000 px, under 500 KB |
| Screenshots of the app | PNG as the phone saves it | the same PNG without its Exif block (Android writes the time, the build number of the phone and an image id into it) |

A GIF has no sound, but it plays by itself inside a document on GitHub, which a video file in the repository
does not. For a project about listening, the version with sound matters too: keep the MP4 files. Where they
are published is decided when the repository becomes public.

## Videos

| No. | Raw file | File in this folder | Used in | Length |
| --- | --- | --- | --- | --- |
| V1 | `V1.mp4` | `demo-follow.gif`, and `demo-follow.mp4` with sound | README (top), usage, firmware | 20 to 30 s |
| V2 | `V2.mp4` | `demo-firmware-update.gif` | README, setup | about 30 s |
| V3 | `V3.mp4` | `demo-start.gif` | README, setup, bluetooth | about 40 s |
| V4 | `V4.mp4` | `demo-mark-styles.gif` | README, usage | about 30 s |
| V5 | `V5.mp4` | `demo-jump.gif` | README, firmware | 15 to 20 s |

**V1, the presentation: the reader follows.** The most important recording; it is the first thing on the
project page and introduces the project.

- Picture: landscape. The reader fills most of the frame, the phone lies next to it with the companion app
  or Storyteller visible.
- Before recording: follow mode on and connected, mark style "Line under the text", whole sentence, a page
  with text only, the voice about four sentences before the end of the page.
- Record: the mark moves through the last sentences of the page, the page turns by itself, the mark appears
  on the first sentence of the new page and moves on twice.
- With sound, so that one hears the sentence that is marked.

**V2, installing the firmware.**

- Picture: the reader alone, filling the frame.
- Record: Settings, General, "SD Card Firmware Update"; the list with the two firmware files; choosing the
  InkFollowPoint file; the question; the progress; the restart; at the end the reader menu of a book with
  the entry "Follow Audiobook".
- Only possible at the moment of a firmware update. Cut the writing phase down to a few seconds.

**V3, the first start.** Shows that it takes three taps.

- Picture: phone and reader side by side, both readable.
- Start state: companion app open with following off; Storyteller with the book loaded and paused; the
  reader in the book, follow mode off.
- Record in one take: tap "Start following" in the app; switch to Storyteller and press play; switch back to
  the companion app (the first two steps are ticked); on the reader open the menu, choose "Follow
  Audiobook"; the notes "Waiting for the phone" and "Phone connected" appear; the reader jumps to the page
  and marks the sentence; in the app the third step gets its tick.
- Cut out waiting time, but do not hide that the connection takes a few seconds.

**V4, the mark styles.**

- Picture: as V3. The app scrolled to "Mark on the reader".
- Record: with the book playing, tap the styles in the order of the app: line, frame, gray background, bar
  in the margin, none. Wait after each tap until the reader has changed (about a second) and stay on it for
  one sentence. Then switch the length to "About six words" and show the short mark move through one long
  sentence.

**V5, a jump.**

- Picture: as V3, the companion app with its buttons visible.
- Record: tap "+15 s" two or three times, the reader follows to a later page. Then pick another chapter in
  Storyteller; the reader shows the new chapter. Let the chapter change take as long as it takes.

## Photos of the reader

| No. | Raw file | File in this folder | Used in | What it shows |
| --- | --- | --- | --- | --- |
| P1 | `P1.jpg` | `reader-sd-update.jpg` | setup | The screen "SD Card Firmware Update" with both firmware files in the list: the InkFollowPoint file and the official CrossPoint file. Taken together with V2. |
| P2 | `P2.jpg` | `reader-menu.jpg` | README, setup | The reader menu of a converted book with the entry "Follow Audiobook" visible, if possible selected. |
| P3 | `P3.jpg` | `reader-notes.jpg` | README, usage | A page with the note "Phone connected" or "Waiting for the phone" on it. The notes disappear after a few seconds; filming and taking a frame from the video is easier than a photo. |
| P4 | `P4.jpg` | `mark-underline.jpg` | usage, README | Mark style "Line under the text", close-up. |
| P5 | `P5.jpg` | `mark-frame.jpg` | usage, README | Mark style "Frame", close-up. |
| P6 | `P6.jpg` | `mark-gray.jpg` | usage, README | Mark style "Gray background", close-up. |
| P7 | `P7.jpg` | `mark-bar.jpg` | usage, README | Mark style "Bar in the margin", close-up. |
| P8 | `P8.jpg` | `mark-short.jpg` | README, usage | Length "About six words": a long sentence with only a part in its middle marked. Pause the audiobook in the middle of a long sentence. |
| P9 | `P9.jpg` | `mark-gray-closeup.jpg` | firmware | A macro shot of the gray background, close enough to see whether it is a dot pattern or the screen's own gray. The real gray needs the firmware build that draws it and text anti-aliasing switched on. |
| P10 | `P10.jpg` | `gray-ghosting.jpg` | troubleshooting, firmware | Optional. Close-up of the gray background as a dot pattern with white letter shapes of the previous page showing through. Only possible with a firmware build that still uses the dot pattern, or with text anti-aliasing off. |
| P11 | `P11.jpg` | `setup-overview.jpg` | architecture | Optional. Phone, reader and the computer in one picture, in the order of the diagram: where the book comes from, what plays it, what follows. |

P4 to P7 belong together: pause the audiobook on one sentence and only change the style in the app between
the four pictures, without moving camera or reader. A sentence of two or three lines in the middle of a
paragraph shows the styles best. The picture `mark-styles.jpg` in the README is put together from these
four; it is not a recording of its own.

## Screenshots of the companion app

Take them on the phone (power and volume down together). The app follows the light or dark mode of the
phone; take all screenshots in the same mode. S2 is in dark mode, so the others should be too.

| No. | Raw file | File in this folder | Used in | State of the app |
| --- | --- | --- | --- | --- |
| S1 | `S1.png` | `app-permission.png` | setup | Android's permission question for "Nearby devices" over the app. It only appears at the first "Start following"; to see it again, clear the app's permissions in the phone's settings or reinstall the app. |
| S2 | `S2.png` | `app-off.png` | README, setup | Just opened, following off: chip "Off", "Following is off", "Not searching", no step ticked. |
| S3 | `S3.png` | `app-waiting.png` | troubleshooting | Following on, book playing, no reader: Reader card "Waiting for the reader", the third step open. |
| S4 | `S4.png` | `app-following.png` | README, setup, usage, companion app | Everything running, scrolled to the top: chip "Active"; Audiobook card "Playing" with book, audio file, position, speed, the three buttons and the sleep timer button; Reader card "1 reader connected" with last message, messages sent and book id. |
| S5 | `S5.png` | `app-mark.png` | README, usage, companion app | The same state, scrolled down: the card "Mark on the reader" with the five styles, the two lengths and the timing slider, and the card "How it works" with all three steps ticked. Leave the slider in the middle. |
| S6 | `S6.png` | `app-notification.png` | README, usage, companion app | The notification shade pulled down with the notification "Sending the audiobook position to the reader" and its three buttons (−15 s, Pause, Stop following). A book must be playing, or two of the buttons are missing. Clear all other notifications first. |
| S7 | `S7.png` | `ble-scanner.png` | bluetooth | Optional. A BLE scanner app on a second phone, connected to the companion app: the InkFollowPoint service with its characteristic and a 16-byte value. |
| S8 | `S8.png` | `app-tile.png` | usage | The Quick Settings pulled fully down with the tile "Follow audiobook" switched on, subtitle "Reader connected". Other tiles show what the phone is connected to (Wi-Fi name, Bluetooth devices): crop the picture to the tile and its neighbours, or check each tile's text. |

## The order of a recording session

Photos and screenshots already follow this order; the videos are numbered as they appear on the main
page. All of it fits into one sitting of about an hour:

1. **At a firmware update:** V2 and P1.
2. **App freshly installed:** S1, then S2.
3. **Following on, book playing, reader not yet following:** S3.
4. **First start:** V3. Afterwards everything is connected.
5. **Connected and playing:** S4, S5, S6, S8, P2, P3, then V1.
6. **Paused on a good sentence:** P4, P5, P6, P7, then P8 and P9.
7. **Playing again:** V4, V5.
8. **If wanted:** P10, P11, S7.

## Open list

- [x] V1 `demo-follow.gif` and `demo-follow.mp4` (28 s, portrait, cropped to the two devices; mark style "Frame",
  about six words; two page turns; the GIF is 600 pixels wide at 6 frames a second, the MP4 carries the sound
  and no metadata of the phone)
- [ ] V2 `demo-firmware-update.gif`
- [ ] V3 `demo-start.gif`
- [ ] V4 `demo-mark-styles.gif`
- [ ] V5 `demo-jump.gif`
- [ ] P1 `reader-sd-update.jpg`
- [ ] P2 `reader-menu.jpg`
- [ ] P3 `reader-notes.jpg`
- [ ] P4 `mark-underline.jpg`
- [ ] P5 `mark-frame.jpg`
- [ ] P6 `mark-gray.jpg`
- [ ] P7 `mark-bar.jpg`
- [ ] `mark-styles.jpg`, put together from P4 to P7
- [ ] P8 `mark-short.jpg`
- [ ] P9 `mark-gray-closeup.jpg`
- [ ] P10 `gray-ghosting.jpg` (optional)
- [ ] P11 `setup-overview.jpg` (optional)
- [ ] S1 `app-permission.png`
- [x] S2 `app-off.png` (dark mode, 1080 x 2410, the phone's Exif block removed)
- [ ] S3 `app-waiting.png`
- [ ] S4 `app-following.png`
- [ ] S5 `app-mark.png`
- [ ] S6 `app-notification.png`
- [ ] S7 `ble-scanner.png` (optional)
- [ ] S8 `app-tile.png`

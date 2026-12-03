# Pictures and videos for the documentation

The documentation has marked places that still need a picture or a video. This page is the shot list: what
to record, how, and where each file goes. Every marked place in the documents looks like this and names one
of the ids below:

> **Media to add [S2], screenshot `media/app-following.png`:** what the picture should show.

To find all open places: `git grep -n "Media to add"`.

## How to add a file

1. Record it as described below and save it in this folder under the file name from the list.
2. In every document that names the id, replace the whole marked block with the picture and a caption:

   ```markdown
   ![The companion app while it follows](media/app-following.png)
   ```

   In the top-level README the path is `docs/media/...`, in the documents inside `docs/` it is `media/...`.
   Several narrow pictures next to each other (phone screenshots, the mark styles) work with a small table
   or with HTML: `<img src="media/app-following.png" width="300">`.
3. Tick the entry off in the list at the end of this page.

## Rules for every recording

**Use a public-domain book.** The screen of the reader shows the text of the book, the app shows its title,
and a video carries the voice of the narrator. Use a book whose text and recording are free, for example a
Project Gutenberg text with its LibriVox recording. The project's test book is *The Strange Case of Dr.
Jekyll and Mr. Hyde*. Name book and recording in the caption.

**Show nothing private.** Before a file goes into this folder, look at it at full size:

- the status bar of the phone: no notifications of other apps, no carrier or network names worth hiding
  (Android's demo mode, or "Do not disturb" plus a cleared notification shade, helps)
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

| Kind | Format | Size |
| --- | --- | --- |
| Screenshots of the app | PNG, as the phone saves them | full resolution; they are scaled in the document |
| Photos of the reader | JPEG | long edge about 2000 px, under 500 KB |
| Videos shown inside the documents | GIF, 800 px wide, 10 to 15 frames a second, no sound | under 10 MB each |
| The same videos with sound | MP4, 1080p | keep them outside the repository for now; where they are published is decided when the repository becomes public |

A GIF has no sound, but it plays by itself inside a document on GitHub, which a video file in the repository
does not. For a project about listening, the version with sound matters too: keep it.

## Videos

| Id | File | Used in | Length |
| --- | --- | --- | --- |
| V1 | `demo-follow.gif` | README (top), usage, firmware | 20 to 30 s |
| V2 | `demo-start.gif` | README (quick start), setup | about 40 s |
| V3 | `demo-mark-styles.gif` | usage | about 30 s |
| V4 | `demo-jump.gif` | firmware | 15 to 20 s |
| V5 | `demo-firmware-update.gif` | setup | about 30 s |

**V1, the reader follows.** The most important recording; it is the first thing on the project page.

- Picture: the reader fills most of the frame, the phone lies next to it with the companion app or
  Storyteller visible. Landscape.
- Before recording: follow mode on and connected, mark style "Line under the text" or "Gray background"
  (whichever looks better on camera), whole sentence, a page with text only, the voice about four sentences
  before the end of the page.
- Record: the mark moves through the last sentences of the page, the page turns by itself, the mark appears
  on the first sentence of the new page and moves on twice.
- With sound in the MP4, so that one hears the sentence that is marked.

**V2, the first start.** Shows that it takes three taps.

- Picture: phone and reader side by side, both readable.
- Start state: companion app open with following off; Storyteller with the book loaded and paused; the
  reader in the book, follow mode off.
- Record in one take: tap "Start following" in the app; switch to Storyteller and press play; switch back to
  the companion app (the first two steps are ticked); on the reader open the menu, choose "Follow
  Audiobook"; the notes "Waiting for the phone" and "Phone connected" appear; the reader jumps to the page
  and marks the sentence; in the app the third step gets its tick.
- Cut out waiting time, but do not hide that the connection takes a few seconds.

**V3, the mark styles.**

- Picture: as V2. The app scrolled to "Mark on the reader".
- Record: with the book playing, tap the styles in the order of the app: line, frame, gray background, bar
  in the margin, none. Wait after each tap until the reader has changed (about a second) and stay on it for
  one sentence. Then switch the length to "About six words" and show the short mark move through one long
  sentence.

**V4, a jump.**

- Picture: as V2, the companion app with its buttons visible.
- Record: tap "+15 s" two or three times, the reader follows to a later page. Then pick another chapter in
  Storyteller; the reader shows the new chapter. Let the chapter change take as long as it takes.

**V5, installing the firmware.**

- Picture: the reader alone, filling the frame.
- Record: Settings, General, "SD Card Firmware Update"; the list with the two firmware files; choosing the
  InkFollowPoint file; the question; the progress; the restart; at the end the reader menu of a book with
  the entry "Follow Audiobook".
- Cut the writing phase down to a few seconds.

## Photos of the reader

| Id | File | Used in | What it shows |
| --- | --- | --- | --- |
| P1 | `mark-styles.jpg` | README | The four mark styles side by side in one picture: line, frame, gray background, bar in the margin. Made from the four close-ups of P2. |
| P2 | `mark-underline.jpg`, `mark-frame.jpg`, `mark-gray.jpg`, `mark-bar.jpg` | usage | One close-up per style. Always the same paragraph with the same sentence marked: pause the audiobook on that sentence and only change the style in the app between the pictures. A sentence of two or three lines in the middle of a paragraph shows the styles best. |
| P3 | `reader-menu.jpg` | setup | The reader menu of a converted book with the entry "Follow Audiobook" visible, if possible selected. |
| P4 | `mark-short.jpg` | usage | Length "About six words": a long sentence with only a part in its middle marked. Pause the audiobook in the middle of a long sentence. |
| P5 | `reader-sd-update.jpg` | setup | The screen "SD Card Firmware Update" with both firmware files in the list: the InkFollowPoint file and the official CrossPoint file. |
| P6 | `reader-notes.jpg` | usage | A page with the note "Phone connected" or "Waiting for the phone" on it. The notes disappear after a few seconds; filming and taking a frame from the video is easier than a photo. |
| P7 | `gray-ghosting.jpg` | troubleshooting, firmware | Optional. Close-up of the gray background as a dot pattern with white letter shapes of the previous page showing through. Only possible with a firmware build that still uses the dot pattern, or with text anti-aliasing off. |
| P8 | `setup-overview.jpg` | architecture | Optional. Phone, reader and the computer in one picture, in the order of the diagram: where the book comes from, what plays it, what follows. |
| P9 | `mark-gray-closeup.jpg` | firmware | A macro shot of the gray background, close enough to see whether it is a dot pattern or the screen's own gray. Best as a pair: dot pattern left, real gray right. The real gray needs the firmware build that draws it and text anti-aliasing switched on. |

## Screenshots of the companion app

Take them on the phone (power and volume down together). The app follows the light or dark mode of the
phone; take all screenshots in the same mode, light mode prints better.

| Id | File | Used in | State of the app |
| --- | --- | --- | --- |
| S1 | `app-off.png` | setup | Just opened, following off: chip "Off", "Following is off", "Not searching", no step ticked. |
| S2 | `app-following.png` | README, setup, usage, companion app | Everything running, scrolled to the top: chip "Active"; Audiobook card "Playing" with book, audio file, position, speed and the three buttons; Reader card "1 reader connected" with last message, messages sent and book id. |
| S3 | `app-mark.png` | usage, companion app | The same state, scrolled down: the card "Mark on the reader" with the five styles and two lengths, and the card "How it works" with all three steps ticked. |
| S4 | `app-permission.png` | setup | Android's permission question for "Nearby devices" over the app. It only appears at the first "Start following"; to see it again, clear the app's permissions in the phone's settings or reinstall the app. |
| S5 | `app-waiting.png` | troubleshooting | Following on, book playing, no reader: Reader card "Waiting for the reader", the third step open. |
| S6 | `app-notification.png` | companion app | The notification shade pulled down with the notification "Sending the audiobook position to the reader". Clear all other notifications first. |

## A recording session in a sensible order

Everything above can be recorded in one sitting of about an hour if the states are visited in this order:

1. **Before installing anything on the reader:** V5 and P5 (they need the moment of the firmware update;
   they can be repeated at any later update).
2. **App freshly installed:** S4, then S1.
3. **Following on, nothing else:** S5 (book playing, reader not yet following).
4. **First start:** V2. Afterwards everything is connected.
5. **Connected and playing:** S2, S3, S6, P3, P6, then V1.
6. **Paused on a good sentence:** P2 (four pictures), P4, P9; build P1 from P2.
7. **Playing again:** V3, V4.
8. **If wanted:** P7, P8.

## Open list

- [ ] V1 `demo-follow.gif`
- [ ] V2 `demo-start.gif`
- [ ] V3 `demo-mark-styles.gif`
- [ ] V4 `demo-jump.gif`
- [ ] V5 `demo-firmware-update.gif`
- [ ] P1 `mark-styles.jpg`
- [ ] P2 `mark-underline.jpg`, `mark-frame.jpg`, `mark-gray.jpg`, `mark-bar.jpg`
- [ ] P3 `reader-menu.jpg`
- [ ] P4 `mark-short.jpg`
- [ ] P5 `reader-sd-update.jpg`
- [ ] P6 `reader-notes.jpg`
- [ ] P7 `gray-ghosting.jpg` (optional)
- [ ] P8 `setup-overview.jpg` (optional)
- [ ] P9 `mark-gray-closeup.jpg`
- [ ] S1 `app-off.png`
- [ ] S2 `app-following.png`
- [ ] S3 `app-mark.png`
- [ ] S4 `app-permission.png`
- [ ] S5 `app-waiting.png`
- [ ] S6 `app-notification.png`

# Troubleshooting

Start with the companion app: its screen shows the whole chain. The card "How it works" ticks three steps,
and the first one without a tick is where to look.

| Step without a tick | Look at |
| --- | --- |
| Start following in this app | [The app does not start following](#the-app-does-not-start-following) |
| Play the audiobook in Storyteller | [The app does not see the audiobook](#the-app-does-not-see-the-audiobook) |
| On the reader: open the book, then choose "Follow Audiobook" | [The reader does not connect](#the-reader-does-not-connect) |

If all three are ticked and the reader still does not follow, see
[Connected, but nothing moves](#connected-but-nothing-moves).

> **Media to add [S3], screenshot `media/app-waiting.png`:** the app with following on and no reader:
> Reader card "Waiting for the reader", third step not ticked. Shows what "look at the first open step" means.

## On the phone

### The app does not start following

- **Nothing happens after "Start following".** The Bluetooth permission is missing. Android calls it "Nearby
  devices". Open the phone's settings for the app, Permissions, and allow it. If you denied it twice, Android
  no longer asks by itself.
- **"Bluetooth is off or not available".** Switch Bluetooth on, then tap "Stop following" and "Start
  following".
- **Following stops by itself after a while.** Some phones stop background apps to save battery. Exclude
  InkFollowPoint from battery optimisation in the phone's settings.

### The app does not see the audiobook

- **"Storyteller is not running".** Open Storyteller. The app looks for it every ten seconds, so give it a
  moment. The app only works with the Storyteller app, not with other players.
- **"No audiobook loaded in Storyteller".** Start a book in Storyteller's player.
- **The position does not move.** The book is paused in Storyteller.
- **The buttons −15 s and +15 s are gray.** Storyteller's player does not offer seeking right now, usually
  because nothing is loaded yet.

### The new APK does not install

Android only updates an app with a file signed by the same key. Builds from this project's CI share one
key; a build you made yourself has another. Uninstall the app, then install the new file. You lose nothing
but your choice of mark.

## On the reader

### "Follow Audiobook" is not in the menu

- The open book has no time table. Open the file whose name ends in `(follow).epub`, the one the converter
  wrote, not the original ebook.
- The reader runs plain CrossPoint. Check the firmware version in the reader's settings: InkFollowPoint
  builds carry `ifp` in the version.

### "Turn off the page turner first"

CrossPoint's Bluetooth page turner and follow mode use the same radio. Switch "Bluetooth Page Turner" off
(reader menu or Settings), wait a few seconds, then choose "Follow Audiobook" again. Switching the page
turner on while following ends follow mode.

### "Following not possible"

- **Right after switching follow mode off and on again:** the reader is still closing the last Bluetooth
  session, which can take up to ten seconds. Wait and try again.
- **Every time, with this book only:** the time table cannot be read. Convert the book again with the current
  converter and copy it to the reader again. Readers refuse time tables of another format version.
- **Every time, with every book:** the reader has too little free memory to start Bluetooth. Close the book,
  open it again and try once more; if that does not help, restart the reader.

### The reader does not connect

The reader shows "Waiting for the phone" and stays there.

- In the app, the Reader card must say "Waiting for the reader". If it says anything else, see
  [On the phone](#on-the-phone).
- Bring the devices close together for the first try. The phone sends with low power on purpose.
- Stop and start following in the app, then choose "Follow Audiobook" on the reader twice (off, on).
- If two phones nearby run the companion app, the reader may take the wrong one first. It notices by the
  book, lets go after three seconds and looks for another phone; give it about ten seconds. If both phones
  play the same book, stop following on the one you do not listen to.

### "Phone plays another book"

The reader compares the book id of its book with the one the phone sends. Both are computed from the title.

- The phone really plays another book. Play the right one, or open the right one on the reader. If another
  phone nearby plays the right book, the reader finds it by itself: it drops a phone with another book after
  three seconds and comes back to it at most once a minute.
- The titles differ, for example because the ebook was edited after converting. The app shows its book id
  on the Reader card; the converter shows the book's:

  ```sh
  python -m inkfollowpoint_convert info "My Book (follow).epub"
  ```

  If the two differ, convert the file that Storyteller plays and copy it to the reader again.

### Connected, but nothing moves

- The audiobook is paused. The reader stays on the sentence where the voice stopped.
- The voice is in a part that has no text in the book: opening music, the narrator's introduction, credits.
  The reader starts with the first sentence that has a time.
- The page has a picture. Such pages get no mark; the page still turns.
- The mark style is "None, only turn pages".
- The audio files on the phone are not the ones the book was converted from. The reader recognises an audio
  file by its name. Convert the readaloud EPUB the phone plays; to check a position by hand:

  ```sh
  python -m inkfollowpoint_convert lookup "My Book (follow).epub" --track 00003-00001.mp3 --time 754.2
  ```

  The audio file name and the position are on the Audiobook card of the app.

### The mark is on the wrong sentence

- **By a sentence or two, in some places only.** That is the alignment Storyteller computed. The converter
  warns about suspicious places when it converts; see [converter.md](converter.md#warnings). Aligning the
  book again in Storyteller, perhaps with a better transcription model, and converting again can help.
- **By a few words, with the short mark.** The short mark is an estimate; see
  [usage.md](usage.md#mark-styles).
- **Always late or always early by the same amount.** Please report it with the book and the device; the
  half second the reader runs ahead is a fixed value so far.
- **Wrong after Storyteller aligned the book again.** Convert and copy the book again.

### The page turns too early or too late

The reader turns when the voice, by its estimate, reaches the first words of the next page. In a long
sentence that is read unevenly the estimate can be off by a second or two.

### White letter shapes in the gray background

Letters of the previous page show through the dot pattern as white shapes. Set "Refresh Frequency" on the
reader to 1 page, or choose another mark style. On the X4 Pro with "Text Anti-Aliasing" switched on, newer
firmware builds draw the gray as the screen's own gray instead of dots. A first test on a device was not
convincing: letters of the previous page show through this gray too. For now the gray background is the weakest of the styles; the
line, the frame and the bar do not have the problem.

> **Media to add [P10], photo `media/gray-ghosting.jpg`:** a close-up of the white letter shapes in the dot
> pattern, so readers recognise the effect. Optional.

### Follow mode switched itself off

That is intended in three cases: ten minutes without a message from the phone about this book; the reader
went to sleep; the Bluetooth page turner was switched on. Choose "Follow Audiobook" again.

### The reader does not sleep

While the book plays, and for two minutes after the last message from the phone, the reader stays awake so it
does not fall asleep under you. Stop following in the app or switch follow mode off on the reader.

### After the firmware update the reader misbehaves

Install the official CrossPoint firmware file from the SD card, as described in
[setup.md](setup.md#going-back-to-plain-crosspoint). If the problem is gone with CrossPoint and comes back
with InkFollowPoint, it is a fault of this project; please report it.

## Reporting a problem

Useful in a report:

- the reader model and the firmware version shown in its settings
- the version of the companion app (at the bottom of its screen) and of Android
- the Storyteller version
- what the three steps in the app showed, and the note the reader showed
- the output of `inkfollowpoint-convert` for the book, with its warnings
- if the book is in the public domain: which edition and recording, so the case can be reproduced

Leave out titles of private books, server addresses and account names.

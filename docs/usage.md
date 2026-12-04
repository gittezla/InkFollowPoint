# Using it

Everything is set up as in [setup.md](setup.md). This page describes a normal session, the app screen, the
mark styles and how the reader behaves when you pause, jump or put it away.

## A session

1. On the phone, open **InkFollowPoint** and tap **Start following** (it stays on until you stop it or the
   phone restarts).
2. Play the book in **Storyteller**.
3. On the reader, open the book and choose **Follow Audiobook** in the reader menu.

The order does not matter. The reader looks for the phone for as long as follow mode is on, and the phone
waits for the reader for as long as following is on.

To end it, choose "Follow Audiobook" on the reader again, or just stop listening: ten minutes without news
from the phone about this book, and the reader switches follow mode off by itself.

![The reader next to the phone: a frame on the reader follows the words the audiobook speaks, and the page turns by itself](media/demo-follow.gif)

A normal session, 28 seconds, here without sound ([with sound](media/demo-follow.mp4)): the phone on the
right plays the audiobook, the reader on the left marks the spoken words with a frame and turns two pages
by itself. The book is *The Strange Case of Dr. Jekyll and Mr. Hyde* (Project Gutenberg), read by Kristin Hughes
for LibriVox.

## The app screen

The app has one screen. From top to bottom:

> **Media to add [S4], screenshot `media/app-following.png`:** the upper half of the screen while following:
> chip "Active", the Audiobook card with a book playing, the Reader card with "1 reader connected".

> **Media to add [S5], screenshot `media/app-mark.png`:** the lower half: the card "Mark on the reader" with
> the five styles, the two lengths and the timing slider, and the card "How it works" with its three ticks.

**Start following / Stop following.** The main switch. The chip next to the app name says "Active" or "Off".
Off means: no Bluetooth, no watching of Storyteller, no notification.

**Audiobook.** What Storyteller is doing, as the app sees it.

| You see | It means |
| --- | --- |
| Following is off | The main switch is off. |
| Storyteller is not running | The app cannot reach Storyteller's player. Open Storyteller; the app tries again every ten seconds. |
| No audiobook loaded in Storyteller | Storyteller runs but has no book in its player. Start a book there. |
| Playing / Paused | A book is loaded. Below: book title, audio file, position in that file, speed. |

With a book loaded there are three buttons: **−15 s**, **Play** or **Pause**, **+15 s**. They steer
Storyteller's player, like the buttons of a headset would. The jumps also cross from one audio file into the
next or the previous one where Storyteller's player allows it. **Open Storyteller** brings the Storyteller
app to the front.

**Sleep timer**, the button under the three, pauses the audiobook for you:

| Choice | What happens |
| --- | --- |
| In 15, 30, 45 or 60 minutes | The audiobook pauses when the time is up. The button and the notification count the minutes down. |
| At the end of this audio file | The audiobook pauses when the next audio file begins, right at its start. In most books one audio file is one chapter; the player does not say so, which is why the app speaks of audio files. If you jump into another file, the timer waits for the end of that one. |
| Do not pause | Switches the timer off. |

The timer pauses the audiobook and nothing else: following stays on, the mark stays on the sentence where
the voice stopped, and the reader may fall asleep two minutes later on its usual timeout. The timer lives in
the following service, so "Stop following" ends it too.

**Reader.** Whether a reader listens.

| You see | It means |
| --- | --- |
| Not searching | The main switch is off. |
| Starting Bluetooth | The Bluetooth service is being set up. This takes a moment at most. |
| Bluetooth is off or not available | Switch Bluetooth on, then stop and start following. |
| Waiting for the reader | The phone can be found. No reader has connected yet. |
| 1 reader connected | A reader receives the position. |

Below, for the curious and for finding faults: when the last message went out, how many went out, and the
**book id**, the number the reader compares with its own book.

**Mark on the reader.** How the reader shows the spoken text, and its timing; see the next section. A
change shows on the reader at once.

**How it works.** The three steps of a session, ticked as they are fulfilled: following started, audiobook
playing, reader connected.

The colored dots follow one rule: green is good, amber is waiting, gray is off.

## Without opening the app

**The notification.** While following is on, the app shows a permanent notification. It has three buttons:

| Button | What it does |
| --- | --- |
| −15 s | Jumps 15 seconds back in the audiobook. |
| Play / Pause | Starts or pauses Storyteller's player. |
| Stop following | Ends following, exactly like the button in the app. The notification goes with it. |

The first two appear only while a book is loaded in Storyteller. Android shows at most three buttons in a
notification; the jump forward is in the app and in Storyteller's own notification. With a sleep timer
running, the text of the notification says when the audiobook will pause.

> **Media to add [S6], screenshot `media/app-notification.png`:** the notification shade pulled down with
> the app's notification and its three buttons.

**The Quick Settings tile.** The tile "Follow audiobook" switches following on and off from the Quick
Settings, the buttons you get by pulling down from the top of the screen. To add it once: pull the Quick
Settings fully down, tap the pencil, and drag "Follow audiobook" into the active tiles. Under its name the
tile says "Off", "On" or "Reader connected". If the app has not been given the permission "Nearby devices"
yet, or Android does not let the tile start the service, the tile opens the app instead.

> **Media to add [S8], screenshot `media/app-tile.png`:** the Quick Settings with the tile "Follow
> audiobook" switched on.

## Mark styles

| Style | What the reader draws |
| --- | --- |
| Line under the text | A line under every line of the spoken text. The calmest style, and the default. |
| Frame | A frame around the spoken text, one per text line. |
| Gray background | The spoken text on gray, like a text marker. Letters of the previous page can show through the gray; the app says so when you choose it. |
| Bar in the margin | A bar in the left margin next to the lines that hold the spoken text. Nothing is drawn into the text. |
| None, only turn pages | No mark. The reader only turns the pages. |

<img src="media/mark-underline.jpg" width="24%" alt="Mark style: line under the text"> <img src="media/mark-frame.jpg" width="24%" alt="Mark style: frame"> <img src="media/mark-gray.jpg" width="24%" alt="Mark style: gray background"> <img src="media/mark-bar.jpg" width="24%" alt="Mark style: bar in the margin">

Line under the text, frame, gray background, bar in the margin: the same sentence in each style.

![Tapping through the mark styles in the app while the reader changes the mark each time](media/demo-mark-styles.gif)

The styles tapped one after the other while the book plays; the reader changes the mark each time.

**Length.** "Whole sentence" marks the sentence that is being spoken. "About six words" marks only the part
of the sentence the voice is in, and moves through the sentence. That place is an estimate: the book has
times for sentences, not for words, so the reader assumes the sentence is spoken evenly. Inside a long
sentence the short mark can be a few words early or late. Short sentences are always marked whole.

> **Media to add [P8], photo `media/mark-short.jpg`:** a long sentence with the short mark in its middle.

**Timing.** The slider moves the mark up to two seconds earlier or later, in steps of a tenth of a second.
In the middle it changes nothing. If the mark reaches a sentence after the voice does, move it towards
"Earlier"; if it is ahead of the voice, towards "Later". Page turns move by the same amount. The setting is
kept on the phone and applies to every book. It shifts everything evenly; it cannot repair single places
where the book's alignment is off.

Some things are the same for every style:

- The mark moves at most once a second. Very short sentences that follow each other faster share one move.
- A page with a picture on it gets no mark. Repainting such a page takes too long to do for every sentence.
  The page still turns at the right moment.
- The reader shows the page about half a second ahead of the voice, because the message from the phone and
  the e-ink screen both need a moment.

**About the gray background.** On the X4 Pro, with CrossPoint's text anti-aliasing switched on and in light
mode, the gray is the screen's own gray. In every other case (dark mode, anti-aliasing off) it is a fine
pattern of black dots. In the dot pattern, letters of the previous page can sometimes show through as white
shapes, and in a first test they showed through the screen's own gray as well. If that bothers you, set the
reader's "Refresh Frequency" to 1 page, or choose another style: the line, the frame and the bar do not
have the problem. The gray background stays in the app as it is; since 0.5.1 the app shows a note about
this under the styles while the gray background is chosen.

## While you listen

**Pausing.** Pause in Storyteller, in the companion app or on your headset. The mark stays on the sentence
where the voice stopped. Two minutes after the pause the reader may go to sleep on its usual timeout.

**Jumping.** Jump back or forward, pick a chapter in Storyteller, or let Storyteller continue at the place
where you stopped yesterday. The reader goes there. A jump into another chapter takes longer the first time,
because CrossPoint lays the chapter out when it is opened first.

**From one chapter to the next.** Listening straight through, you should not notice that wait: while a
chapter is being read, the reader lays out the first pages of the chapter that follows and keeps them on
the card. It does that once per chapter, in a moment when nothing else is to be drawn; the mark can stand
still for about a second while it happens.

**Speed.** Change it in Storyteller. The reader hears of it and keeps time accordingly.

**Turning pages by hand.** You can look ahead or back. The reader leaves you there until the voice reaches
the next page, then it returns to the voice. If you leave the chapter, it returns almost at once.

**Before the first sentence.** Opening music or an announcement that has no text in the book has no
sentence. The reader waits and starts with the first sentence that has one.

**Sleep.** While the book plays, the reader does not go to sleep by itself. When you send it to sleep, or
when it falls asleep after a pause, follow mode ends. After waking up, choose "Follow Audiobook" again.
Follow mode is never on after a restart, so a reader that is put away does not search for a phone.

**Another book.** If the phone plays a different book than the one open on the reader, the reader shows
"Phone plays another book" once and does nothing. Open the right book, or play the right one.

**Two phones.** If two phones nearby run the companion app, the reader may connect to the wrong one first.
After three seconds of hearing another book it lets go of that phone and looks for another one, passing
the first over for a few seconds. The right phone is usually found within ten seconds, and the reader then
shows "Phone connected". With only one phone around, the reader comes back to it and stays, and tries its
luck again at most once a minute.

**Battery.** The reader's Bluetooth is on only while follow mode is on. The phone sends a few messages a
minute. The e-ink screen is repainted with every sentence, which costs more than reading alone but far less
than a backlit screen.

## Notes on the reader

Follow mode tells you what it does with short notes on the screen.

| Note | Meaning |
| --- | --- |
| Waiting for the phone | Follow mode is on and looks for a phone with the companion app. |
| Phone connected | Found one. From now on the reader follows. |
| Phone plays another book | The phone plays a book other than the one open here. |
| Turn off the page turner first | CrossPoint's Bluetooth page turner is on. Both use the same radio, so only one can run. Switch the page turner off, then choose "Follow Audiobook" again. |
| Following not possible | Bluetooth could not be started, or the book's time table could not be read. See [troubleshooting.md](troubleshooting.md#following-not-possible). |
| Follow audiobook off | Follow mode has ended, by your choice or after ten minutes of silence. |

> **Media to add [P3], photo `media/reader-notes.jpg`:** the reader with the note "Phone connected" (or
> "Waiting for the phone") on a page.

## Things it does not do

- It does not play audio on the reader, and it does not steer the audiobook from the reader.
- It does not write your reading position anywhere but on the reader, where CrossPoint keeps it as always.
- It does not work with players other than Storyteller, or with books Storyteller has not aligned.

# Pictures and videos

The pictures and videos in this folder, where they are used, and the rules for adding new ones.

## What is here

All of them show the project's test book, *The Strange Case of Dr. Jekyll and Mr. Hyde* (text from Project
Gutenberg, read by Kristin Hughes for LibriVox), on an Xteink X4 Pro next to an Android phone.

| File | What it shows | Used in |
| --- | --- | --- |
| `inkfollowpoint.gif` | A tour of the project in 29 seconds, cut from the pictures and videos below, no sound | README (top) |
| `demo-follow.gif` | The reader follows the audiobook over two page turns, mark style "Frame", about six words (28 s, no sound) | README (clip with sound), usage, firmware |
| `demo-follow.mp4` | The same clip with sound | linked under the GIF |
| `demo-start.gif` | The first start: following on in the app, the book playing in Storyteller, "Follow Audiobook" on the reader (41 s; two app switches cut out) | README, setup, bluetooth |
| `demo-mark-styles.gif` | The mark styles tapped one after the other while the book plays (39 s; a notification of another app is covered for five seconds) | usage |
| `demo-jump.gif` | "+15 s" tapped in the app, the reader turns to the new page (21 s) | firmware |
| `mark-underline.jpg`, `mark-frame.jpg`, `mark-gray.jpg`, `mark-bar.jpg` | The four mark styles on the same sentence | usage |
| `mark-styles.jpg` | The upper part of those four, side by side | README |
| `reader-menu.jpg` | The reader menu with "Follow Audiobook" on | README, setup |
| `app-off.png` | The companion app right after the first start, dark mode | README, setup |

The videos are GIFs because a GIF plays by itself inside a document on GitHub; the demos are 600 pixels
wide at six frames a second, the tour is 960 pixels wide at ten, which keeps each under 10 MB.

## Rules for new pictures

**Use a public-domain book.** The screen of the reader shows the text of the book, the app shows its title,
and a video carries the voice of the narrator. Use a book whose text and recording are free, for example a
Project Gutenberg text with its LibriVox recording, and name both in the caption.

**Show nothing private.** Before a file goes into this folder, look at it at full size:

- the phone: no notifications of other apps (switch on "Do not disturb" and clear the notification shade
  first), no wallpaper (the app switcher shows it), no Wi-Fi or Bluetooth names in the Quick Settings
- the Storyteller app: no server address, no account name, no other books of your library
- the room: nothing personal in the background, no reflections of people in the phone screen
- the computer: no paths with your user name in a terminal

The privacy check of this repository reads text, not pictures. Nobody checks a picture but you.

**Remove the metadata.** Phones write the time, the device and sometimes the place into a file. Save photos
and videos without it (for example `ffmpeg -i in.mp4 -map_metadata -1 -c copy out.mp4`), and screenshots
without their Exif block.

**Make e-ink look like e-ink.** Even, soft light from the side, no flash. Camera square to the screen, on a
stand rather than in the hand. Keep the same page, font and size in pictures that are meant to be compared.
E-ink changes in steps, so cut videos instead of speeding them up.

**Sizes.** Photos as JPEG with a long edge of about 1200 to 2000 pixels and under 500 KB; screenshots as PNG
at the phone's size; videos as GIF under 10 MB.

In the documents, a picture is written as `![What it shows](media/file.jpg)`, in the top-level README as
`docs/media/file.jpg`. Narrow pictures such as phone screenshots use HTML with a width:
`<img src="media/app-off.png" width="300" alt="What it shows">`.

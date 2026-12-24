# Setting up InkFollowPoint with an AI agent

This page is written for AI agents that can run commands, such as Claude Code, Codex or GitHub Copilot. If you are a person, open
yours on your computer and paste this sentence.

```
Read https://raw.githubusercontent.com/gittezla/InkFollowPoint/main/docs/setup-with-an-agent.md and set up InkFollowPoint with me.
```

If you would rather do it by hand, follow the [README](../README.md#step-by-step).

## For the agent

InkFollowPoint lets an e-reader follow an audiobook that plays on a phone. You download the files and convert the book. The user
installs the firmware and the app, because both need hands on a device. Guide them one step at a time.

### Ground rules

- Only the Xteink X4 Pro works. If the user has another reader or is not sure, stop. The wrong firmware can make a reader unusable.
- The user starts the firmware update on the reader. Never flash the reader over USB yourself.
- The official CrossPoint firmware has to be on the SD card before InkFollowPoint is installed. It is the way back.
- Change nothing in the library of Storyteller. Convert into another folder if you cannot write next to the book.
- If something fails twice, stop and show the message instead of trying variations.

### 1. Find out what is there

```bash
python3 --version
docker --version
```

Python 3.10 or newer is enough, Docker is only the alternative. Ask the user for these things.

- Is it an Xteink X4 Pro, and does it already run CrossPoint?
- Is the phone on Android 12 or newer?
- Do they run a Storyteller server, and is at least one book aligned there? Without Storyteller this project does not work.
- Where is the library folder of Storyteller, and how can files get onto the SD card?

### 2. Get the files

```bash
git clone https://github.com/gittezla/InkFollowPoint.git
cd InkFollowPoint
```

Download the APK and the InkFollowPoint firmware from the [latest release](https://github.com/gittezla/InkFollowPoint/releases/latest),
and the official X4 Pro firmware from the
[CrossPoint releases](https://github.com/crosspoint-reader/crosspoint-reader/releases). Tell the user which files you take.

### 3. Guide the user through the firmware

Go through [Put the firmware on the reader](setup.md#2-put-the-firmware-on-the-reader) with the user. Copy both `.bin` files to the SD
card only after they have named its drive or folder. The user then starts "SD Card Firmware Update" on the reader. Afterwards the
version on the reader contains `ifp`.

### 4. Convert a book

Find the file that ends in `(readaloud).epub` and run the converter from its folder.

```bash
cd convert
python3 -m inkfollowpoint_convert "/path/to/My Book (readaloud).epub" -d /path/to/reader-books
```

Read the warnings and tell the user about doubtful places. All options are in [converter.md](converter.md). Then copy the file that ends
in `(follow).epub` to the SD card.

### 5. Guide the user through the app

The user installs the APK on the phone, opens InkFollowPoint, taps Start following and allows Nearby devices. A warning about an unknown
developer is normal, because the app is not in the Play Store.

### 6. Try it

1. The user plays the book in Storyteller.
2. On the reader they open the book that ends in `(follow)` and choose Follow Audiobook in the menu.

The reader shows "Phone connected" after a few seconds and marks the sentence. If not, use [troubleshooting.md](troubleshooting.md).

### Before you finish

Tell the user how to convert the next book, that the CrossPoint file on the card is the way back, and that "Stop following" in the app
switches the Bluetooth signal off. Mention anything you skipped or could not test.

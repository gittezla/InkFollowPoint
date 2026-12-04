# Development

How to build and test each part, what CI does, which things must change together, and how the privacy check
works.

## The parts and their tools

| Part | Folder | Tools | Tests |
| --- | --- | --- | --- |
| Converter | `convert/` | Python 3.10 or newer, standard library only | `unittest`, 15 tests |
| Companion app | `companion/` | JDK 17, Gradle 8.11, Android SDK 35 | JUnit tests for the protocol, the jump planning, the timing shift and the sleep timer; Android lint |
| Firmware | separate repository | PlatformIO; CMake and Ninja for the host tests | two host tests (text counting; time table and message decoding with damaged input), device tests by hand |
| Documentation | `docs/`, the READMEs | a text editor | relative links are checked by hand |

## Converter

```sh
cd convert
python -m unittest discover -s tests -t . -v      # the tests
python -m inkfollowpoint_convert --version         # run from the source tree
pip install .                                      # or install; the command is inkfollowpoint-convert
```

The version is `__version__` in `inkfollowpoint_convert/__init__.py`.

The Docker image contains nothing but Python and the package, runs as an unprivileged user and needs no
network:

```sh
docker build -t inkfollowpoint-convert convert/
docker run --rm --network none inkfollowpoint-convert --version
```

The tests build their own tiny readaloud EPUB (`tests/fixture.py`), so no book has to be in the repository.
`tests/golden.py` is special: it is the chapter that both the converter and the firmware count; see
[What must change together](#what-must-change-together).

## Companion app

```sh
gradle -p companion testDebugUnitTest lintDebug assembleDebug
# APK: companion/app/build/outputs/apk/debug/app-debug.apk
```

- Version name and code are in `companion/app/build.gradle.kts`.
- Lint errors fail the build.
- **Signing.** Test builds are debug builds. Locally, Gradle signs them with the debug key of your machine.
  CI keeps one debug key in its cache and passes it through `IFP_DEBUG_KEYSTORE`, so every CI build can be
  installed over the previous one. Releases are signed with the release key (see [Releases](#releases)). A
  build signed with another key cannot update an installed app; Android wants it uninstalled first.
- **Source link.** The app shows "Source code on GitHub" only when `IFP_PROJECT_URL` is set at build time.
  CI sets it to the repository it runs in. That keeps the address of any particular copy of the repository
  out of the source.
- The app is English only. Numbers are formatted independent of the phone's language.

How the app works: [companion-app.md](companion-app.md).

## Firmware

Building, the host tests and the list of changed files are in [firmware.md](firmware.md). The firmware
repository has its own CI that runs the host tests and builds the X4 Pro firmware.

## CI in this repository

| Workflow | Runs on | Does |
| --- | --- | --- |
| `CI` (`.github/workflows/ci.yml`) | every push and pull request | Privacy check with self-test over the whole history; converter tests on Python 3.10, 3.12 and 3.13; Docker image build and a start of the image without network. |
| `Companion app` (`.github/workflows/companion.yml`) | pushes and pull requests that touch `companion/`, or by hand | Unit tests, lint, debug build; uploads the APK as the artifact `inkfollowpoint-companion-debug`. |
| `Release` (`.github/workflows/release.yml`) | a tag `v*`; and, as a test with a throwaway key and no release, a push to `main` that changes the workflow | Unit tests, the app signed with the release key, a check of the signature, checksums, and a draft release with notes from `.github/release-notes/<tag>.md`. |

## Releases

A release holds the app, the firmware and the source. Its files are named as the setup guide expects:
`inkfollowpoint-companion-<app version>.apk`, `inkfollowpoint-<release version>-x4pro.bin` and
`SHA256SUMS.txt`.

**The release key, once.** The app is signed with one key for its whole life: Android installs an update only
over an app with the same key. Make it on a computer with OpenSSL (Git for Windows brings one):

```sh
openssl req -x509 -newkey rsa:4096 -sha256 -days 10950 -nodes -subj "/CN=InkFollowPoint" \
  -keyout release-key.pem -out release-cert.pem
openssl pkcs12 -export -name inkfollowpoint -inkey release-key.pem -in release-cert.pem \
  -out inkfollowpoint-release.p12          # asks for the password
rm release-key.pem release-cert.pem
openssl base64 -A -in inkfollowpoint-release.p12 -out inkfollowpoint-release.p12.txt
```

Keep `inkfollowpoint-release.p12` and its password safe and outside the repository; losing them means users
have to uninstall the app once to get the next version. In the repository's settings, under Secrets and
variables, Actions, add two secrets: `IFP_RELEASE_KEYSTORE_BASE64` with the content of
`inkfollowpoint-release.p12.txt`, and `IFP_RELEASE_PASSWORD`. Then delete the `.txt` file.

**Each release.**

1. Write the notes as `.github/release-notes/v<version>.md` and add an entry to the changelog. In the
   notes, `@FIRMWARE_REPO@` becomes the address of the firmware repository.
2. Tag the commit and push the tag: `git tag v<version>` and `git push origin v<version>`. The workflow
   opens a draft release with the APK and `SHA256SUMS.txt`.
3. Build the firmware from its repository (see [firmware.md](firmware.md#building)), name it
   `inkfollowpoint-<version>-x4pro.bin`, add it to the draft, and add its line to `SHA256SUMS.txt`
   (`sha256sum inkfollowpoint-<version>-x4pro.bin`).
4. Check the draft: the files, the notes, one install of the APK. Then publish it.

## What must change together

The three parts are built separately but share two contracts and a handful of numbers. A change on one side
is only done when the other sides and the documents have followed.

| If you change | Also change | Guarded by |
| --- | --- | --- |
| The time table layout | `timetable.py`, `FollowTimeTable.cpp`, the table built in the firmware's `FollowTableTest`, [timetable-format.md](timetable-format.md), and raise the format version (readers refuse other versions) | converter tests, `FollowTableTest` |
| How visible text is counted | `epub.py` (`visible_text_ranges`), `tests/golden.py`, the firmware's copy of the golden chapter | `tests/golden.py` here, `FollowOffsetsMatchConverter` in the firmware |
| The book id or the track key | `timetable.py`, `Protocol.kt`, [timetable-format.md](timetable-format.md#identifiers) | the check values in [protocol.md](protocol.md#check-values), tested in the converter and the app |
| The message layout | `Protocol.kt`, `FollowState.cpp` (`decodeState`), [protocol.md](protocol.md), and raise the protocol version if old readers would misread it | `ProtocolTest` in the app, `FollowTableTest` in the firmware, both with the check value from protocol.md |
| A mark style | `MarkSettings.kt`, the layout and strings of the app, `follow::MarkStyle` and `drawFollowMark()` in the firmware, [protocol.md](protocol.md#mark-style-and-length), [usage.md](usage.md#mark-styles) | by hand |
| A timing constant in the firmware | the table in [firmware.md](firmware.md#timing-constants) and, where it is promised to the phone side, [protocol.md](protocol.md#how-the-reader-uses-it) | by hand |
| CrossPoint's version under the fork | run the host test; if counting changed, converter and books follow | `FollowOffsetsMatchConverter` |

Adding flags or mark styles in unused bits does not need a new protocol version: a reader shows an unknown
style as the line under the text, and an app that does not know the bits sends zeros.

## Privacy check

The history of this repository is meant to be public: everything that ever lands in a commit, including
commit messages and author lines, stays visible. `scripts/check_private_data.py` refuses commits and pushes
that contain

- private IP addresses (documentation ranges such as `192.0.2.0/24` are fine)
- home and user directories
- e-mail addresses, except noreply and example addresses
- keys and tokens
- files that usually hold credentials
- any term from a personal list that you keep **outside** the repository: your name, host names, the names
  of your own servers and projects

Switch it on once per clone:

```sh
git config core.hooksPath .githooks
git config inkfollowpoint.privateTermsFile /somewhere/private/terms.txt   # one term per line
python scripts/check_private_data.py --self-test
```

The hooks check staged files before a commit and every new commit before a push. They insist on a terms
file, so a fresh clone cannot push unchecked by accident. To check by hand:

```sh
python scripts/check_private_data.py --tree           # all tracked files
python scripts/check_private_data.py --all-history    # every commit of every branch
```

CI runs the same check over the whole history, without a terms list.

Pictures and videos are not text and are **not** checked. Look at every screenshot before you add it: no
private book titles, no server addresses, no account names, no notifications of other apps. The shot list
in [media/README.md](media/README.md) says what to watch for.

## Writing documentation

- English, plain words, short sentences. Explain a term the first time it appears.
- Say what was tested and what was not. "Built, untested" is a fine thing to write; "works" without a test
  is not.
- Numbers come from the code. When a constant changes, its documents change in the same commit.
- Pictures and videos live in `docs/media`. What is there, and the rules for new ones (public-domain book,
  nothing private, no metadata), are in [media/README.md](media/README.md).
- Examples use made-up paths (`/path/to/...`) and public-domain books.

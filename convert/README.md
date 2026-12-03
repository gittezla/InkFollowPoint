# inkfollowpoint-convert

Turns a Storyteller readaloud EPUB into an InkFollowPoint reader EPUB: no audio, sentence ids kept, and a
compact time table in `META-INF/inkfollowpoint.ifp`.

```sh
python -m inkfollowpoint_convert "My Book (readaloud).epub"     # writes "My Book (follow).epub"
python -m inkfollowpoint_convert /path/to/library -d /path/to/reader-books --skip-existing
python -m inkfollowpoint_convert info "My Book (follow).epub"
python -m inkfollowpoint_convert lookup "My Book (follow).epub" --track 00003-00001.mp3 --time 754.2
```

Python 3.10 or newer, standard library only. Or Docker: `docker build -t inkfollowpoint-convert .`

- Using it, step by step: [docs/setup.md](../docs/setup.md#3-convert-a-book)
- What it does, its options, warnings and errors: [docs/converter.md](../docs/converter.md)
- The time table it writes: [docs/timetable-format.md](../docs/timetable-format.md)
- Running it next to Storyteller with Docker Compose:
  [examples/docker-compose.convert.yaml](../examples/docker-compose.convert.yaml)

Run the tests from this folder:

```sh
python -m unittest discover -s tests -t . -v
```

# inkfollowpoint-convert

Turns a Storyteller readaloud EPUB into an InkFollowPoint reader EPUB: no audio, sentence ids kept, and a
compact time table in `META-INF/inkfollowpoint.ifp`. Usage, Docker and background are in the
[main README](../README.md); the time table is described in
[docs/timetable-format.md](../docs/timetable-format.md).

Run the tests from this folder:

```sh
python -m unittest discover -s tests -t . -v
```

# Time table format (version 2)

The reader edition of a book carries a small binary file, `META-INF/inkfollowpoint.ifp`, that maps
positions in the audiobook to sentences in the text: their ids and where they are in the visible text of
their chapter. It is stored uncompressed inside the EPUB, so a reader gets at it without unpacking. The
firmware loads the whole table into memory once, checks it, and binary-searches it there. It refuses
tables larger than 4 MB, which would be some 200 hours of audio.

The converter writes it ([converter.md](converter.md)), the firmware reads it ([firmware.md](firmware.md));
the reasons for the layout are in [architecture.md](architecture.md).

All numbers are little endian. Strings are UTF-8 and end with a NUL byte; every string field holds the
offset of its string from the start of the string area.

## Header (48 bytes)

| Offset | Type | Field | Meaning |
| --- | --- | --- | --- |
| 0 | char[4] | magic | `IFP1` |
| 4 | u16 | version | format version, currently 2 |
| 6 | u16 | header_size | 48 |
| 8 | u32 | book_id | CRC-32 of the normalised book title (see below) |
| 12 | u16 | track_count | number of audio files |
| 14 | u16 | chapter_count | number of text documents with sentences |
| 16 | u32 | sentence_count | number of sentences |
| 20 | u32 | tracks_offset | start of the track table |
| 24 | u32 | chapters_offset | start of the chapter table |
| 28 | u32 | sentences_offset | start of the sentence table |
| 32 | u32 | strings_offset | start of the string area |
| 36 | u32 | strings_size | size of the string area in bytes |
| 40 | u32 | title | string: book title as in `dc:title` |
| 44 | u32 | reserved | 0 |

## Track table (20 bytes per audio file)

| Offset | Type | Field | Meaning |
| --- | --- | --- | --- |
| 0 | u16 | key | CRC-16/CCITT-FALSE of the audio file name without folders |
| 2 | u16 | flags | 0 |
| 4 | u32 | name | string: audio file name, e.g. `00003-00001.mp3` |
| 8 | u32 | last_end_ms | end of the last sentence in this file |
| 12 | u32 | first_sentence | index of the first sentence of this file in the sentence table |
| 16 | u32 | sentence_count | number of sentences in this file |

Tracks are listed in the order in which the book first uses them.

## Chapter table (8 bytes per text document)

| Offset | Type | Field | Meaning |
| --- | --- | --- | --- |
| 0 | u16 | spine_index | position of the document in the EPUB spine (0-based) |
| 2 | u16 | reserved | 0 |
| 4 | u32 | href | string: path of the document inside the EPUB |

## Sentence table (24 bytes per sentence)

| Offset | Type | Field | Meaning |
| --- | --- | --- | --- |
| 0 | u32 | start_ms | start of the sentence in its audio file |
| 4 | u32 | end_ms | end of the sentence in its audio file |
| 8 | u32 | text_start | visible text offset of the sentence's first character in its chapter (see below) |
| 12 | u32 | text_end | visible text offset just after its last character |
| 16 | u16 | track | index into the track table |
| 18 | u16 | chapter | index into the chapter table |
| 20 | u32 | id | string: the sentence's element id in the text (`id` of its `span`) |

Sentences are sorted by track, then by start time. The sentences of one audio file therefore form one
contiguous, sorted run that starts at `first_sentence`.

## Identifiers

- **book_id**: take the main `dc:title`, apply Unicode NFC, convert to lower case, keep only letters and
  decimal digits (Unicode categories L* and Nd), encode as UTF-8, CRC-32 (the zlib polynomial). "The Strange Case
  of Dr. Jekyll and Mr. Hyde" becomes `thestrangecaseofdrjekyllandmrhyde`.
- **track key**: CRC-16/CCITT-FALSE (polynomial 0x1021, initial value 0xFFFF, no reflection, no final XOR)
  of the UTF-8 file name without folders. Check value: `123456789` gives `0x29B1`. Two audio files of the
  same book never share a key; the converter refuses such a book.

## Visible text offset

The position of a sentence in its chapter is counted the way CrossPoint's chapter parser counts its
reading position, so the reader can find the page from the offset alone:

- Parse the XHTML document with an XML parser (CrossPoint uses expat).
- Count Unicode code points of all character data from the start of `<body>` (tag name compared without
  case) to its end, without collapsing white space.
- Do not count text inside `head`, `style`, `script`, `title` or `rp` elements.
- A named entity of the HTML 4 set (such as `&nbsp;`) or `&apos;` counts as one character; any other named
  entity counts as written, because CrossPoint shows it as written.

`text_start` is the count when the sentence's element starts, `text_end` the count when it ends.

Both sides are tested against the same chapter: `convert/tests/golden.py` here, and the test
`FollowOffsetsMatchConverter` in the firmware repository, which runs CrossPoint's real chapter parser.

Version 1 had 16-byte sentences without text offsets. Readers that only know version 1 refuse version 2
tables, and the other way round; convert the book again.

## Lookup

To find the sentence spoken at position `t` (milliseconds) in the audio file with key `k`:

1. Find the track whose key is `k`.
2. In that track's run of sentences, binary-search the last sentence with `start_ms <= t`.
3. If `t` is before the first sentence of the track, there is no sentence (intro, silence).
   During a pause between two sentences the previous sentence stays current.

`inkfollowpoint-convert lookup` implements exactly this and serves as the reference for the firmware.

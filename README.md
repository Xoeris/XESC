# XESC

XESC is an Android library of shared assistant pieces for Xoeris apps: a voice-and-chat assistant dialog that any app can open
over its current screen, a speech command layer, and the language detection that tells English from Indonesian titles. It
is a Gradle library (about 2,500 lines of Java) that builds on XIME's UI, core, media and performance modules.

> Status: working library used by several Xoeris apps. The assistant's replies come from a Xoeris server, so the dialog does
> nothing useful offline. The server is not part of this repository.

## What it can do

| Piece | What it does |
|---|---|
| Assistant dialog (`xesc.ai.assistant`) | A bottom-sheet dialog that opens over any activity, with a chat transcript, a text and microphone input, an animated orb that shows listening and speaking, and glass panels drawn with XIME blur |
| Server session | Streams the assistant's answer sentence by sentence, then plays each sentence as a rendered audio line as soon as it arrives, so speech starts before the whole answer exists |
| Voice engine (`xesc.ai.aetheris`) | Listens for speech, restarts itself on timeouts so it can wait for a hotword, and turns what was said into app commands |
| Command rules | Maps spoken phrases to actions through synonym tables, grouped as universal commands, music commands, file commands, manager commands and security commands, with an open chat fallback |
| Word lists (`xesc.ai.verbate`) | English and Indonesian dictionaries shipped as compressed assets with a weight per word |
| Language detection (`xesc.ai.nlp`) | Decides whether a title is English or Indonesian |

## How it works

**Streaming speech.** The session keeps two worker threads: one talks to the server and one plays audio. The network thread
receives the answer as sentences and queues each one, and the playback thread plays the queue in order. The first sentence
therefore plays while the later ones are still being produced. Rendered lines are MP3 files fetched from the server and
played through a small voice player. The command rules cover what the app can do locally, and the chat path is the fallback for
anything the rules do not cover.

**Hotword listening.** While in hotword mode the voice engine treats a recognizer error, such as a silence timeout, as the
normal end of a listening window and starts again, so it keeps waiting without the app doing anything.

**Language detection.** The English and Indonesian dictionaries hold the same words with opposite weights. A title's score is
the sum, over its words, of how much more one language uses a word than the other, so words both languages use cancel out. A
name, an abbreviation or a word shared by both has no score, and a title that only leans slightly one way is not treated as
evidence. Before the dictionaries are consulted, the writing script is checked, and Vietnamese is recognized separately so it
is not mistaken for either language.

## Using it

Open the dialog from any activity of an app that includes XESC and XIME. Apps include the module by project name, so keep the
Xoeris folder layout, and XIME must be present beside it:

```gradle
implementation project(':XIME.UI')
implementation project(':XIME.Core')
implementation project(':XIME.Media')
implementation project(':XIME.Performance')
```

The command layer reads the music library through XIME's Room database, so the host app must provide it.

## Building

```sh
cd android
./gradlew assembleRelease
```

## License

XESC is released under the [BSD 3-Clause License](LICENSE.md). The word lists and any other third-party data keep their own
terms.

Copyright (c) 2026, Xoeris

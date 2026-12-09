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

## Architecture and flows

The diagrams follow the code in `android/src/main/java/xesc/ai`. The assistant dialog and the command layer are separate
pieces: the dialog talks only to the server, and `CommandsAetheris.execute` is called by the host app with text from the
voice engine.

### Architecture

```mermaid
flowchart TB
    Host["Host app activity"]

    subgraph Dlg["xesc.ai.assistant"]
        D["AssistantDialog, bottom sheet"]
        O["AssistantOrbView"]
        S["AssistantSession"]
        C["AssistantCloudClient"]
        P["AssistantVoicePlayer"]
        L["AssistantLineLibrary, mp3 cache by SHA-1 of mood and text"]
        Cfg["AssistantConfig, server URL and device key"]
    end

    subgraph Voice["xesc.ai.aetheris"]
        V["VoiceEngineAetheris, SpeechRecognizer and TextToSpeech"]
        K["CommandsAetheris, rule based command router"]
    end

    subgraph Lang["xesc.ai.nlp and xesc.ai.verbate"]
        N["LanguageNLP"]
        EW["EnglishWordsVerbate"]
        IW["IndonesianWordsVerbate"]
        Z[("en_words.zip and id_words.zip assets")]
    end

    Srv["Assistant server, /api/assistant/*, not in this repo"]
    XIME["XIME UI, Core, Media, Performance"]
    Music[("Music library, XIME Room database")]
    Other["Other Xoeris apps by package name"]

    Host -->|"AssistantDialog.show(activity)"| D
    D --> O
    D --> S
    S --> C
    S --> P
    S --> L
    C --> Cfg
    C <--> Srv
    D --> XIME
    Host --> V
    V -->|"recognised text"| Host
    Host -->|"execute(context, text, callback)"| K
    K --> Music
    K --> Other
    N --> EW
    N --> IW
    EW --> Z
    IW --> Z
```

### Assistant conversation, sentence streaming

```mermaid
sequenceDiagram
    actor U as User
    participant D as AssistantDialog
    participant S as AssistantSession
    participant NT as Network thread
    participant ST as Speaker thread
    participant Srv as Server
    U->>D: Type text and press send
    D->>S: ask(text, listener)
    S->>S: stop() the previous answer, new empty queue
    S-->>D: onThinking
    S->>ST: start loop, take next sentence from the queue
    S->>NT: start chat
    NT->>Srv: POST /api/assistant/chat
    Srv-->>NT: job id
    loop every 350 ms, up to 180 s
        NT->>Srv: GET /api/assistant/job/id
        Srv-->>NT: status and parts so far
        NT->>S: onPart(sentence, mood, audioUrl) for each new part
        S-->>D: onReply(text so far, mood)
        S->>ST: queue the sentence
        ST->>ST: cache file exists?
        opt not cached
            ST->>Srv: GET audio mp3 with bearer key
        end
        ST->>ST: play the mp3, wait up to 15 s for it to end
    end
    NT->>S: done, queue END marker
    ST-->>D: onSpoken
```

### Stopping and failure paths

```mermaid
flowchart TD
    A["New ask or dialog dismissed"] --> B["session.stop()"]
    B --> C["cancelled = true"]
    C --> D["Stop the voice player"]
    D --> E["Clear the queue and add the END marker"]
    E --> F["Speaker loop leaves, no onSpoken callback"]

    G["Request throws, HTTP error, job status error or timeout"] --> H{"cancelled?"}
    H -- yes --> I["Ignore"]
    H -- no --> J["listener.onFailed(message)"]
    J --> K["Add END marker so the speaker thread ends"]

    M["Audio download fails for one line"] --> N["Log and skip that line, next sentence plays"]
```

### Voice engine and hotword mode

```mermaid
stateDiagram-v2
    [*] --> Idle
    Idle --> Listening: startListening
    Idle --> HotwordListening: startHotwordDetection
    Listening --> Idle: onResults, listener gets the first match
    Listening --> Idle: onError, listener gets the error text
    HotwordListening --> HotwordListening: result without a hotword, listen again
    HotwordListening --> HotwordListening: onError such as a timeout, restart after 500 ms
    HotwordListening --> Listening: hotword found in a partial or final result, hotword mode off
    Listening --> Idle: stopListening
    HotwordListening --> Idle: stopListening
```

### Command routing

```mermaid
flowchart TD
    IN["execute(context, input, callback)"] --> EMPTY{"Input empty?"}
    EMPTY -- yes --> RF([Return false])
    EMPTY -- no --> EXP["Detect explicit app: 'using musify', 'in files', 'using hyperion'"]
    EXP --> U1{"Universal APP_ synonym: exact or as prefix?"}
    U1 -- yes --> INT
    U1 -- no --> U2{"Exact synonym of any intent?"}
    U2 -- yes --> INT
    U2 -- no --> U3{"Starts with a parameterised prefix?"}
    U3 -- yes --> INT
    U3 -- no --> REP{"Repeat shorthand such as r-1 or repeat all?"}
    REP -- yes --> INT
    REP -- no --> DIR{"Folder alias?"}
    DIR -- yes --> NAV["Navigate in Files"]
    DIR -- no --> DISC{"Name of an installed launchable app?"}
    DISC -- yes --> LAUNCH["Open that app"]
    DISC -- no --> RF2([Return false, caller falls back to chat])
    INT["Resolved intent and parameter"] --> OWN{"Explicit app differs from the intent's owner app?"}
    OWN -- yes --> NO["Reply: that app does not support these operations"]
    OWN -- no --> ROUTE{"Intent family"}
    ROUTE -- "APP_" --> UNI["Open, close, restart, switch or settings of an app"]
    ROUTE -- "FS_" --> SEC{"Destructive file operation outside Files or the manager?"}
    SEC -- yes --> DENY["Reply: not supported here, use the file app"]
    SEC -- no --> FILES["Dispatch to the files app"]
    ROUTE -- "MEDIA_ and VOLUME_" --> MUS["Music: play, pause, next, shuffle, repeat, volume, track info"]
    ROUTE -- "MGR_ and SEC_" --> MGR["Dispatch to the manager app, or reply it must be active"]
    ROUTE -- "AI_" --> AI["Fixed reply for the topic, or a math evaluation"]
```

### Language detection

```mermaid
flowchart TD
    T["detect(title)"] --> E{"Empty?"}
    E -- yes --> EN0(["English"])
    E -- no --> SC["Scan characters"]
    SC --> S1{"Hangul, Thai, Cyrillic, Arabic or Devanagari?"}
    S1 -- yes --> SCR(["Korean, Thai, Russian, Arabic or Hindi"])
    S1 -- no --> VI{"Vietnamese-only letters?"}
    VI -- yes --> VIE(["Vietnamese"])
    VI -- no --> JP{"Kana present?"}
    JP -- yes --> JPN(["Japanese"])
    JP -- no --> ZH{"Han characters present?"}
    ZH -- yes --> ZHN(["Chinese"])
    ZH -- no --> TOK["Lowercase, split on non-letters"]
    TOK --> WAIT["Wait up to 2 s for the dictionaries to finish loading"]
    WAIT --> SCI["Indonesian score: average of word weights"]
    SCI --> SCE["English score: average of word weights"]
    SCE --> BEST["Keep the higher of the two"]
    BEST --> OTH["Count common-word hits for Spanish, Portuguese, French, German, Italian, Tagalog"]
    OTH --> CHK{"Other language has 2 or more hits and best dictionary score is below 0.35?"}
    CHK -- yes --> RO(["That other language"])
    CHK -- no --> THR{"Best dictionary score at least 0.35?"}
    THR -- yes --> RD(["Indonesian or English, whichever scored higher"])
    THR -- no --> EN1(["English as the fallback"])
```

### User flows

**Ask the assistant.** Open the dialog from any screen, type a question and press send, watch the orb change while the reply
text grows sentence by sentence, and hear each sentence as soon as its audio line arrives. Closing the dialog stops playback.

**Speak a command.** The host calls `startHotwordDetection`, the user says the hotword, and the engine switches to a normal
listening window and returns the recognised text through `onSpeechResult`. The host passes that text to
`CommandsAetheris.execute`, which answers through its callback and returns `false` when no rule matched.

**Detect a title's language.** The host calls `LanguageNLP.detect(title)` and gets a language name back.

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

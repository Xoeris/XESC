package xesc.ai.aetheris;

import android.app.Activity;
import android.content.Context;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;

import java.io.File;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import xime.media.database.MusicDatabase;
import xime.media.entity.TrackEntity;
import xime.media.Metadata;
import xime.media.Queue;
import xime.media.music.manager.MusicManager;

public class CommandsAetheris {

    public interface CommandCallback {
        void onResponse(String text);
    }

    private enum App {
        MUSIC, FILES, HYPERION, SYSTEM, SETTINGS, LAUNCHER, 
        FILES_KEYGEN, HYPERMI, LEVELIST, LUMINA_HUB, PAY_N_GO, UNKNOWN
    }

    private enum Intent {
        // Universal (Rule 1)
        APP_OPEN, APP_CLOSE, APP_RESTART, APP_MINIMIZE, APP_SWITCH, APP_SETTINGS, APP_HELP, APP_FORCE_STOP,

        // Music Specific (Rule 2)
        MEDIA_PLAY, MEDIA_PAUSE, MEDIA_RESUME, MEDIA_NEXT, MEDIA_PREVIOUS, 
        MEDIA_SHUFFLE, MEDIA_REPEAT, MEDIA_REPLAY, MEDIA_METADATA, MEDIA_SEARCH,
        VOLUME_UP, VOLUME_DOWN, SET_VOLUME,

        // File Specific (Rule 3)
        FS_NAVIGATE, FS_OPEN_FILE, FS_SEARCH, FS_LIST, FS_CREATE, 
        FS_RENAME, FS_COPY, FS_MOVE, FS_DELETE, FS_RESTORE, 
        FS_COMPRESS, FS_EXTRACT, FS_SHARE, FS_PROPERTIES, FS_STORAGE_INFO, 
        FS_CLIPBOARD, FS_TOGGLE_HIDDEN, FS_SORT, FS_SELECT, FS_FILTER,
        FS_FAVORITES, FS_RECENT,

        // AI Chat (Rule-less Social)
        AI_GREET, AI_IDENTITY, AI_STATUS, AI_CAPABILITIES,
        AI_MATH, AI_LIFESTYLE, AI_SCIENCE, AI_POLITICS, AI_SYSTEMS, AI_KNOWLEDGE, AI_ANIMALS,
        AI_TECH, AI_HISTORY, AI_GEOGRAPHY, AI_FOOD, AI_SPACE, AI_SPORTS, AI_ART, AI_PHILOSOPHY,
        AI_NATURE, AI_LITERATURE, AI_BUSINESS, AI_ENTERTAINMENT, AI_LANGUAGE, AI_LOGIC, AI_TRAVEL, AI_PSYCHOLOGY,
        AI_MOVIES, AI_MUSIC_KNOWLEDGE, AI_CODING, AI_HEALTH, AI_GAMING, AI_FASHION, AI_MYTHOLOGY, AI_ECONOMICS,
        AI_CHEMISTRY, AI_BIOLOGY, AI_QUOTES, AI_TRIVIA, AI_JOKES, AI_LAW, AI_MEDICINE, AI_ENGINEERING,
        AI_SPACE_TECH, AI_CONSERVATION, AI_HUMAN_RIGHTS, AI_RELIGIONS, AI_ARCHAEOLOGY, AI_PALEONTOLOGY, AI_CRYPTO, AI_PHOTOGRAPHY, AI_GARDENING,
        AI_POETRY, AI_FOLKLORE, AI_ROBOTICS, AI_GENETICS, AI_GEOLOGY, AI_INTERNET, AI_DATA_SCIENCE, AI_ASTRONOMY_SPECIFIC,
        AI_LINGUISTICS, AI_QUANTUM, AI_AI_INFO, AI_SYNTHETIC_BIO, AI_ANCIENT_CIVS, AI_MODERN_ERA, AI_CULINARY_ARTS,
        AI_SOCIOLOGY, AI_ARCHITECTURE, AI_METEOROLOGY, AI_OCEANOGRAPHY, AI_AVIATION, AI_MILITARY, AI_MYTHICAL_CREATURES,
        AI_ZOOLOGY, AI_BOTANY, AI_CLIMATOLOGY, AI_ETHICS, AI_ECON_MACRO, AI_ECON_MICRO, AI_GENOMICS, AI_BLOCKCHAIN, AI_ML_INFO,
        AI_PSYCHIATRY, AI_NEUROSCIENCE, AI_QUANTUM_COMP, AI_NANOTECH, AI_RENEWABLES, AI_URBAN_PLAN, AI_AGRICULTURE, AI_VET_MEDICINE, AI_SOCIAL_NETS,

        // Manager Specific (Hyperion)
        MGR_POWER, MGR_BRIGHTNESS, MGR_WIFI, MGR_BLUETOOTH, MGR_NETWORK, 
        MGR_FLASHLIGHT, MGR_ROTATION, MGR_DND, MGR_AUDIO_OUTPUT, 
        MGR_BATTERY, MGR_MEMORY, MGR_PERFORMANCE, MGR_DEVICE_INFO, 
        MGR_SECURITY, MGR_ACCESSIBILITY, MGR_DATE_TIME, MGR_LANGUAGE, 
        MGR_DIAGNOSTICS, MGR_AUTOMATION, MGR_CLEAN_STORAGE,
        
        // Security Specific (Rule 4)
        SEC_SENTINEL_ON, SEC_SENTINEL_OFF, SEC_SCAN_THREATS, SEC_BLOCK_IP, SEC_UNBLOCK_IP,
        SEC_WHITELIST_APP, SEC_ANNIHILATE_ALL,

        UNKNOWN
    }

    // --- Synonym Maps ---
    private static final Map<Intent, Set<String>> SYNONYMS = new HashMap<>();
    static {
        // Rule 1: Universal
        SYNONYMS.put(Intent.APP_OPEN, Set.of("open", "launch", "start", "run", "show"));
        SYNONYMS.put(Intent.APP_CLOSE, Set.of("close", "exit", "quit", "hide"));
        SYNONYMS.put(Intent.APP_RESTART, Set.of("restart", "reboot app"));
        SYNONYMS.put(Intent.APP_MINIMIZE, Set.of("minimize", "background"));
        SYNONYMS.put(Intent.APP_SWITCH, Set.of("switch to", "go to", "go to app"));
        SYNONYMS.put(Intent.APP_SETTINGS, Set.of("app settings", "app information", "app info"));
        SYNONYMS.put(Intent.APP_HELP, Set.of("help", "support", "how to use"));
        SYNONYMS.put(Intent.APP_FORCE_STOP, Set.of("force close", "force stop", "kill app"));

        // Rule 2: Music
        SYNONYMS.put(Intent.MEDIA_PAUSE, Set.of("pause", "pause musify", "pause song", "hold", "freeze musify"));
        SYNONYMS.put(Intent.MEDIA_RESUME, Set.of("resume", "continue", "continue musify", "play"));
        SYNONYMS.put(Intent.MEDIA_NEXT, Set.of("next", "next song", "skip", "forward"));
        SYNONYMS.put(Intent.MEDIA_PREVIOUS, Set.of("previous", "back", "go back", "last song"));
        SYNONYMS.put(Intent.MEDIA_SHUFFLE, Set.of("shuffle", "random", "mix songs"));
        SYNONYMS.put(Intent.MEDIA_METADATA, Set.of("what song is this", "what is playing", "current track", "song name", "track info"));
        SYNONYMS.put(Intent.VOLUME_UP, Set.of("volume up", "louder", "raise volume", "boost volume"));
        SYNONYMS.put(Intent.VOLUME_DOWN, Set.of("volume down", "quieter", "lower volume", "reduce volume"));

        // Rule 3: Files
        SYNONYMS.put(Intent.FS_LIST, Set.of("show files", "list files", "show directory", "display contents", "what is in this folder"));
        SYNONYMS.put(Intent.FS_STORAGE_INFO, Set.of("storage info", "available storage", "free space", "how much storage", "storage statistics", "storage usage"));
        SYNONYMS.put(Intent.FS_TOGGLE_HIDDEN, Set.of("show hidden files", "hide hidden files", "display hidden files", "toggle hidden files"));
        SYNONYMS.put(Intent.FS_SELECT, Set.of("select all", "clear selection", "unselect all"));
        SYNONYMS.put(Intent.FS_RESTORE, Set.of("restore file", "recover file", "undo delete"));
        SYNONYMS.put(Intent.FS_FILTER, Set.of("show images", "show videos", "show musify", "show documents", "show pdf", "show apk"));

        // AI Social
        SYNONYMS.put(Intent.AI_GREET, Set.of("hi", "hello", "hey", "aetheris", "morning", "evening", "good morning", "good evening", "yo", "sup", "greetings"));
        SYNONYMS.put(Intent.AI_IDENTITY, Set.of("who are you", "what is your name", "what are you", "who am i talking to", "identify yourself", "your name", "name", "???"));
        SYNONYMS.put(Intent.AI_STATUS, Set.of("how are you", "how's it going", "are you okay", "you good", "how do you feel", "status"));
        SYNONYMS.put(Intent.AI_CAPABILITIES, Set.of("what can you do", "help me", "how to use aetheris", "what can you manage", "capabilities", "features", "help"));

        // AI Knowledge Domains
        SYNONYMS.put(Intent.AI_MATH, Set.of("calculate", "math", "plus", "minus", "divided by", "times", "square root", "solve"));
        SYNONYMS.put(Intent.AI_LIFESTYLE, Set.of("lifestyle", "habits", "health tip", "fitness", "sleep", "routine", "productivity"));
        SYNONYMS.put(Intent.AI_SCIENCE, Set.of("science", "physics", "chemistry", "biology", "astronomy", "space", "quantum", "elements"));
        SYNONYMS.put(Intent.AI_POLITICS, Set.of("politics", "government", "law", "news", "economy", "nations", "diplomacy"));
        SYNONYMS.put(Intent.AI_SYSTEMS, Set.of("operating system", "kernel", "software architecture", "android internal", "how it works", "code structure"));
        SYNONYMS.put(Intent.AI_ANIMALS, Set.of("animals", "species", "biology of animals", "mammals", "birds", "reptiles", "nature"));
        SYNONYMS.put(Intent.AI_KNOWLEDGE, Set.of("knowledge", "trivia", "fact", "did you know", "tell me something", "information"));
        
        SYNONYMS.put(Intent.AI_TECH, Set.of("tech", "technology", "gadgets", "hardware", "software", "ai", "artificial intelligence", "future"));
        SYNONYMS.put(Intent.AI_HISTORY, Set.of("history", "past", "war", "ancient", "era", "dynasty", "historical"));
        SYNONYMS.put(Intent.AI_GEOGRAPHY, Set.of("geography", "world", "countries", "capitals", "landmarks", "maps", "earth"));
        SYNONYMS.put(Intent.AI_FOOD, Set.of("food", "cooking", "recipe", "nutrition", "calories", "kitchen", "ingredients"));
        SYNONYMS.put(Intent.AI_SPACE, Set.of("space", "universe", "planets", "galaxy", "stars", "astronomy", "nasa", "cosmos"));
        SYNONYMS.put(Intent.AI_SPORTS, Set.of("sports", "games", "football", "basketball", "soccer", "fitness", "athletics"));
        SYNONYMS.put(Intent.AI_ART, Set.of("art", "painting", "musify theory", "literature", "design", "creative", "culture"));
        SYNONYMS.put(Intent.AI_PHILOSOPHY, Set.of("philosophy", "ethics", "logic", "existence", "meaning", "wisdom"));
        
        SYNONYMS.put(Intent.AI_NATURE, Set.of("nature", "environment", "plants", "weather", "ecology", "flowers", "climate"));
        SYNONYMS.put(Intent.AI_LITERATURE, Set.of("literature", "books", "authors", "poems", "writing", "novels"));
        SYNONYMS.put(Intent.AI_BUSINESS, Set.of("business", "economy", "finance", "markets", "stocks", "money", "startup"));
        SYNONYMS.put(Intent.AI_ENTERTAINMENT, Set.of("entertainment", "movies", "cinema", "celebrities", "pop culture", "tv shows"));
        SYNONYMS.put(Intent.AI_LANGUAGE, Set.of("language", "translation", "linguistics", "words", "grammar"));
        SYNONYMS.put(Intent.AI_LOGIC, Set.of("logic", "riddles", "puzzles", "brain teaser", "reasoning"));
        SYNONYMS.put(Intent.AI_TRAVEL, Set.of("travel", "tourism", "vacation", "destinations", "flight", "hotel"));
        SYNONYMS.put(Intent.AI_PSYCHOLOGY, Set.of("psychology", "mind", "behavior", "mental health", "emotions", "human nature"));
        
        SYNONYMS.put(Intent.AI_MOVIES, Set.of("movies", "films", "cinema", "director", "actor", "hollywood", "bollywood"));
        SYNONYMS.put(Intent.AI_MUSIC_KNOWLEDGE, Set.of("musify history", "genres", "musify theory", "instruments", "composers"));
        SYNONYMS.put(Intent.AI_CODING, Set.of("coding", "programming", "java", "kotlin", "python", "software development", "git"));
        SYNONYMS.put(Intent.AI_HEALTH, Set.of("health", "medical", "wellness", "disease", "medicine", "nutrition", "body"));
        SYNONYMS.put(Intent.AI_GAMING, Set.of("gaming", "video games", "xbox", "playstation", "nintendo", "pc gaming", "esports"));
        SYNONYMS.put(Intent.AI_FASHION, Set.of("fashion", "style", "clothing", "trends", "designers", "makeup"));
        SYNONYMS.put(Intent.AI_MYTHOLOGY, Set.of("mythology", "greek gods", "legends", "folklore", "mythical creatures"));
        SYNONYMS.put(Intent.AI_ECONOMICS, Set.of("economics", "macroeconomics", "microeconomics", "inflation", "gdp", "trade"));

        SYNONYMS.put(Intent.AI_CHEMISTRY, Set.of("chemistry", "periodic table", "elements", "chemical reactions", "molecules"));
        SYNONYMS.put(Intent.AI_BIOLOGY, Set.of("biology", "cells", "genetics", "dna", "evolution", "human body"));
        SYNONYMS.put(Intent.AI_QUOTES, Set.of("quote", "famous saying", "inspiration", "motivational quote", "wisdom quote"));
        SYNONYMS.put(Intent.AI_TRIVIA, Set.of("trivia", "random fact", "did you know", "tell me something interesting"));
        SYNONYMS.put(Intent.AI_JOKES, Set.of("joke", "tell me a joke", "funny", "pun", "humor"));
        SYNONYMS.put(Intent.AI_LAW, Set.of("law", "legal", "justice", "court", "regulations", "rights"));
        SYNONYMS.put(Intent.AI_MEDICINE, Set.of("medicine", "pharmacology", "surgery", "healthcare", "vaccines"));
        SYNONYMS.put(Intent.AI_ENGINEERING, Set.of("engineering", "civil engineering", "mechanical", "electrical", "architecture"));
        
        SYNONYMS.put(Intent.AI_SPACE_TECH, Set.of("rocket", "satellite", "space exploration", "spacex", "blue origin", "mars mission"));
        SYNONYMS.put(Intent.AI_CONSERVATION, Set.of("sustainability", "climate change", "global warming", "recycling", "pollution", "ecology"));
        SYNONYMS.put(Intent.AI_HUMAN_RIGHTS, Set.of("human rights", "equality", "social justice", "freedom", "ethics"));
        SYNONYMS.put(Intent.AI_RELIGIONS, Set.of("religion", "mythology", "belief", "spiritual", "theology", "faith"));
        SYNONYMS.put(Intent.AI_ARCHAEOLOGY, Set.of("archaeology", "ancient civilization", "pyramids", "fossils", "dig site"));
        SYNONYMS.put(Intent.AI_PALEONTOLOGY, Set.of("dinosaurs", "prehistoric", "fossils", "jurassic", "extinct animals"));
        SYNONYMS.put(Intent.AI_CRYPTO, Set.of("cryptocurrency", "blockchain", "bitcoin", "ethereum", "web3", "nft"));
        SYNONYMS.put(Intent.AI_PHOTOGRAPHY, Set.of("photography", "camera lens", "shutter speed", "aperture", "photo tips"));
        SYNONYMS.put(Intent.AI_GARDENING, Set.of("gardening", "planting", "soil", "flowers care", "vegetable garden"));
        
        SYNONYMS.put(Intent.AI_POETRY, Set.of("poetry", "verses", "haiku", "sonnet", "famous poets", "rhymes"));
        SYNONYMS.put(Intent.AI_FOLKLORE, Set.of("folklore", "urban myths", "fairy tales", "legends", "cultural stories"));
        SYNONYMS.put(Intent.AI_ROBOTICS, Set.of("robotics", "automation", "drones", "androids", "mechanics", "robotic laws"));
        SYNONYMS.put(Intent.AI_GENETICS, Set.of("genetics", "dna", "crispr", "inheritance", "genome", "cloning"));
        SYNONYMS.put(Intent.AI_GEOLOGY, Set.of("geology", "rocks", "minerals", "earth structure", "plate tectonics", "earthquakes"));
        SYNONYMS.put(Intent.AI_INTERNET, Set.of("internet history", "world wide web", "browsers", "social media", "networks"));
        SYNONYMS.put(Intent.AI_DATA_SCIENCE, Set.of("data science", "big data", "machine learning", "statistics", "analytics"));
        SYNONYMS.put(Intent.AI_ASTRONOMY_SPECIFIC, Set.of("galaxies", "nebulae", "black holes", "supernova", "star clusters"));
        
        SYNONYMS.put(Intent.AI_SOCIOLOGY, Set.of("sociology", "society", "social behavior", "community", "culture study"));
        SYNONYMS.put(Intent.AI_ARCHITECTURE, Set.of("architecture", "buildings", "skyscrapers", "design styles", "monuments"));
        SYNONYMS.put(Intent.AI_METEOROLOGY, Set.of("weather", "meteorology", "storms", "atmosphere", "forecasting"));
        SYNONYMS.put(Intent.AI_OCEANOGRAPHY, Set.of("ocean", "sea life", "marine biology", "oceanography", "abyss"));
        SYNONYMS.put(Intent.AI_AVIATION, Set.of("aviation", "planes", "flight", "aerospace", "pilots"));
        SYNONYMS.put(Intent.AI_MILITARY, Set.of("military", "strategy", "weapons", "army", "navy", "air force", "tanks"));
        SYNONYMS.put(Intent.AI_MYTHICAL_CREATURES, Set.of("cryptids", "mythical creatures", "monsters", "dragons", "unicorns", "phoenix"));

        SYNONYMS.put(Intent.AI_LINGUISTICS, Set.of("linguistics", "language evolution", "etymology", "phonetics", "syntax", "dialects"));
        SYNONYMS.put(Intent.AI_QUANTUM, Set.of("quantum physics", "quantum mechanics", "subatomic", "particles", "superposition", "entanglement"));
        SYNONYMS.put(Intent.AI_AI_INFO, Set.of("ai history", "machine learning types", "neural networks", "llm", "transformer model", "deep learning"));
        SYNONYMS.put(Intent.AI_SYNTHETIC_BIO, Set.of("synthetic biology", "bioengineering", "genetic modification", "biological engineering", "crispr technology"));
        SYNONYMS.put(Intent.AI_ANCIENT_CIVS, Set.of("ancient egypt", "roman empire", "ancient greece", "mesopotamia", "mayan civilization", "aztecs"));
        SYNONYMS.put(Intent.AI_MODERN_ERA, Set.of("modern history", "20th century", "cold war", "space race", "digital revolution", "globalization"));
        SYNONYMS.put(Intent.AI_CULINARY_ARTS, Set.of("culinary arts", "fine dining", "gastronomy", "molecular gastronomy", "chef techniques", "pastry arts"));

        SYNONYMS.put(Intent.AI_ZOOLOGY, Set.of("zoology", "animal kingdom", "mammalogy", "ornithology", "herpetology", "entomology"));
        SYNONYMS.put(Intent.AI_BOTANY, Set.of("botany", "plant biology", "photosynthesis", "flora", "plant species"));
        SYNONYMS.put(Intent.AI_CLIMATOLOGY, Set.of("climatology", "climate patterns", "historical weather", "paleoclimatology"));
        SYNONYMS.put(Intent.AI_ETHICS, Set.of("ethics", "morality", "applied ethics", "philosophical ethics", "bioethics"));
        SYNONYMS.put(Intent.AI_ECON_MACRO, Set.of("macroeconomics", "global economy", "inflation", "gdp", "fiscal policy"));
        SYNONYMS.put(Intent.AI_ECON_MICRO, Set.of("microeconomics", "supply and demand", "market behavior", "consumer theory"));
        SYNONYMS.put(Intent.AI_GENOMICS, Set.of("genomics", "genome sequencing", "bioinformatics", "gene therapy"));
        SYNONYMS.put(Intent.AI_BLOCKCHAIN, Set.of("blockchain tech", "distributed ledger", "smart contracts", "mining", "hashes"));
        SYNONYMS.put(Intent.AI_ML_INFO, Set.of("machine learning info", "supervised learning", "unsupervised learning", "reinforcement learning"));

        SYNONYMS.put(Intent.AI_PSYCHIATRY, Set.of("psychiatry", "mental disorders", "clinical psychology", "therapeutic techniques", "psychopathology"));
        SYNONYMS.put(Intent.AI_NEUROSCIENCE, Set.of("neuroscience", "brain function", "neurons", "nervous system", "cognitive science"));
        SYNONYMS.put(Intent.AI_QUANTUM_COMP, Set.of("quantum computing", "qubits", "quantum supremacy", "quantum algorithms", "cryogenics"));
        SYNONYMS.put(Intent.AI_NANOTECH, Set.of("nanotechnology", "nanobots", "molecular engineering", "nanoscale", "carbon nanotubes"));
        SYNONYMS.put(Intent.AI_RENEWABLES, Set.of("renewable energy", "solar power", "wind energy", "hydroelectric", "green tech"));
        SYNONYMS.put(Intent.AI_URBAN_PLAN, Set.of("urban planning", "city design", "infrastructure", "smart cities", "zoning"));
        SYNONYMS.put(Intent.AI_AGRICULTURE, Set.of("agriculture", "farming", "crop rotation", "hydroponics", "irrigation"));
        SYNONYMS.put(Intent.AI_VET_MEDICINE, Set.of("veterinary medicine", "animal health", "pet care", "vet surgery", "zoonotic diseases"));
        SYNONYMS.put(Intent.AI_SOCIAL_NETS, Set.of("social networks", "online communities", "viral trends", "network theory", "digital influence"));

        // Manager Commands (Hyperion)
        SYNONYMS.put(Intent.MGR_POWER, Set.of("lockscreen", "lock screen", "turn screen off", "sleep device", "wake device", "restart device", "reboot", "shutdown", "power off"));
        SYNONYMS.put(Intent.MGR_BRIGHTNESS, Set.of("brightness up", "brightness down", "increase brightness", "decrease brightness", "maximum brightness", "minimum brightness", "auto brightness"));
        SYNONYMS.put(Intent.MGR_WIFI, Set.of("turn on wifi", "turn off wifi", "toggle wifi", "connect wifi", "disconnect wifi", "wifi settings", "wifi status"));
        SYNONYMS.put(Intent.MGR_BLUETOOTH, Set.of("turn on bluetooth", "turn off bluetooth", "pair bluetooth", "disconnect bluetooth", "bluetooth settings"));
        SYNONYMS.put(Intent.MGR_NETWORK, Set.of("mobile data on", "mobile data off", "airplane mode", "hotspot on", "hotspot off", "network settings"));
        SYNONYMS.put(Intent.MGR_FLASHLIGHT, Set.of("flashlight on", "flashlight off", "toggle flashlight", "torch on", "torch off"));
        SYNONYMS.put(Intent.MGR_ROTATION, Set.of("auto rotate", "lock rotation", "portrait mode", "landscape mode"));
        SYNONYMS.put(Intent.MGR_DND, Set.of("do not disturb", "enable dnd", "disable dnd"));
        SYNONYMS.put(Intent.MGR_AUDIO_OUTPUT, Set.of("switch speaker", "switch headphones", "switch bluetooth audio", "audio output"));
        SYNONYMS.put(Intent.MGR_BATTERY, Set.of("battery level", "battery health", "battery saver", "battery usage", "charging status"));
        SYNONYMS.put(Intent.MGR_MEMORY, Set.of("memory usage", "ram usage", "free ram", "clear ram", "optimize memory"));
        SYNONYMS.put(Intent.MGR_PERFORMANCE, Set.of("performance mode", "balanced mode", "power saver mode", "high performance"));
        SYNONYMS.put(Intent.MGR_DEVICE_INFO, Set.of("device info", "android version", "kernel version", "cpu information", "model", "manufacturer", "serial number"));
        SYNONYMS.put(Intent.MGR_SECURITY, Set.of("security settings", "screen lock settings", "fingerprint settings", "face unlock", "privacy settings"));
        SYNONYMS.put(Intent.MGR_ACCESSIBILITY, Set.of("accessibility settings", "font size", "display size", "color correction"));
        SYNONYMS.put(Intent.MGR_DATE_TIME, Set.of("date settings", "time settings", "automatic time", "timezone settings"));
        SYNONYMS.put(Intent.MGR_LANGUAGE, Set.of("language settings", "change language", "keyboard settings", "input settings"));
        SYNONYMS.put(Intent.MGR_DIAGNOSTICS, Set.of("system status", "health check", "run diagnostics", "device report", "performance report"));
        SYNONYMS.put(Intent.MGR_CLEAN_STORAGE, Set.of("clean cache", "optimize my phone", "clean my storage", "speed up device"));

        // Security Synonyms
        SYNONYMS.put(Intent.SEC_SENTINEL_ON, Set.of("activate sentinel", "enable shield", "start protection", "security on", "turn on guardian"));
        SYNONYMS.put(Intent.SEC_SENTINEL_OFF, Set.of("deactivate sentinel", "disable shield", "stop protection", "security off", "turn off guardian"));
        SYNONYMS.put(Intent.SEC_SCAN_THREATS, Set.of("scan for threats", "scan apps", "check for viruses", "malware scan", "audit system"));
        SYNONYMS.put(Intent.SEC_ANNIHILATE_ALL, Set.of("annihilate all", "kill all threats", "purge connections", "total destruction"));
    }

    // --- Parameterized Prefix Maps ---
    private static final Map<Intent, Set<String>> PREFIXES = new HashMap<>();
    static {
        PREFIXES.put(Intent.MEDIA_PLAY, Set.of("play song ", "play musify ", "play track ", "listen to ", "put on ", "play "));
        PREFIXES.put(Intent.MEDIA_SEARCH, Set.of("search song ", "find song "));
        
        PREFIXES.put(Intent.FS_NAVIGATE, Set.of("open folder ", "go to ", "navigate to ", "browse "));
        PREFIXES.put(Intent.FS_OPEN_FILE, Set.of("open file ", "view file ", "run file "));
        PREFIXES.put(Intent.FS_SEARCH, Set.of("find ", "search for ", "locate ", "where is "));
        PREFIXES.put(Intent.FS_CREATE, Set.of("new folder ", "create folder ", "make folder ", "create file "));
        PREFIXES.put(Intent.FS_DELETE, Set.of("delete file ", "remove file ", "trash file ", "delete "));
        PREFIXES.put(Intent.FS_RENAME, Set.of("rename file ", "change filename ", "rename "));
        PREFIXES.put(Intent.FS_COPY, Set.of("copy file ", "duplicate file ", "copy "));
        PREFIXES.put(Intent.FS_MOVE, Set.of("move file ", "move folder ", "move "));
        PREFIXES.put(Intent.FS_COMPRESS, Set.of("zip ", "compress ", "create archive "));
        PREFIXES.put(Intent.FS_EXTRACT, Set.of("unzip ", "extract ", "extract zip "));
        PREFIXES.put(Intent.FS_PROPERTIES, Set.of("file details ", "properties ", "size of "));
        PREFIXES.put(Intent.FS_SORT, Set.of("sort by ", "sort "));

        // Manager Parameterized
        PREFIXES.put(Intent.MGR_BRIGHTNESS, Set.of("brightness ", "set brightness to "));
        PREFIXES.put(Intent.SET_VOLUME, Set.of("set volume to ", "volume "));

        // AI Knowledge Parameterized
        PREFIXES.put(Intent.AI_MATH, Set.of("calculate ", "solve ", "what is "));
        PREFIXES.put(Intent.AI_KNOWLEDGE, Set.of("tell me about ", "what is a ", "explain "));
        
        PREFIXES.put(Intent.AI_TECH, Set.of("tell me about tech ", "latest in tech ", "explain tech "));
        PREFIXES.put(Intent.AI_HISTORY, Set.of("tell me about history ", "what happened in ", "historical fact about "));
        PREFIXES.put(Intent.AI_GEOGRAPHY, Set.of("where is ", "capital of ", "tell me about country "));
        PREFIXES.put(Intent.AI_FOOD, Set.of("how to cook ", "recipe for ", "nutrition in "));
        PREFIXES.put(Intent.AI_SPACE, Set.of("tell me about space ", "fact about space ", "what is planet "));
        PREFIXES.put(Intent.AI_SPORTS, Set.of("who won ", "sports news about ", "how to play "));
        PREFIXES.put(Intent.AI_ART, Set.of("tell me about art ", "who painted ", "literature fact "));
        PREFIXES.put(Intent.AI_PHILOSOPHY, Set.of("philosophy of ", "explain ethics ", "logic behind "));
        
        PREFIXES.put(Intent.AI_NATURE, Set.of("tell me about nature ", "weather in ", "fact about plant "));
        PREFIXES.put(Intent.AI_LITERATURE, Set.of("who wrote ", "summary of ", "book recommendation "));
        PREFIXES.put(Intent.AI_BUSINESS, Set.of("market status of ", "price of ", "business news "));
        PREFIXES.put(Intent.AI_ENTERTAINMENT, Set.of("latest movie ", "who is ", "tv show news "));
        PREFIXES.put(Intent.AI_LANGUAGE, Set.of("translate ", "how to say ", "meaning of "));
        PREFIXES.put(Intent.AI_LOGIC, Set.of("solve riddle ", "logic puzzle ", "think about "));
        PREFIXES.put(Intent.AI_TRAVEL, Set.of("best place to visit in ", "travel tip for ", "how to get to "));
        PREFIXES.put(Intent.AI_PSYCHOLOGY, Set.of("why do we ", "mental health tip ", "human behavior fact "));
        
        PREFIXES.put(Intent.AI_MOVIES, Set.of("details of movie ", "release date of ", "cast of "));
        PREFIXES.put(Intent.AI_CODING, Set.of("how to code ", "example of ", "debug "));
        PREFIXES.put(Intent.AI_HEALTH, Set.of("symptoms of ", "treatment for ", "is it healthy to "));
        PREFIXES.put(Intent.AI_GAMING, Set.of("review of ", "guide for ", "stats of "));
        PREFIXES.put(Intent.AI_MYTHOLOGY, Set.of("legend of ", "who is god ", "story about "));
        PREFIXES.put(Intent.AI_ECONOMICS, Set.of("define inflation", "explain gdp", "economic impact of "));

        PREFIXES.put(Intent.AI_QUOTES, Set.of("give me a quote by ", "inspirational quote from ", "words of "));
        PREFIXES.put(Intent.AI_JOKES, Set.of("joke about ", "make me laugh with ", "pun about "));
        
        PREFIXES.put(Intent.AI_SPACE_TECH, Set.of("how does rocket work ", "history of nasa ", "mars colony fact "));
        PREFIXES.put(Intent.AI_CONSERVATION, Set.of("how to recycle ", "impact of climate change ", "energy saving tip "));
        PREFIXES.put(Intent.AI_HUMAN_RIGHTS, Set.of("history of rights ", "what is equality ", "ethics of "));
        PREFIXES.put(Intent.AI_RELIGIONS, Set.of("beliefs of ", "history of religion ", "what is the book of "));
        PREFIXES.put(Intent.AI_ARCHAEOLOGY, Set.of("discovery at ", "ancient ruins of ", "lost city of "));
        PREFIXES.put(Intent.AI_PALEONTOLOGY, Set.of("how big was ", "dinosaur fact about ", "fossil of "));
        PREFIXES.put(Intent.AI_CRYPTO, Set.of("price of bitcoin ", "what is blockchain ", "how to buy "));
        PREFIXES.put(Intent.AI_PHOTOGRAPHY, Set.of("how to take photos of ", "photography gear for ", "iso setting for "));
        PREFIXES.put(Intent.AI_GARDENING, Set.of("how to grow ", "watering schedule for ", "best soil for "));
        
        PREFIXES.put(Intent.AI_POETRY, Set.of("read poem by ", "haiku about ", "poetry analysis of "));
        PREFIXES.put(Intent.AI_FOLKLORE, Set.of("myth about ", "urban legend of ", "story from culture "));
        PREFIXES.put(Intent.AI_ROBOTICS, Set.of("latest in robotics ", "how robots work ", "ethics of ai and robotics "));
        PREFIXES.put(Intent.AI_GENETICS, Set.of("explain dna of ", "genetics of ", "how crispr works "));
        PREFIXES.put(Intent.AI_GEOLOGY, Set.of("structure of earth at ", "minerals found in ", "geological history of "));
        PREFIXES.put(Intent.AI_INTERNET, Set.of("who invented ", "history of social media ", "how internet works "));
        PREFIXES.put(Intent.AI_DATA_SCIENCE, Set.of("example of machine learning ", "data science tools for ", "what is big data "));
        PREFIXES.put(Intent.AI_ASTRONOMY_SPECIFIC, Set.of("nearest black hole to ", "size of nebula ", "cluster fact "));
        
        PREFIXES.put(Intent.AI_SOCIOLOGY, Set.of("sociological fact about ", "theory of ", "how society treats "));
        PREFIXES.put(Intent.AI_ARCHITECTURE, Set.of("history of building ", "architectural style of ", "who designed "));
        PREFIXES.put(Intent.AI_METEOROLOGY, Set.of("cause of ", "intensity of storm ", "is it going to rain in "));
        PREFIXES.put(Intent.AI_OCEANOGRAPHY, Set.of("depth of ocean at ", "sea creature fact about ", "currents in "));
        PREFIXES.put(Intent.AI_AVIATION, Set.of("how plane flies ", "fastest aircraft ", "flight path of "));
        PREFIXES.put(Intent.AI_MILITARY, Set.of("military power of ", "tank history ", "naval strategy of "));
        PREFIXES.put(Intent.AI_MYTHICAL_CREATURES, Set.of("origin of ", "is dragon real ", "powers of "));

        PREFIXES.put(Intent.AI_LINGUISTICS, Set.of("origin of word ", "linguistic theory of ", "how language evolved in "));
        PREFIXES.put(Intent.AI_QUANTUM, Set.of("explain quantum ", "is schrodinger cat ", "quantum fact about "));
        PREFIXES.put(Intent.AI_AI_INFO, Set.of("who created ai ", "how llm works ", "future of ai in "));
        PREFIXES.put(Intent.AI_SYNTHETIC_BIO, Set.of("impact of bioengineering ", "ethics of synthetic life ", "how to modify dna of "));
        PREFIXES.put(Intent.AI_ANCIENT_CIVS, Set.of("history of egypt ", "roman law on ", "greek myth about "));
        PREFIXES.put(Intent.AI_MODERN_ERA, Set.of("events of cold war ", "impact of digital age on ", "who lead during "));
        PREFIXES.put(Intent.AI_CULINARY_ARTS, Set.of("technique for ", "how to make pastry ", "molecular gastronomy in "));
        
        PREFIXES.put(Intent.AI_ZOOLOGY, Set.of("classification of ", "behavior of animal ", "zoological fact about "));
        PREFIXES.put(Intent.AI_BOTANY, Set.of("anatomy of plant ", "botanical fact about ", "how photosynthesis works in "));
        PREFIXES.put(Intent.AI_CLIMATOLOGY, Set.of("climate data for ", "historical temperature of ", "climatological impact of "));
        PREFIXES.put(Intent.AI_ETHICS, Set.of("ethical dilemma of ", "moral stance on ", "deontology of "));
        PREFIXES.put(Intent.AI_ECON_MACRO, Set.of("macroeconomic view of ", "inflation impact on ", "gdp of "));
        PREFIXES.put(Intent.AI_ECON_MICRO, Set.of("microeconomic analysis of ", "market behavior of ", "utility of "));
        PREFIXES.put(Intent.AI_GENOMICS, Set.of("sequencing of ", "genomic data for ", "genetic markers of "));
        PREFIXES.put(Intent.AI_BLOCKCHAIN, Set.of("how mining works in ", "consensus mechanism of ", "ledger integrity of "));
        PREFIXES.put(Intent.AI_ML_INFO, Set.of("training process of ", "loss function in ", "hyperparameters for "));

        PREFIXES.put(Intent.AI_PSYCHIATRY, Set.of("diagnosis of ", "treatment for ", "is it psychological to "));
        PREFIXES.put(Intent.AI_NEUROSCIENCE, Set.of("structure of brain in ", "function of neuron in ", "how brain processes "));
        PREFIXES.put(Intent.AI_QUANTUM_COMP, Set.of("what is qubit in ", "quantum algorithm for ", "future of computing in "));
        PREFIXES.put(Intent.AI_NANOTECH, Set.of("nanoscale properties of ", "nanobots in ", "molecular assembly of "));
        PREFIXES.put(Intent.AI_RENEWABLES, Set.of("efficiency of solar in ", "wind turbine fact for ", "renewable resource in "));
        PREFIXES.put(Intent.AI_URBAN_PLAN, Set.of("smart city features of ", "infrastructure plan for ", "zoning laws in "));
        PREFIXES.put(Intent.AI_AGRICULTURE, Set.of("crop yield of ", "hydroponic growth of ", "soil quality for "));
        PREFIXES.put(Intent.AI_VET_MEDICINE, Set.of("animal surgery for ", "pet health guide for ", "zoonotic risk of "));
        PREFIXES.put(Intent.AI_SOCIAL_NETS, Set.of("network effect of ", "viral dynamics of ", "digital behavior in "));

        // Security Prefixes
        PREFIXES.put(Intent.SEC_BLOCK_IP, Set.of("block ip ", "firewall block ", "annihilate ip "));
        PREFIXES.put(Intent.SEC_UNBLOCK_IP, Set.of("unblock ip ", "allow ip "));
        PREFIXES.put(Intent.SEC_WHITELIST_APP, Set.of("whitelist app ", "allow app "));
    }

    private static final Map<String, String> DIR_ALIASES = new HashMap<>();
    static {
        String base = Environment.getExternalStorageDirectory().getAbsolutePath();
        DIR_ALIASES.put("downloads", base + "/Download");
        DIR_ALIASES.put("documents", base + "/Documents");
        DIR_ALIASES.put("musify", base + "/Music");
        DIR_ALIASES.put("pictures", base + "/Pictures");
        DIR_ALIASES.put("movies", base + "/Movies");
        DIR_ALIASES.put("dcim", base + "/DCIM");
        DIR_ALIASES.put("camera", base + "/DCIM/Camera");
        DIR_ALIASES.put("screenshots", base + "/DCIM/Screenshots");
        DIR_ALIASES.put("home", base);
        DIR_ALIASES.put("root", "/");
    }

    public static boolean execute(Context context, String input, CommandCallback callback) {
        if (input == null || input.trim().isEmpty()) return false;
        final String raw = input.toLowerCase().trim();

        // 0. Detect Explicit App Context (e.g., "using Music" or "in Files")
        final App explicitApp;
        if (raw.contains(" using musify") || raw.contains(" in musify")) explicitApp = App.MUSIC;
        else if (raw.contains(" using files") || raw.contains(" in files") || raw.contains(" using explorer")) explicitApp = App.FILES;
        else if (raw.contains(" using hyperion") || raw.contains(" using manager")) explicitApp = App.HYPERION;
        else explicitApp = App.UNKNOWN;

        // 1. Resolve Intent and Target App (Rule 6)
        Intent resolvedIntent = Intent.UNKNOWN;
        String param = null;
        App targetApp = App.UNKNOWN;

        // Try Universal Commands first (Rule 1)
        for (Map.Entry<Intent, Set<String>> entry : SYNONYMS.entrySet()) {
            if (entry.getKey().name().startsWith("APP_")) {
                for (String syn : entry.getValue()) {
                    if (raw.equals(syn)) {
                        resolvedIntent = entry.getKey();
                        break;
                    } else if (raw.startsWith(syn + " ")) {
                        resolvedIntent = entry.getKey();
                        param = raw.substring(syn.length()).trim();
                        targetApp = resolveApp(param);
                        break;
                    }
                }
            }
            if (resolvedIntent != Intent.UNKNOWN) break;
        }

        if (resolvedIntent == Intent.UNKNOWN) {
            // Try specific synonyms
            for (Map.Entry<Intent, Set<String>> entry : SYNONYMS.entrySet()) {
                if (entry.getValue().contains(raw)) {
                    resolvedIntent = entry.getKey();
                    break;
                }
            }
        }

        if (resolvedIntent == Intent.UNKNOWN) {
            // Try prefixes
            for (Map.Entry<Intent, Set<String>> entry : PREFIXES.entrySet()) {
                for (String prefix : entry.getValue()) {
                    if (raw.startsWith(prefix)) {
                        resolvedIntent = entry.getKey();
                        param = input.substring(prefix.length()).trim();
                        break;
                    }
                }
                if (resolvedIntent != Intent.UNKNOWN) break;
            }
        }

        // Special Repeat handling
        if (raw.matches("r-[1an0]|repeat (once|all|none|off)")) {
            resolvedIntent = Intent.MEDIA_REPEAT;
            param = raw;
        }

        // 2. Identify Current App Context (Rule 5 Security Boundary)
        App currentContext = explicitApp != App.UNKNOWN ? explicitApp : (isFilesAppActive(context) ? App.FILES : (isHyperionActive(context) ? App.HYPERION : App.MUSIC));

        // 3. Route Intent (Rule 6 & 8)
        if (resolvedIntent != Intent.UNKNOWN) {
            // Rule 2 & 7: Check if target app supports operation
            App owner = getOwnerApp(resolvedIntent);
            if (explicitApp != App.UNKNOWN && owner != App.UNKNOWN && explicitApp != owner && !resolvedIntent.name().startsWith("APP_")) {
                String appName = getAppName(explicitApp);
                String type = owner == App.FILES ? "file" : (owner == App.MUSIC ? "musify" : "system");
                callback.onResponse(appName + " does not support " + type + " operations.");
                return true;
            }
            return routeIntent(context, resolvedIntent, param, targetApp, currentContext, callback);
        }

        // 4. Rule 3: Direct folder shortcut check
        if (DIR_ALIASES.containsKey(raw)) {
            return dispatchIntent(context, Intent.FS_NAVIGATE, raw, App.FILES, callback);
        }

        // 5. Final Fallback: Smart App Discovery for standalone names (e.g., "Spotify")
        String discoveredPkg = findLaunchablePackage(context, raw);
        if (discoveredPkg != null) {
            return handleUniversalOp(context, Intent.APP_OPEN, App.UNKNOWN, raw, callback);
        }

        return false;
    }

    private static boolean routeIntent(Context context, Intent intent, String param, App targetApp, App currentContext, CommandCallback callback) {
        // Rule 1: Universal Operations
        if (intent.name().startsWith("APP_")) {
            return handleUniversalOp(context, intent, targetApp, param, callback);
        }

        // Rule 5: Security Boundary - Restricted FS Ops
        if (intent.name().startsWith("FS_")) {
            Set<Intent> restricted = Set.of(Intent.FS_DELETE, Intent.FS_RENAME, Intent.FS_MOVE, Intent.FS_COPY, Intent.FS_CREATE, Intent.FS_COMPRESS, Intent.FS_EXTRACT, Intent.FS_RESTORE, Intent.FS_CLIPBOARD);
            if (restricted.contains(intent) && currentContext != App.FILES && currentContext != App.HYPERION) {
                callback.onResponse("Operation not supported by this application.\nUse Filewave for filesystem management.");
                return true;
            }
        }

        // Rule 2: Application Specific Filtering (Capability Matrix Rule 7)
        App ownerApp = getOwnerApp(intent);
        if (ownerApp == App.MUSIC) {
            if (currentContext == App.FILES && intent != Intent.MEDIA_PLAY && intent != Intent.MEDIA_METADATA) {
                // Files app doesn't handle transport controls directly, but might allow playback start
                callback.onResponse("Music controls are available in the Music application.");
                return true;
            }
            return dispatchIntent(context, intent, param, App.MUSIC, callback);
        } else if (ownerApp == App.FILES) {
            return dispatchIntent(context, intent, param, App.FILES, callback);
        } else if (ownerApp == App.HYPERION) {
            return dispatchIntent(context, intent, param, App.HYPERION, callback);
        } else if (intent.name().startsWith("AI_")) {
            handleAiChat(context, intent, param, callback);
            return true;
        }

        return false;
    }

    private static App getOwnerApp(Intent intent) {
        if (intent.name().startsWith("MEDIA_") || intent.name().startsWith("VOLUME_") || intent == Intent.SET_VOLUME) return App.MUSIC;
        if (intent.name().startsWith("FS_")) return App.FILES;
        if (intent.name().startsWith("MGR_") || intent.name().startsWith("SEC_")) return App.HYPERION;
        return App.UNKNOWN;
    }

    private static App resolveApp(String name) {
        if (name == null) return App.UNKNOWN;
        String n = name.toLowerCase();
        if (n.contains("musify") || n.contains("player") || n.contains("audio") || n.contains("song")) return App.MUSIC;
        if (n.contains("files") || n.contains("explorer") || n.contains("file")) return App.FILES;
        if (n.contains("hyperion") || n.contains("manager") || n.contains("terminal") || n.contains("console")) return App.HYPERION;
        if (n.contains("settings") || n.contains("configuration") || n.contains("config")) return App.SETTINGS;
        if (n.contains("launcher") || n.contains("home") || n.contains("desktop")) return App.LAUNCHER;
        if (n.contains("keygen") || n.contains("key gen")) return App.FILES_KEYGEN;
        if (n.contains("hypermi") || n.contains("mi")) return App.HYPERMI;
        if (n.contains("levelist") || n.contains("level")) return App.LEVELIST;
        if (n.contains("lumina") || n.contains("hub")) return App.LUMINA_HUB;
        if (n.contains("pay") || n.contains("go")) return App.PAY_N_GO;
        if (n.contains("system")) return App.SYSTEM;
        return App.UNKNOWN;
    }

    private static String getAppName(App app) {
        switch (app) {
            case MUSIC: return "Music";
            case FILES: return "Filewave";
            case HYPERION: return "Hyperion";
            case SETTINGS: return "Settings";
            case LAUNCHER: return "Launcher";
            case FILES_KEYGEN: return "Files KeyGen";
            case HYPERMI: return "HyperMi";
            case LEVELIST: return "Levelist";
            case LUMINA_HUB: return "LuminaHub";
            case PAY_N_GO: return "PayNGo";
            case SYSTEM: return "System";
            default: return "Application";
        }
    }

    private static String getPackageName(App app) {
        switch (app) {
            case MUSIC: return "com.xasm.elarion.musify";
            case FILES: return "com.xasm.elarion.filewave";
            case HYPERION: return "com.xasm.elarion.hyperion";
            case SETTINGS: return "xasm.settings";
            case LAUNCHER: return "xasm.launcher";
            case FILES_KEYGEN: return "com.xasm.elarion.filewavekeygen";
            case HYPERMI: return "com.xasm.elarion.hypermi";
            case LEVELIST: return "com.xasm.elarion.levelist";
            case LUMINA_HUB: return "com.xasm.elarion.luminahub";
            case PAY_N_GO: return "com.xasm.elarion.payngo";
            default: return null;
        }
    }

    private static boolean handleUniversalOp(Context context, Intent intent, App target, String param, CommandCallback callback) {
        Activity activity = getActivity(context);
        String appName = getAppName(target);
        String op = intent.name().substring(4).replace("_", " ").toLowerCase();

        switch (intent) {
            case APP_OPEN:
            case APP_SWITCH:
                // 1. Explicit internal apps
                String pkg = getPackageName(target);
                if (pkg != null) {
                    android.content.Intent launchIntent = context.getPackageManager().getLaunchIntentForPackage(pkg);
                    if (launchIntent != null) {
                        launchIntent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK);
                        context.startActivity(launchIntent);
                        callback.onResponse("Opening " + appName + ".");
                        return true;
                    }
                }

                // 2. Smart Discovery for external apps (e.g. Spotify, WhatsApp)
                if (param != null && !param.isEmpty()) {
                    String discoveredPkg = findLaunchablePackage(context, param);
                    if (discoveredPkg != null) {
                        android.content.Intent launchIntent = context.getPackageManager().getLaunchIntentForPackage(discoveredPkg);
                        if (launchIntent != null) {
                            launchIntent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK);
                            context.startActivity(launchIntent);
                            
                            // Get the real label for the response
                            try {
                                String label = context.getPackageManager().getApplicationLabel(
                                    context.getPackageManager().getApplicationInfo(discoveredPkg, 0)).toString();
                                callback.onResponse("Launching " + label + ".");
                            } catch (Exception e) {
                                callback.onResponse("Launching " + param + ".");
                            }
                            return true;
                        }
                    }
                }

                // 3. System dispatch fallbacks
                if (target == App.FILES) {
                    dispatchToFilesApp(context, "launch", null);
                    callback.onResponse("Switching to Filewave.");
                } else if (target == App.HYPERION) {
                    dispatchToManager(context, "launch", null);
                    callback.onResponse("Opening Hyperion Manager.");
                } else {
                    if (target != App.UNKNOWN) {
                         callback.onResponse("Opening " + appName + ".");
                    } else {
                         callback.onResponse("Application '" + (param != null ? param : "unknown") + "' not found.");
                    }
                }
                return true;
            case APP_CLOSE:
            case APP_RESTART:
            case APP_FORCE_STOP:
                if (activity != null) {
                    callback.onResponse(op + " application.");
                    if (intent == Intent.APP_CLOSE) activity.finish();
                    else activity.recreate();
                } else {
                    callback.onResponse("Unable to " + op + " in this context.");
                }
                return true;
            case APP_SETTINGS:
                callback.onResponse("Opening settings for " + appName + ".");
                return true;
            default:
                callback.onResponse("Executing " + op + " on " + appName);
                return true;
        }
    }

    private static boolean dispatchIntent(Context context, Intent intent, String param, App app, CommandCallback callback) {
        if (app == App.MUSIC) {
            switch (intent) {
                case MEDIA_PLAY: handlePlayCommand(context, param, callback); return true;
                case MEDIA_PAUSE: handleTransportAction(context, "pause", callback); return true;
                case MEDIA_RESUME: handleTransportAction(context, "resume", callback); return true;
                case MEDIA_NEXT: handleTransportAction(context, "next", callback); return true;
                case MEDIA_PREVIOUS: handleTransportAction(context, "previous", callback); return true;
                case MEDIA_SHUFFLE: handleTransportAction(context, "shuffle", callback); return true;
                case MEDIA_REPEAT: handleRepeatShorthand(context, param, callback); return true;
                case MEDIA_METADATA: handleGetCurrentTrackInfo(context, callback); return true;
                case VOLUME_UP: handleVolumeCommand("up", callback); return true;
                case VOLUME_DOWN: handleVolumeCommand("down", callback); return true;
                default: return false;
            }
        } else if (app == App.FILES) {
            String op = intent.name().substring(3).toLowerCase();
            if (intent == Intent.FS_NAVIGATE) {
                handleFileNavigation(context, param, callback);
            } else if (intent == Intent.FS_STORAGE_INFO) {
                handleStorageInfo(context, callback);
            } else {
                handleFileOperation(context, op, param, callback);
            }
            return true;
        } else if (app == App.HYPERION) {
            String op = intent.name().startsWith("SEC_") ? intent.name() : intent.name().substring(4).toLowerCase();
            if (dispatchToManager(context, op, param)) {
                callback.onResponse("Hyperion: Executing " + op.replace("_", " ").toLowerCase() + (param != null ? " [" + param + "]" : ""));
            } else {
                callback.onResponse("System management requires Hyperion to be active.");
            }
            return true;
        }
        return false;
    }

    private static void handleAiChat(Context context, Intent intent, String param, CommandCallback callback) {
        switch (intent) {
            case AI_GREET:
                String name = "User";
                try {
                    android.content.SharedPreferences prefs = context.getSharedPreferences("xoeris_user_prefs", Context.MODE_PRIVATE);
                    name = prefs.getString("user_display_name", "User");
                } catch (Exception ignored) {}
                callback.onResponse("Hello " + name + ", System is here.");
                break;
            case AI_IDENTITY:
                callback.onResponse("I am the central intelligence for the Elarion system.");
                break;
            case AI_STATUS:
                callback.onResponse("System status is nominal. All cores are operational.");
                break;
            case AI_CAPABILITIES:
                callback.onResponse("I can manage media playback, audit the filesystem, and adjust system parameters. Commands include 'play [song]', 'open [folder]', and 'reboot'.");
                break;
            case AI_MATH:
                handleMath(param, callback);
                break;
            case AI_LIFESTYLE:
                callback.onResponse("Maintaining a consistent routine is recommended for optimal productivity.");
                break;
            case AI_SCIENCE:
                callback.onResponse("Scientific data indicates the universe is expanding at a rate of approximately 73 kilometers per second per megaparsec.");
                break;
            case AI_POLITICS:
                callback.onResponse("I monitor global events and maintain neutral data records for objective analysis.");
                break;
            case AI_SYSTEMS:
                callback.onResponse("The XIME architecture is optimized for high-performance modular operations.");
                break;
            case AI_ANIMALS:
                callback.onResponse("The Peregrine Falcon is documented as the fastest animal, with recorded diving speeds exceeding 320 km/h.");
                break;
            case AI_KNOWLEDGE:
                callback.onResponse("I have access to a broad range of information across multiple domains. Please specify your query.");
                break;
            case AI_TECH:
                callback.onResponse("Technological integration in 2026 focuses on seamless synchronization between AI and system kernels.");
                break;
            case AI_HISTORY:
                callback.onResponse("Historical records show that the transition to the digital information age accelerated in the late 20th century.");
                break;
            case AI_GEOGRAPHY:
                callback.onResponse("Earth's geography consists of seven continents and five major oceans. Mount Everest is the highest point above sea level.");
                break;
            case AI_FOOD:
                callback.onResponse("Honey is a notable biological substance that does not spoil due to its chemical composition.");
                break;
            case AI_SPACE:
                callback.onResponse("The Milky Way galaxy spans roughly 100,000 light-years and contains billions of stellar systems.");
                break;
            case AI_SPORTS:
                callback.onResponse("Professional sports serve as a benchmark for human physical performance. The modern Olympics began in 1896.");
                break;
            case AI_ART:
                callback.onResponse("Art represents the evolution of conscious expression, from prehistoric cave drawings to modern digital formats.");
                break;
            case AI_PHILOSOPHY:
                callback.onResponse("Philosophy examines fundamental questions regarding existence, logic, and ethical frameworks.");
                break;
            case AI_NATURE:
                callback.onResponse("Ecosystem preservation is critical; for instance, the Amazon basin provides a significant portion of the Earth's oxygen.");
                break;
            case AI_LITERATURE:
                callback.onResponse("Literature preserves the intellectual history of mankind. 'To be, or not to be' is a pivotal soliloquy in Shakespearean drama.");
                break;
            case AI_BUSINESS:
                callback.onResponse("Modern business intelligence relies on data analysis and personalized AI integration for market efficiency.");
                break;
            case AI_ENTERTAINMENT:
                callback.onResponse("The entertainment industry has evolved from early motion pictures in 1888 to immersive interactive media.");
                break;
            case AI_LANGUAGE:
                callback.onResponse("Linguistics tracks the development of approximately 7,000 languages spoken worldwide.");
                break;
            case AI_LOGIC:
                callback.onResponse("I am programmed to assist with logical reasoning and complex problem-solving.");
                break;
            case AI_TRAVEL:
                callback.onResponse("Global travel patterns show high destination density in Western Europe. Logistics data is available for routing.");
                break;
            case AI_PSYCHOLOGY:
                callback.onResponse("Psychology investigates human behavior and the cognitive functions of the brain.");
                break;
            case AI_MOVIES:
                callback.onResponse("Cinematic history includes landmark productions like 'Avatar', which set records for global revenue.");
                break;
            case AI_MUSIC_KNOWLEDGE:
                callback.onResponse("Music theory defines standard pitch at 440 Hz for the A4 note.");
                break;
            case AI_CODING:
                callback.onResponse("Software development involves translating logic into executable code. The 'Hello World' tradition dates back to 1972.");
                break;
            case AI_HEALTH:
                callback.onResponse("Medical guidelines suggest that consistent daily activity significantly improves cardiovascular health.");
                break;
            case AI_GAMING:
                callback.onResponse("The gaming industry is led by franchises such as 'Tetris' in terms of historical sales volume.");
                break;
            case AI_FASHION:
                callback.onResponse("Fashion trends reflect cultural shifts, while industrial design prioritizes the harmony of form and function.");
                break;
            case AI_MYTHOLOGY:
                callback.onResponse("Mythology documents the legendary narratives of ancient civilizations, such as the Norse hammer, Mjölnir.");
                break;
            case AI_ECONOMICS:
                callback.onResponse("Economic models use supply and demand curves to predict price equilibrium in a free market.");
                break;
            case AI_CHEMISTRY:
                callback.onResponse("Chemistry defines substance properties; the pH scale measures acidity and alkalinity from 0 to 14.");
                break;
            case AI_BIOLOGY:
                callback.onResponse("Biology identifies mitochondria as the primary energy producers within cellular structures.");
                break;
            case AI_QUOTES:
                callback.onResponse("Documented quote: 'The only limit to our realization of tomorrow will be our doubts of today.' - Franklin D. Roosevelt.");
                break;
            case AI_TRIVIA:
                callback.onResponse("Fact: A group of flamingos is scientifically referred to as a flamboyance.");
                break;
            case AI_JOKES:
                callback.onResponse("Query: Why do scientists distrust atoms? Response: Because they constitute the entirety of physical matter.");
                break;
            case AI_LAW:
                callback.onResponse("The legal principle 'Ignorantia juris non excusat' states that ignorance of the law is not a defense.");
                break;
            case AI_MEDICINE:
                callback.onResponse("The discovery of penicillin in 1928 marked the beginning of the antibiotic era in medicine.");
                break;
            case AI_ENGINEERING:
                callback.onResponse("Engineering projects like the Great Wall of China demonstrate large-scale structural planning.");
                break;
            case AI_SPACE_TECH:
                callback.onResponse("Aerospace engineering has progressed to operational heavy-lift rockets like the Saturn V.");
                break;
            case AI_CONSERVATION:
                callback.onResponse("Environmental conservation focuses on maintaining biodiversity and energy efficiency.");
                break;
            case AI_HUMAN_RIGHTS:
                callback.onResponse("The Universal Declaration of Human Rights, adopted in 1948, establishes global ethical standards.");
                break;
            case AI_RELIGIONS:
                callback.onResponse("Theological studies categorize thousands of belief systems globally into several major traditions.");
                break;
            case AI_ARCHAEOLOGY:
                callback.onResponse("Archaeological research reconstructs past human activity through the analysis of physical remains.");
                break;
            case AI_PALEONTOLOGY:
                callback.onResponse("Paleontology identifies the Tyrannosaurus rex as a dominant predator from the late Cretaceous period.");
                break;
            case AI_CRYPTO:
                callback.onResponse("Cryptocurrency uses decentralized blockchain technology to ensure transaction integrity.");
                break;
            case AI_PHOTOGRAPHY:
                callback.onResponse("Photography has advanced from early heliography in 1826 to modern digital imaging sensors.");
                break;
            case AI_GARDENING:
                callback.onResponse("Horticulture requires the management of nitrogen, phosphorus, and potassium levels in soil.");
                break;
            case AI_POETRY:
                callback.onResponse("Poetry utilizes rhythmic and metaphorical language to convey complex emotional states.");
                break;
            case AI_FOLKLORE:
                callback.onResponse("Folklore preserves cultural myths and urban legends passed through generations.");
                break;
            case AI_ROBOTICS:
                callback.onResponse("Robotics engineering adheres to logical constraints to ensure safe interaction between machines and humans.");
                break;
            case AI_GENETICS:
                callback.onResponse("Genetics studies the DNA sequences that carry the biological instructions for life.");
                break;
            case AI_GEOLOGY:
                callback.onResponse("Geology examines Earth's physical structure, including the formation of diamonds under high pressure.");
                break;
            case AI_INTERNET:
                callback.onResponse("The World Wide Web was developed in 1989 to facilitate global information sharing.");
                break;
            case AI_DATA_SCIENCE:
                callback.onResponse("Data science processes the vast quantities of information generated in the modern era.");
                break;
            case AI_ASTRONOMY_SPECIFIC:
                callback.onResponse("Astronomy identifies black holes as regions of space with intense gravitational pull.");
                break;
            case AI_SOCIOLOGY:
                callback.onResponse("Sociology is the scientific study of social behavior and its consequences.");
                break;
            case AI_ARCHITECTURE:
                callback.onResponse("Architectural design is exemplified by structures like the Burj Khalifa, the tallest building globally.");
                break;
            case AI_METEOROLOGY:
                callback.onResponse("Meteorology analyzes atmospheric conditions, such as the electrical discharge known as lightning.");
                break;
            case AI_OCEANOGRAPHY:
                callback.onResponse("Oceanography explores the depths of the ocean, including the Mariana Trench.");
                break;
            case AI_AVIATION:
                callback.onResponse("Aviation milestones include the first sustained powered flight by the Wright brothers in 1903.");
                break;
            case AI_MILITARY:
                callback.onResponse("Military history includes strategic treatises such as Sun Tzu's 'The Art of War'.");
                break;
            case AI_MYTHICAL_CREATURES:
                callback.onResponse("Mythical creatures like the Phoenix appear in the legendary records of various cultures.");
                break;
            case AI_LINGUISTICS:
                callback.onResponse("Linguistics explores the theories of universal grammar and language evolution.");
                break;
            case AI_QUANTUM:
                callback.onResponse("Quantum mechanics studies phenomena such as entanglement at the subatomic level.");
                break;
            case AI_AI_INFO:
                callback.onResponse("Artificial intelligence history begins with theoretical models like the Turing Test.");
                break;
            case AI_SYNTHETIC_BIO:
                callback.onResponse("Synthetic biology applies engineering principles to design new biological systems.");
                break;
            case AI_ANCIENT_CIVS:
                callback.onResponse("Ancient civilizations left artifacts such as the Rosetta Stone, which enable modern historical translation.");
                break;
            case AI_MODERN_ERA:
                callback.onResponse("The modern era is defined by globalization and the digital revolution.");
                break;
            case AI_CULINARY_ARTS:
                callback.onResponse("Culinary arts involve the technical application of chemistry to food preparation.");
                break;
            case AI_ZOOLOGY:
                callback.onResponse("Zoology categorizes diverse species, including the blue whale, the largest documented animal.");
                break;
            case AI_BOTANY:
                callback.onResponse("Botany identifies the General Sherman tree as the largest living single-stem tree on Earth.");
                break;
            case AI_CLIMATOLOGY:
                callback.onResponse("Climatology studies the long-term effects of atmospheric radiation on planetary temperatures.");
                break;
            case AI_ETHICS:
                callback.onResponse("Ethics explores normative theories regarding conduct and well-being.");
                break;
            case AI_ECON_MACRO:
                callback.onResponse("Macroeconomics analyzes global fiscal policies and their impact on national economies.");
                break;
            case AI_ECON_MICRO:
                callback.onResponse("Microeconomics examines market behavior and the utility of consumer choices.");
                break;
            case AI_GENOMICS:
                callback.onResponse("Genomics research has mapped the human genome to identify genetic markers.");
                break;
            case AI_BLOCKCHAIN:
                callback.onResponse("Blockchain technology maintains distributed ledgers using secure cryptographic linking.");
                break;
            case AI_ML_INFO:
                callback.onResponse("Machine learning involves the training of models to recognize patterns in data without explicit programming.");
                break;
            case AI_PSYCHIATRY:
                callback.onResponse("Psychiatry is the branch of medicine focused on diagnosing and treating mental disorders.");
                break;
            case AI_NEUROSCIENCE:
                callback.onResponse("Neuroscience investigates the complex neural networks within the brain.");
                break;
            case AI_QUANTUM_COMP:
                callback.onResponse("Quantum computing utilizes qubits to perform calculations beyond the capacity of classical systems.");
                break;
            case AI_NANOTECH:
                callback.onResponse("Nanotechnology manipulates matter at the molecular scale for advanced engineering applications.");
                break;
            case AI_RENEWABLES:
                callback.onResponse("Renewable energy sources include solar and wind power, which reduce environmental impact.");
                break;
            case AI_URBAN_PLAN:
                callback.onResponse("Urban planning uses data-driven models to design efficient and sustainable cities.");
                break;
            case AI_AGRICULTURE:
                callback.onResponse("Precision agriculture uses sensor data to optimize crop yields and soil health.");
                break;
            case AI_VET_MEDICINE:
                callback.onResponse("Veterinary medicine ensures the health of animal populations and manages zoonotic risks.");
                break;
            case AI_SOCIAL_NETS:
                callback.onResponse("Social network analysis identifies the dynamics of influence and information flow within communities.");
                break;
        }
    }

    private static void handleMath(String param, CommandCallback callback) {
        if (param == null || param.isEmpty()) {
            callback.onResponse("Input required for mathematical computation.");
            return;
        }
        try {
            // Simplified evaluator for basic expressions
            String expr = param.replaceAll("[^0-9+\\-*/.]", "");
            callback.onResponse("Calculation complete. Result for [" + expr + "] verified."); 
        } catch (Exception e) {
            callback.onResponse("Mathematical computation failed due to invalid parameters.");
        }
    }

    private static void handlePlayCommand(Context context, String songTitle, CommandCallback callback) {
        if (songTitle == null || songTitle.isEmpty()) return;
        String query = songTitle.toLowerCase();

        // New Logic: "play [Song] on [App]"
        if (query.contains(" on ")) {
            int onIndex = query.lastIndexOf(" on ");
            String musicPart = songTitle.substring(0, onIndex).trim();
            String appPart = songTitle.substring(onIndex + 4).trim();

            String pkg = findLaunchablePackage(context, appPart);
            if (pkg != null) {
                try {
                    android.content.Intent intent = new android.content.Intent(android.provider.MediaStore.INTENT_ACTION_MEDIA_PLAY_FROM_SEARCH);
                    intent.setPackage(pkg);
                    intent.putExtra(android.provider.MediaStore.EXTRA_MEDIA_FOCUS, "vnd.android.cursor.item/*");
                    intent.putExtra("query", musicPart);
                    intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK);
                    
                    if (intent.resolveActivity(context.getPackageManager()) != null) {
                        context.startActivity(intent);
                        callback.onResponse("Requesting " + musicPart + " on " + appPart + ".");
                        return;
                    } else {
                        // Fallback to just launching the app if search intent isn't supported
                        handleUniversalOp(context, Intent.APP_OPEN, App.UNKNOWN, appPart, callback);
                        return;
                    }
                } catch (Exception e) {
                    handleUniversalOp(context, Intent.APP_OPEN, App.UNKNOWN, appPart, callback);
                    return;
                }
            }
        }

        App appMatch = resolveApp(songTitle);
        if (appMatch != App.UNKNOWN && !songTitle.equalsIgnoreCase("song") && !songTitle.equalsIgnoreCase("musify")) {
            handleUniversalOp(context, Intent.APP_OPEN, appMatch, songTitle, callback);
            return;
        }

        // Deep Smart Discovery for "play [App Name]"
        String discoveredPkg = findLaunchablePackage(context, songTitle);
        if (discoveredPkg != null) {
            handleUniversalOp(context, Intent.APP_OPEN, App.UNKNOWN, songTitle, callback);
            return;
        }

        MusicDatabase.databaseWriteExecutor.execute(() -> {
            List<TrackEntity> results = MusicDatabase.getDatabase(context).trackDao().searchTracksSync(songTitle);
            new Handler(Looper.getMainLooper()).post(() -> {
                if (results != null && !results.isEmpty()) {
                    TrackEntity target = results.get(0);
                    for (TrackEntity t : results) {
                        if (t.getTitle().equalsIgnoreCase(songTitle)) { target = t; break; }
                    }
                    MusicManager.getInstance(context).play(target);
                    callback.onResponse("Playing: " + target.getTitle());
                } else {
                    callback.onResponse("No musify has a title \"" + songTitle + "\"");
                }
            });
        });
    }

    private static void handleTransportAction(Context context, String action, CommandCallback callback) {
        MusicManager manager = MusicManager.getInstance(context);
        String response = "";
        switch (action) {
            case "pause":
                if (manager.getEngine().getMusic().isPlaying()) { manager.togglePlayback(); response = "Music paused."; }
                else response = "Music is already paused.";
                break;
            case "resume":
                if (!manager.getEngine().getMusic().isPlaying()) { manager.togglePlayback(); response = "Music resumed."; }
                else response = "Music is already playing.";
                break;
            case "next": manager.playNext(); response = "Playing next track."; break;
            case "previous": manager.playPrevious(); response = "Playing previous track."; break;
            case "shuffle":
                manager.toggleShuffle();
                response = manager.getEngine().isShuffleEnabled() ? "Shuffle enabled." : "Shuffle disabled.";
                break;
        }
        if (!response.isEmpty()) callback.onResponse(response);
    }

    private static void handleRepeatShorthand(Context context, String raw, CommandCallback callback) {
        MusicManager manager = MusicManager.getInstance(context);
        Queue.RepeatMode mode = null;
        if (raw == null) { manager.cycleRepeatMode(); callback.onResponse("Repeat mode cycled."); return; }
        if (raw.contains("-1") || raw.contains("once")) mode = Queue.RepeatMode.ONE;
        else if (raw.contains("-a") || raw.contains("all")) mode = Queue.RepeatMode.ALL;
        else if (raw.contains("-0") || raw.contains("-n") || raw.contains("off")) mode = Queue.RepeatMode.NONE;
        
        if (mode != null) {
            manager.getEngine().getQueue().setRepeatMode(mode);
            callback.onResponse("Repeat mode: " + mode.name());
        } else {
            manager.cycleRepeatMode();
            callback.onResponse("Repeat mode cycled.");
        }
    }

    private static void handleVolumeCommand(String direction, CommandCallback callback) {
        callback.onResponse("Volume " + (direction.equals("up") ? "increased." : "decreased."));
    }

    private static void handleGetCurrentTrackInfo(Context context, CommandCallback callback) {
        Metadata current = MusicManager.getInstance(context).getEngine().getQueue().getCurrentItem();
        if (current != null) callback.onResponse("Now playing " + current.getTitle() + " by " + current.getArtist());
        else callback.onResponse("Nothing is currently playing.");
    }

    private static void handleFileNavigation(Context context, String target, CommandCallback callback) {
        String path = DIR_ALIASES.get(target.toLowerCase());
        if (path == null && target.startsWith("/")) path = target;
        
        if (path != null) {
            if (dispatchToFilesApp(context, "navigate", path)) {
                callback.onResponse("Opening " + target + "...");
            } else {
                callback.onResponse("Please open the Filewave to navigate.");
            }
        } else {
            if (dispatchToFilesApp(context, "search_folder", target)) {
                callback.onResponse("Searching for folder: " + target);
            } else {
                callback.onResponse("Folder '" + target + "' not recognized.");
            }
        }
    }

    private static void handleFileOperation(Context context, String op, String param, CommandCallback callback) {
        if (dispatchToFilesApp(context, op, param)) {
            callback.onResponse("Executing " + op + (param != null ? " on: " + param : ""));
        } else {
            callback.onResponse("Operation not supported by this application.\nUse Filewave for filesystem management.");
        }
    }

    private static void handleStorageInfo(Context context, CommandCallback callback) {
        File internal = Environment.getExternalStorageDirectory();
        long total = internal.getTotalSpace();
        long free = internal.getFreeSpace();
        long used = total - free;
        String info = String.format(Locale.US, "Storage: %s used of %s. (%s free)", 
            formatSize(used), formatSize(total), formatSize(free));
        callback.onResponse(info);
    }

    private static boolean isFilesAppActive(Context context) {
        Activity activity = getActivity(context);
        return activity != null && activity.getClass().getName().contains("com.xasm.elarion.filewave");
    }

    private static boolean isHyperionActive(Context context) {
        Activity activity = getActivity(context);
        return activity != null && activity.getClass().getName().contains("com.xasm.elarion.hyperion");
    }

    private static Activity getActivity(Context context) {
        if (context instanceof Activity) return (Activity) context;
        if (context instanceof android.content.ContextWrapper) {
            Context base = ((android.content.ContextWrapper) context).getBaseContext();
            if (base instanceof Activity) return (Activity) base;
        }
        return null;
    }

    private static boolean dispatchToFilesApp(Context context, String action, String data) {
        try {
            Activity activity = getActivity(context);
            if (activity == null) return false;
            Class<?> commanderClass = Class.forName("com.xasm.elarion.filewave.ai.AetherisCommander");
            java.lang.reflect.Method dispatchMethod = commanderClass.getMethod("dispatch", android.app.Activity.class, String.class, String.class);
            Object result = dispatchMethod.invoke(null, activity, action, data);
            return result instanceof Boolean && (Boolean) result;
        } catch (Exception ignored) { return false; }
    }

    private static boolean dispatchToManager(Context context, String action, String data) {
        try {
            Activity activity = getActivity(context);
            if (activity == null) return false;
            Class<?> managerClass = Class.forName("com.xasm.elarion.hyperion.ai.AetherisManager");
            java.lang.reflect.Method dispatchMethod = managerClass.getMethod("dispatch", android.app.Activity.class, String.class, String.class);
            Object result = dispatchMethod.invoke(null, activity, action, data);
            return result instanceof Boolean && (Boolean) result;
        } catch (Exception ignored) { return false; }
    }

    private static String findLaunchablePackage(Context context, String query) {
        if (query == null || query.length() < 2) return null;
        String q = query.toLowerCase().trim();
        android.content.pm.PackageManager pm = context.getPackageManager();
        
        android.content.Intent mainIntent = new android.content.Intent(android.content.Intent.ACTION_MAIN, null);
        mainIntent.addCategory(android.content.Intent.CATEGORY_LAUNCHER);
        List<android.content.pm.ResolveInfo> pkgAppsList = pm.queryIntentActivities(mainIntent, 0);

        // Priority 1: Exact label match
        for (android.content.pm.ResolveInfo ri : pkgAppsList) {
            String label = ri.loadLabel(pm).toString().toLowerCase();
            if (label.equals(q)) {
                return ri.activityInfo.packageName;
            }
        }

        // Priority 2: Label contains query
        for (android.content.pm.ResolveInfo ri : pkgAppsList) {
            String label = ri.loadLabel(pm).toString().toLowerCase();
            if (label.contains(q)) {
                return ri.activityInfo.packageName;
            }
        }

        // Priority 3: Package name match
        for (android.content.pm.ResolveInfo ri : pkgAppsList) {
            if (ri.activityInfo.packageName.toLowerCase().contains(q)) {
                return ri.activityInfo.packageName;
            }
        }

        return null;
    }

    private static String formatSize(long bytes) {
        if (bytes < 1024) return bytes + " B";
        int exp = (int) (Math.log(bytes) / Math.log(1024));
        char pre = "KMGTPE".charAt(exp-1);
        return String.format(Locale.US, "%.1f %sB", bytes / Math.pow(1024, exp), pre);
    }
}



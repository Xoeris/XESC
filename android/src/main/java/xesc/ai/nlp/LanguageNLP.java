package xesc.ai.nlp;

import android.content.Context;
import xesc.ai.verbate.IndonesianWordsVerbate;
import xesc.ai.verbate.EnglishWordsVerbate;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class LanguageNLP {

    private static final Map<String, String[]> LATIN_LANGUAGES = new HashMap<>();

    /**
     * How clearly a title has to point at one language.
     *
     * <p>The two dictionaries hold the same words with opposite weights, so
     * the score of a title is the sum of how much more one language uses its
     * words than the other. A title that sits in between - a name, an
     * abbreviation, a word both languages use - has no score at all, and one
     * that is only just leaning one way is not evidence.
     */
    private static final double MIN_SCORE = 0.35;

    static {
        LATIN_LANGUAGES.put("Spanish", new String[]{"de", "la", "el", "en", "los", "las", "con", "por", "para", "que", "del", "un", "una", "es", "se", "no", "te", "mi", "tu", "yo", "me", "amor", "vida", "corazon", "noche", "luna", "cielo", "fuego", "alma"});
        LATIN_LANGUAGES.put("Portuguese", new String[]{"do", "da", "em", "os", "as", "com", "por", "para", "que", "uma", "ele", "ela", "nos", "vocé", "voce", "meu", "minha", "seu", "sua", "amor", "vida", "coracao", "noite", "lua", "ceu", "fogo", "alma", "nao"});
        LATIN_LANGUAGES.put("French", new String[]{"de", "la", "le", "les", "des", "en", "et", "du", "au", "aux", "je", "tu", "il", "elle", "nous", "vous", "ils", "elles", "mon", "ma", "amour", "nuit", "coeur", "feu", "ciel", "vie", "ame", "pas", "plus", "moi"});
        LATIN_LANGUAGES.put("German", new String[]{"der", "die", "das", "ein", "eine", "und", "ist", "ich", "du", "er", "sie", "es", "wir", "ihr", "mein", "dein", "sein", "kein", "nicht", "liebe", "nacht", "herz", "feuer", "himmel", "leben", "seele", "auch", "aber"});
        LATIN_LANGUAGES.put("Italian", new String[]{"di", "il", "la", "le", "gli", "in", "con", "per", "che", "un", "una", "io", "tu", "lui", "lei", "noi", "voi", "loro", "mio", "mia", "amore", "notte", "cuore", "fuoco", "cielo", "vita", "anima", "anche", "sono"});
        LATIN_LANGUAGES.put("Tagalog", new String[]{"ang", "ng", "sa", "na", "at", "ay", "ko", "mo", "ka", "nang", "para", "kung", "pero", "kaya", "lang", "yung", "pag", "pa", "siya", "niya", "ito", "iyon", "doon", "dito", "ako", "ikaw", "tayo", "kami", "sila", "mahal", "puso", "gabi", "umaga", "buhay", "mundo"});
    }

    public LanguageNLP(Context context) {
        IndonesianWordsVerbate.init(context);
        EnglishWordsVerbate.init(context);
    }

    public String detect(String text) {
        if (text == null || text.trim().isEmpty()) return "English";

        // Step 1: Script & Vietnamese Detection
        boolean hasHan = false;
        boolean hasKana = false;

        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            // Korean
            if ((c >= 0xAC00 && c <= 0xD7A3) || (c >= 0x1100 && c <= 0x11FF) || (c >= 0x3130 && c <= 0x318F)) return "Korean";
            // Thai
            if (c >= 0x0E00 && c <= 0x0E7F) return "Thai";
            // Russian (Cyrillic)
            if (c >= 0x0400 && c <= 0x04FF) return "Russian";
            // Arabic
            if (c >= 0x0600 && c <= 0x06FF) return "Arabic";
            // Hindi (Devanagari)
            if (c >= 0x0900 && c <= 0x097F) return "Hindi";
            
            // Vietnamese specific characters (check for combined characters too)
            if ("đĐưƯơƠấẤếẾộỘ".indexOf(c) != -1) return "Vietnamese";

            // CJK
            if (c >= 0x4E00 && c <= 0x9FFF) hasHan = true;
            if ((c >= 0x3040 && c <= 0x309F) || (c >= 0x30A0 && c <= 0x30FF)) hasKana = true;
        }

        if (hasKana) return "Japanese";
        if (hasHan) return "Chinese";

        // Step 2: Latin Keyword Scoring
        String lower = text.toLowerCase(java.util.Locale.ROOT);
        String[] tokens = lower.split("[^a-z]+");
        Set<String> words = new HashSet<>();
        for (String t : tokens) {
            if (!t.isEmpty()) words.add(t);
        }

        if (words.isEmpty()) return "English";

        // Wait for background loading if not ready (max 2 seconds)
        if (!IndonesianWordsVerbate.isInitialized() || !EnglishWordsVerbate.isInitialized()) {
            IndonesianWordsVerbate.waitReady(2000);
            EnglishWordsVerbate.waitReady(2000);
        }

        String bestLanguage = "English";
        double bestScore = 0;

        // Score Indonesian (Weighted)
        double idScore = scoreAgainst(tokens, IndonesianWordsVerbate.getWeights());
        if (idScore > bestScore) {
            bestScore = idScore;
            bestLanguage = "Indonesian";
        }

        // Score English (Weighted)
        double enScore = scoreAgainst(tokens, EnglishWordsVerbate.getWeights());
        if (enScore > bestScore) {
            bestScore = enScore;
            bestLanguage = "English";
        }

        // Score the other Latin languages.
        //
        // These only have a list of common words to go by, while Indonesian
        // and English have a dictionary of every word with a weight. A title
        // like "In Your Eyes" scores one out of three for Italian - the same
        // as a real Indonesian match - and because the other languages are
        // held in a map, which of them won a tie came down to the order the
        // map happened to be in. That is how a handful of songs ended up in
        // languages the library does not have.
        //
        // So another language has to agree with itself: at least two of its
        // words, and the dictionaries must have nothing to say about the
        // title. A title that the dictionaries explain belongs to the
        // language they explain it in - "Viva La Vida" is two words that
        // Spanish uses all the time, but the English dictionary is the one
        // that has something to say about it.
        int bestMatches = 0;
        String otherLanguage = null;
        double otherScore = 0;
        for (Map.Entry<String, String[]> entry : LATIN_LANGUAGES.entrySet()) {
            int matches = 0;
            for (String keyword : entry.getValue()) {
                if (words.contains(keyword)) matches++;
            }
            double score = (double) matches / Math.max(tokens.length, 1);
            if (matches > bestMatches || (matches == bestMatches && score > otherScore)) {
                bestMatches = matches;
                otherScore = score;
                otherLanguage = entry.getKey();
            }
        }
        if (otherLanguage != null && bestMatches >= 2 && bestScore < MIN_SCORE) {
            return otherLanguage;
        }

        // A title that points at no language in particular is English. It is
        // what a title with a name in it looks like, and it is the language
        // the library falls back to.
        return bestScore >= MIN_SCORE ? bestLanguage : "English";
    }

    private double scoreAgainst(String[] tokens, Map<String, Double> weights) {
        double score = 0;
        for (String token : tokens) {
            score += weights.getOrDefault(token.toUpperCase(), 0.0);
        }
        return score / Math.max(tokens.length, 1);
    }
}

package xesc.ai.aetheris;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.speech.tts.TextToSpeech;
import android.util.Log;

import java.util.ArrayList;
import java.util.Locale;

public class VoiceEngineAetheris {
    private static final String TAG = "VOICE_ENGINE_AETHERIS";

    private final Context context;
    private SpeechRecognizer speechRecognizer;
    private TextToSpeech tts;
    private VoiceListener listener;
    private boolean isListening = false;
    private boolean isTtsReady = false;

    public interface VoiceListener {
        void onSpeechResult(String text);
        void onSpeechError(String error);
        void onListeningStarted();
        void onListeningStopped();
    }

    public VoiceEngineAetheris(Context context) {
        this.context = context;
        initTts();
    }

    public void setListener(VoiceListener listener) {
        this.listener = listener;
    }

    private void initTts() {
        tts = new TextToSpeech(context, status -> {
            if (status == TextToSpeech.SUCCESS) {
                int result = tts.setLanguage(Locale.US);
                if (result != TextToSpeech.LANG_MISSING_DATA && result != TextToSpeech.LANG_NOT_SUPPORTED) {
                    isTtsReady = true;
                    tts.setPitch(0.8f); 
                    tts.setSpeechRate(1.1f);
                }
            }
        });
    }

    private boolean isHotwordMode = false;
    private java.util.List<String> activeHotwords = new java.util.ArrayList<>();

    public void setHotwords(java.util.List<String> hotwords) {
        this.activeHotwords = hotwords;
    }

    public void setHotword(String hotword) {
        if (activeHotwords == null) activeHotwords = new java.util.ArrayList<>();
        activeHotwords.clear();
        activeHotwords.add(hotword);
    }

    public void startHotwordDetection() {
        isHotwordMode = true;
        startListening();
    }

    public void startListening() {
        if (isListening) return;

        if (speechRecognizer == null) {
            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context);
            speechRecognizer.setRecognitionListener(new RecognitionListener() {
                @Override public void onReadyForSpeech(Bundle params) { if (listener != null) listener.onListeningStarted(); }
                @Override public void onBeginningOfSpeech() { isListening = true; }
                @Override public void onRmsChanged(float rmsdB) {}
                @Override public void onBufferReceived(byte[] buffer) {}
                @Override public void onEndOfSpeech() { 
                    isListening = false; 
                    if (listener != null) listener.onListeningStopped(); 
                }
                @Override public void onError(int error) {
                    isListening = false;
                    String message = getErrorText(error);
                    if (listener != null) {
                        listener.onSpeechError(message);
                        listener.onListeningStopped();
                    }
                    // In hotword mode, we restart on error (like timeout)
                    if (isHotwordMode) {
                        new Handler(Looper.getMainLooper()).postDelayed(() -> startListening(), 500);
                    }
                }
                @Override public void onResults(Bundle results) {
                    ArrayList<String> matches = results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                    if (matches != null && !matches.isEmpty()) {
                        String text = matches.get(0).toLowerCase();
                        if (isHotwordMode) {
                            String match = null;
                            for (String hw : activeHotwords) {
                                if (text.contains(hw.toLowerCase())) {
                                    match = hw;
                                    break;
                                }
                            }

                            if (match != null) {
                                isHotwordMode = false; // Switch to command mode
                                if (listener != null) listener.onSpeechResult(match);
                            } else {
                                // Keep listening for hotword
                                startListening();
                            }
                        } else {
                            if (listener != null) listener.onSpeechResult(matches.get(0));
                        }
                    } else if (isHotwordMode) {
                        startListening();
                    }
                }
                @Override public void onPartialResults(Bundle partialResults) {
                    if (isHotwordMode) {
                        ArrayList<String> matches = partialResults.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                        if (matches != null && !matches.isEmpty()) {
                            String text = matches.get(0).toLowerCase();
                            for (String hw : activeHotwords) {
                                if (text.contains(hw.toLowerCase())) {
                                    speechRecognizer.stopListening();
                                    isHotwordMode = false;
                                    if (listener != null) listener.onSpeechResult(hw);
                                    return;
                                }
                            }
                        }
                    }
                }
                @Override public void onEvent(int eventType, Bundle params) {}
            });
        }

        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault());
        intent.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1);

        speechRecognizer.startListening(intent);
    }

    public void stopListening() {
        if (speechRecognizer != null) {
            speechRecognizer.stopListening();
            isListening = false;
        }
    }

    public void speak(String text) {
        if (isTtsReady && tts != null) {
            tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "AETHERIS_TTS_" + System.currentTimeMillis());
        }
    }

    public void shutdown() {
        if (speechRecognizer != null) {
            speechRecognizer.destroy();
        }
        if (tts != null) {
            tts.stop();
            tts.shutdown();
        }
    }

    private String getErrorText(int errorCode) {
        switch (errorCode) {
            case SpeechRecognizer.ERROR_AUDIO: return "Audio recording error";
            case SpeechRecognizer.ERROR_CLIENT: return "Client side error";
            case SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS: return "Insufficient permissions";
            case SpeechRecognizer.ERROR_NETWORK: return "Network error";
            case SpeechRecognizer.ERROR_NETWORK_TIMEOUT: return "Network timeout";
            case SpeechRecognizer.ERROR_NO_MATCH: return "No match found";
            case SpeechRecognizer.ERROR_RECOGNIZER_BUSY: return "Recognition service busy";
            case SpeechRecognizer.ERROR_SERVER: return "Server error";
            case SpeechRecognizer.ERROR_SPEECH_TIMEOUT: return "No speech input";
            default: return "Unknown error";
        }
    }
}


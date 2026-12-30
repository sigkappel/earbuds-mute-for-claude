package dev.mictoggle;

import android.content.Context;
import android.media.AudioAttributes;
import android.os.Bundle;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;

import java.util.Locale;

/** Says "Mic on" or "Mic off". Plays through the connected headphones. */
final class Speaker {
    private static TextToSpeech tts;
    private static boolean ready = false;
    private static String pending;
    private static Runnable pendingDone;
    private static Context appContext;

    static synchronized void say(Context c, String text, Runnable done) {
        appContext = c.getApplicationContext();
        if (tts == null) {
            pending = text;
            pendingDone = done;
            tts = new TextToSpeech(c.getApplicationContext(), status -> {
                synchronized (Speaker.class) {
                    if (status != TextToSpeech.SUCCESS) {
                        tts = null;
                        if (pendingDone != null) pendingDone.run();
                        pendingDone = null;
                        return;
                    }
                    ready = true;
                    tts.setLanguage(Locale.getDefault());
                    // Media usage follows the media volume, plays in silent mode and goes to the Bluetooth headphones.
                    tts.setAudioAttributes(new AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build());
                    speakNow(pending, pendingDone);
                    pending = null;
                    pendingDone = null;
                }
            });
            return;
        }
        if (!ready) {
            pending = text; // the newest state wins
            if (pendingDone != null && pendingDone != done) pendingDone.run();
            pendingDone = done;
            return;
        }
        speakNow(text, done);
    }

    private static void speakNow(String text, Runnable done) {
        tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
            @Override
            public void onStart(String id) {
            }

            @Override
            public void onDone(String id) {
                if (done != null) done.run();
            }

            @Override
            public void onError(String id) {
                if (done != null) done.run();
            }
        });
        // In a call (phone or voice app), media sound is held back, so speak on the call audio path.
        android.media.AudioManager am = appContext.getSystemService(android.media.AudioManager.class);
        int mode = am.getMode();
        boolean inCall = mode == android.media.AudioManager.MODE_IN_CALL
                || mode == android.media.AudioManager.MODE_IN_COMMUNICATION;
        tts.setAudioAttributes(new AudioAttributes.Builder()
                .setUsage(inCall ? AudioAttributes.USAGE_VOICE_COMMUNICATION : AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build());
        Bundle params = new Bundle();
        params.putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1.0f);
        // QUEUE_FLUSH: a fast second press cuts off the first prompt.
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, params, String.valueOf(System.nanoTime()));
    }

    private Speaker() {
    }
}

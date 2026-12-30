package dev.mictoggle;

import android.content.Context;
import android.os.VibrationEffect;
import android.os.VibratorManager;

final class Notify {
    /** Two buzzes = Claude muted. One buzz = Claude listening. */
    static void buzz(Context c, boolean muted) {
        VibrationEffect e = muted
                ? VibrationEffect.createWaveform(new long[]{0, 150, 120, 150}, -1)
                : VibrationEffect.createOneShot(200, VibrationEffect.DEFAULT_AMPLITUDE);
        c.getSystemService(VibratorManager.class).getDefaultVibrator().vibrate(e);
    }

    private Notify() {
    }
}

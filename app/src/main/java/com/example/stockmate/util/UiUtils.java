package com.example.stockmate.util;

import android.app.Activity;
import android.view.View;

import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.text.NumberFormat;
import java.util.Locale;

/**
 * Shared UI and formatting helper methods.
 */
public class UiUtils {

    private UiUtils() {}

    /**
     * With targetSdk 35+, the app runs edge-to-edge, so content can overlap
     * the status bar or navigation bar. This method applies system bar and IME
     * insets as padding. Call after setContentView().
     */
    public static void applySystemBarsPadding(Activity activity) {
        View content = activity.findViewById(android.R.id.content);
        ViewCompat.setOnApplyWindowInsetsListener(content, (v, insets) -> {
            Insets bars = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });
    }

    /** Example output: "Rp 15.000" */
    public static String formatRupiah(double value) {
        NumberFormat nf = NumberFormat.getNumberInstance(Locale.forLanguageTag("id-ID"));
        nf.setMaximumFractionDigits(2);
        return "Rp " + nf.format(value);
    }
}

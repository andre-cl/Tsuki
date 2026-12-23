package com.limelight.ui;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.view.inputmethod.BaseInputConnection;
import android.widget.Button;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;

import com.limelight.R;
import com.limelight.preferences.PreferenceConfiguration;

public class StreamMenu extends Dialog {
    private static final int BITRATE_STEP_KBPS = 500;
    private static final int MIN_BITRATE_KBPS = 500;
    private static final int MAX_BITRATE_KBPS = 150000;

    public interface Listener {
        void onStatsChanged(boolean enabled);
        void onMouseModeChanged();
        void onAutoBitrateChanged(boolean enabled);
        void onBitrateApplied(int bitrateKbps);
        void onPauseStream();
        void onStopStream();
    }

    public StreamMenu(Activity activity, PreferenceConfiguration prefConfig,
                      boolean mouseModeAvailable, boolean mouseModeActive, final Listener listener) {
        super(activity);

        requestWindowFeature(Window.FEATURE_NO_TITLE);
        setContentView(R.layout.stream_menu);
        setCanceledOnTouchOutside(true);

        Window window = getWindow();
        window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        window.setGravity(Gravity.END);
        window.setLayout(WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.MATCH_PARENT);
        window.setDimAmount(0.4f);
        // Keep the system bars hidden, as they are in the stream behind us
        window.getDecorView().setSystemUiVisibility(activity.getWindow().getDecorView().getSystemUiVisibility());

        findViewById(R.id.menuContinue).setOnClickListener(v -> dismiss());

        Switch stats = findViewById(R.id.menuStats);
        stats.setChecked(prefConfig.enablePerfOverlay);
        stats.setOnCheckedChangeListener((v, checked) -> listener.onStatsChanged(checked));

        Switch mouse = findViewById(R.id.menuMouse);
        mouse.setEnabled(mouseModeAvailable);
        mouse.setFocusable(mouseModeAvailable);
        mouse.setChecked(mouseModeActive);
        if (!mouseModeAvailable) {
            mouse.setText(R.string.menu_mouse_unavailable);
        }
        mouse.setOnCheckedChangeListener((v, checked) -> listener.onMouseModeChanged());

        Switch autoBitrate = findViewById(R.id.menuAutoBitrate);
        autoBitrate.setChecked(prefConfig.autoBitrate);
        autoBitrate.setOnCheckedChangeListener((v, checked) -> listener.onAutoBitrateChanged(checked));

        TextView bitrateText = findViewById(R.id.menuBitrateText);
        bitrateText.setText(activity.getString(R.string.menu_bitrate, SeekBarInput.format(prefConfig.bitrate, 1000)));

        final Button apply = findViewById(R.id.menuApplyBitrate);
        final SeekBar bitrate = findViewById(R.id.menuBitrate);
        final SeekBarInput bitrateInput = new SeekBarInput(bitrate, findViewById(R.id.menuBitrateValue),
                MIN_BITRATE_KBPS, MAX_BITRATE_KBPS, BITRATE_STEP_KBPS, 2 * BITRATE_STEP_KBPS, 1000,
                value -> apply.setVisibility(value != prefConfig.bitrate ? View.VISIBLE : View.GONE));
        bitrateInput.setValue(prefConfig.bitrate);
        apply.setVisibility(View.GONE);
        apply.setOnClickListener(v -> {
            int value = bitrateInput.getValue();
            if (value == SeekBarInput.INVALID) {
                return;
            }
            dismiss();
            listener.onBitrateApplied(value);
        });

        // Hidden until requested, so the bitrate can't be changed by accident
        findViewById(R.id.menuEditBitrate).setOnClickListener(v -> {
            findViewById(R.id.menuBitrateEditor).setVisibility(View.VISIBLE);
            bitrate.requestFocus();
            v.setVisibility(View.GONE);
        });

        findViewById(R.id.menuPause).setOnClickListener(v -> {
            dismiss();
            listener.onPauseStream();
        });

        // Confirm in place rather than in another dialog, so every kind of controller can answer
        final Button stop = findViewById(R.id.menuStop);
        stop.setOnClickListener(v -> {
            if (!stop.isActivated()) {
                stop.setActivated(true);
                stop.setText(R.string.menu_stop_confirm);
                return;
            }
            dismiss();
            listener.onStopStream();
        });
    }

    // Controllers handled by our own USB driver don't generate Android key events, so inject them
    // through the input pipeline to get the usual focus navigation.
    public void injectKey(int keyCode, boolean down) {
        new BaseInputConnection(getWindow().getDecorView(), false)
                .sendKeyEvent(new KeyEvent(down ? KeyEvent.ACTION_DOWN : KeyEvent.ACTION_UP, keyCode));
    }
}

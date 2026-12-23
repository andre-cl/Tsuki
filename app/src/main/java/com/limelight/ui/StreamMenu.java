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

        final TextView bitrateText = findViewById(R.id.menuBitrateText);
        final Button apply = findViewById(R.id.menuApplyBitrate);
        final SeekBar bitrate = findViewById(R.id.menuBitrate);
        final int initialProgress = prefConfig.bitrate / BITRATE_STEP_KBPS - 1;

        // SeekBar has no minimum before API 26, so progress 0 represents the first step
        bitrate.setMax(MAX_BITRATE_KBPS / BITRATE_STEP_KBPS - 1);
        bitrate.setProgress(initialProgress);
        bitrate.setKeyProgressIncrement(2);
        bitrate.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                showBitrate(bitrateText, progress);
                apply.setVisibility(progress != initialProgress ? View.VISIBLE : View.GONE);
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {}

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {}
        });
        showBitrate(bitrateText, bitrate.getProgress());
        apply.setVisibility(View.GONE);
        apply.setOnClickListener(v -> {
            dismiss();
            listener.onBitrateApplied(toKbps(bitrate.getProgress()));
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

    private static int toKbps(int progress) {
        return (progress + 1) * BITRATE_STEP_KBPS;
    }

    private void showBitrate(TextView view, int progress) {
        view.setText(getContext().getString(R.string.menu_bitrate, toKbps(progress) / 1000f));
    }

    // Controllers handled by our own USB driver don't generate Android key events, so inject them
    // through the input pipeline to get the usual focus navigation.
    public void injectKey(int keyCode, boolean down) {
        new BaseInputConnection(getWindow().getDecorView(), false)
                .sendKeyEvent(new KeyEvent(down ? KeyEvent.ACTION_DOWN : KeyEvent.ACTION_UP, keyCode));
    }
}

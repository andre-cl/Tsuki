package com.limelight.ui;

import android.app.Activity;
import android.content.Context;
import android.content.pm.ActivityInfo;
import android.hardware.input.InputManager;
import android.os.Bundle;

import com.limelight.binding.input.ControllerHandler;
import com.limelight.preferences.PreferenceConfiguration;

/** Base for every activity except the stream itself. Applies the interface orientation setting. */
public abstract class UiActivity extends Activity implements InputManager.InputDeviceListener {

    public static int getUiOrientation(PreferenceConfiguration prefs) {
        int orientation = prefs.uiOrientation;
        if (orientation == ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED && ControllerHandler.isGamepadConnected()) {
            orientation = prefs.uiOrientationAutoReversed ?
                    ActivityInfo.SCREEN_ORIENTATION_REVERSE_LANDSCAPE : ActivityInfo.SCREEN_ORIENTATION_USER_LANDSCAPE;
        }
        return orientation;
    }

    private void applyOrientation() {
        setRequestedOrientation(getUiOrientation(PreferenceConfiguration.readPreferences(this)));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        applyOrientation();
    }

    @Override
    protected void onStart() {
        super.onStart();
        ((InputManager) getSystemService(Context.INPUT_SERVICE)).registerInputDeviceListener(this, null);
    }

    @Override
    protected void onStop() {
        super.onStop();
        ((InputManager) getSystemService(Context.INPUT_SERVICE)).unregisterInputDeviceListener(this);
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);

        // Closing the setting's dialog returns focus without calling onResume()
        if (hasFocus) {
            applyOrientation();
        }
    }

    @Override
    public void onInputDeviceAdded(int deviceId) {
        applyOrientation();
    }

    @Override
    public void onInputDeviceRemoved(int deviceId) {
        applyOrientation();
    }

    @Override
    public void onInputDeviceChanged(int deviceId) {
        applyOrientation();
    }
}

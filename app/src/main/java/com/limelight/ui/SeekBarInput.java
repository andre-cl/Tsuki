package com.limelight.ui;

import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.text.method.DigitsKeyListener;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.SeekBar;

import com.limelight.R;

import java.math.BigDecimal;
import java.math.RoundingMode;

// Keeps a slider and a text field in sync. The slider moves in steps, but typed values are kept exactly.
public class SeekBarInput {
    public static final int INVALID = -1;

    public interface Listener {
        void onValueChanged(int value); // INVALID if the text isn't a number in range
    }

    private final SeekBar seekBar;
    private final EditText editText;
    private final int min;
    private final int max;
    private final int divisor;

    public SeekBarInput(SeekBar seekBar, EditText editText, final int min, final int max, final int step,
                        int keyStep, final int divisor, final Listener listener) {
        this.seekBar = seekBar;
        this.editText = editText;
        this.min = min;
        this.max = max;
        this.divisor = divisor;

        seekBar.setMax(max);
        if (keyStep != 0) {
            seekBar.setKeyProgressIncrement(keyStep);
        }
        seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (fromUser) {
                    setValue(((progress + (step - 1)) / step) * step);
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {}

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {}
        });

        editText.setSingleLine();
        // Accept both decimal separators, because many keyboards only offer one of them
        editText.setKeyListener(DigitsKeyListener.getInstance(divisor == 1 ? "0123456789" : "0123456789.,"));
        editText.setRawInputType(InputType.TYPE_CLASS_NUMBER |
                (divisor == 1 ? 0 : InputType.TYPE_NUMBER_FLAG_DECIMAL));
        editText.setImeOptions(EditorInfo.IME_ACTION_DONE | EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        editText.setSelectAllOnFocus(true);
        editText.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {}

            @Override
            public void afterTextChanged(Editable s) {
                int value = parse(s.toString(), min, max, divisor);
                if (value != INVALID) {
                    SeekBarInput.this.seekBar.setProgress(value);
                }
                if (listener != null) {
                    listener.onValueChanged(value);
                }
            }
        });
    }

    public void setValue(int value) {
        value = Math.max(min, Math.min(max, value));
        seekBar.setProgress(value);
        editText.setText(format(value, divisor));
    }

    // Shows an error in the text field if the value is INVALID
    public int getValue() {
        int value = parse(editText.getText().toString(), min, max, divisor);
        if (value == INVALID) {
            editText.setError(editText.getContext().getString(R.string.number_out_of_range,
                    format(min, divisor), format(max, divisor)));
            editText.requestFocus();
        }
        return value;
    }

    static int parse(String text, int min, int max, int divisor) {
        try {
            BigDecimal value = new BigDecimal(text.trim().replace(',', '.')).multiply(BigDecimal.valueOf(divisor));
            if (value.compareTo(BigDecimal.valueOf(min)) < 0 || value.compareTo(BigDecimal.valueOf(max)) > 0) {
                return INVALID;
            }
            return value.setScale(0, RoundingMode.HALF_UP).intValue();
        } catch (NumberFormatException e) {
            return INVALID;
        }
    }

    // The divisor must be a power of 10
    public static String format(int value, int divisor) {
        return value == 0 ? "0" :
                BigDecimal.valueOf(value).divide(BigDecimal.valueOf(divisor)).stripTrailingZeros().toPlainString();
    }
}

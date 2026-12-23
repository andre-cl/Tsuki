package com.limelight.ui;

public interface GameGestures {
    void toggleKeyboard();
    void setStreamMenuHold(boolean holding);
    void openStreamMenu();
    void sendStreamMenuKey(int keyCode, boolean down);
}

package com.shockWave.savers;

import java.util.ArrayList;

import com.shockWave.savers.Settings.DebugEnum;

public class Settings {
    public static enum DebugEnum { // THE ORDER OF THIS ENUM MATTERS A LOT! The debug options at the front (top) of the list will be rendered behind and the things at the bottom of the list will be rendered in front.
        // These first settings are for printing debug
        PRINT_PACKET_PURPOSES,
        // First all of the other info should be rendered
        WHITE_OUT,
        WINDOW_RINGS,
        GCOMPONENT_BACKGROUNDS,
        CONTROLLER_INFO,
        KEYBOARD_INFO,
        MOUSE_INFO,
        CURSOR_INFO,
        // Then the text debug info should be rendered (will actually be rendered last)
        FPS,
        SERVER_INFO,
        CLINET_INFO,
        MENU_INFO,
        TYPING,
        TYPING_TEST,
        MENU_ANIMATION_INFO
    }
    public enum SettingEnum {
        SHOULD_FILTER_CHAT,
        SHOULD_FILTER_CHAT_STRICTLY,
        SHOULD_SHOW_CHAT_TIMES,
        SHOULD_SHOW_CHAT_NAMES,
        SHOULD_SHOW_CHAT_ERRORS
    }
    private ArrayList<DebugEnum> debugList = new ArrayList<>();
    private ArrayList<SettingEnum> settingList = new ArrayList<>();
    public boolean isDebugEnabled = false;

    public double textSizeMultiplier = 1.0; // This should be multiplied by the text whenever it is drawn in the GUI

    public Settings() {}
    public void init() {
        //   Debug:
        debugList.add(DebugEnum.CURSOR_INFO);
        debugList.add(DebugEnum.MENU_INFO);
        //debugList.add(DebugEnum.TYPING);
        //debugList.add(DebugEnum.TYPING_TEST);
        //debugList.add(DebugEnum.FPS);
        debugList.add(DebugEnum.SERVER_INFO);
        debugList.add(DebugEnum.CLINET_INFO);
        //debugList.add(DebugEnum.KEYBOARD_INFO);
        //debugList.add(DebugEnum.MENU_ANIMATION_INFO);

        //   Settings:
        settingList.add(SettingEnum.SHOULD_FILTER_CHAT);
        //settingsList.add(SettingsEnum.SHOULD_FILTER_CHAT_STRICTLY);
        settingList.add(SettingEnum.SHOULD_SHOW_CHAT_TIMES);
        settingList.add(SettingEnum.SHOULD_SHOW_CHAT_NAMES);
        settingList.add(SettingEnum.SHOULD_SHOW_CHAT_ERRORS);

    }

    //    Debug List
    public boolean isDebugActive(DebugEnum debugKey) {
        return isDebugEnabled && debugList.contains(debugKey);
    }
    public ArrayList<DebugEnum> getDebugList() {
        return debugList;
    }

    //    Setting List
    public boolean isSettingEnabled(SettingEnum settingKey) {
        return settingList.contains(settingKey);
    }
    public void setSettingValue(SettingEnum settingKey, boolean newValue) {
        if (settingList.contains(settingKey) == newValue) {
            // Do nothing
        } else {
            if (settingList.contains(settingKey)) {
                settingList.remove(settingKey);
            } else {
                settingList.add(settingKey);
            }
        }
    }
}

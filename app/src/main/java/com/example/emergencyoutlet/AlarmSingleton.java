package com.example.emergencyoutlet;

import android.media.MediaPlayer;

public class AlarmSingleton {
    private static MediaPlayer instance;

    public static void setInstance(MediaPlayer mp) {
        instance = mp;
    }

    public static MediaPlayer getInstance() {
        return instance;
    }

    public static void clearInstance() {
        instance = null;
    }
}

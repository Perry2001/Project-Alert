package com.example.emergencyoutlet;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.media.MediaPlayer;

import androidx.core.app.NotificationManagerCompat;

import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

public class AlarmReceiver extends BroadcastReceiver {

    // Optional: keep MediaPlayer static if shared from MainActivity
    public static MediaPlayer alarmPlayer = null;
    public static boolean alarmPlaying = false;

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent != null && "STOP_ALARM".equals(intent.getAction())) {

            if (alarmPlayer != null) {
                try {
                    if (alarmPlayer.isPlaying()) {
                        alarmPlayer.stop();
                    }
                } catch (IllegalStateException e) {
                    e.printStackTrace();
                } finally {
                    alarmPlayer.release();
                    alarmPlayer = null;
                    alarmPlaying = false;
                }
            }

            // 2️⃣ Cancel the notification
            NotificationManagerCompat.from(context).cancel(101);

            // 3️⃣ Reset Firebase sensor values
            DatabaseReference sensorRef = FirebaseDatabase.getInstance().getReference("sensor");
            sensorRef.child("flame").setValue(false);
            sensorRef.child("smoke").setValue(false);
        }
    }
}

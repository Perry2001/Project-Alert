package com.example.emergencyoutlet;

import android.annotation.SuppressLint;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Intent;
import android.media.MediaPlayer;
import android.os.Build;
import android.os.Bundle;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.google.firebase.messaging.FirebaseMessaging;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    private TextView voltageText, flameText, smokeText, statusText;
    private DatabaseReference sensorRef;

    private MediaPlayer alarmPlayer;
    private boolean alarmPlaying = false;

    private static final String CHANNEL_ID = "alarm_channel";
    private static final int NOTIFICATION_ID = 101;
    public static final String ACTION_STOP_ALARM = "STOP_ALARM";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        voltageText = findViewById(R.id.voltageText);
        flameText = findViewById(R.id.flameText);
        smokeText = findViewById(R.id.smokeText);
        statusText = findViewById(R.id.statusText);

        createNotificationChannel();
        FirebaseMessaging.getInstance().subscribeToTopic("alerts");

        sensorRef = FirebaseDatabase.getInstance().getReference("sensor");
        sensorRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {

                Double voltage = snapshot.child("voltage").getValue(Double.class);
                Boolean flame = snapshot.child("flame").getValue(Boolean.class);
                Boolean smoke = snapshot.child("smoke").getValue(Boolean.class);

                if (voltage != null && voltage < 100) {
                    statusText.setText("Device is Off");
                    statusText.setTextColor(getResources().getColor(android.R.color.darker_gray));
                }

                if (voltage != null && voltage > 100) voltageText.setText(String.format("%.2f V", voltage));
                if (flame != null) flameText.setText(flame ? "DETECTED" : "NORMAL");
                if (smoke != null) smokeText.setText(smoke ? "DETECTED" : "NORMAL");

                boolean flameDetected = flame != null && flame;
                boolean smokeDetected = smoke != null && smoke;
                boolean danger = flameDetected || smokeDetected;

                if (danger) {
                    statusText.setText("⚠️ ALERT!");
                    statusText.setTextColor(getResources().getColor(android.R.color.holo_red_dark));
                    startAlarm();
                    showAlarmNotification(flameDetected, smokeDetected);
                } else {
                    statusText.setText("System Normal");
                    statusText.setTextColor(getResources().getColor(android.R.color.holo_green_dark));
                    stopAlarm();
                    cancelAlarmNotification();
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                statusText.setText("Firebase Error");
            }
        });
    }

    /* ===================== ALARM ===================== */

    private void startAlarm() {
        if (!alarmPlaying) {
            alarmPlayer = MediaPlayer.create(this, R.raw.alarm);
            alarmPlayer.setLooping(true);
            alarmPlayer.start();
            AlarmSingleton.setInstance(alarmPlayer);
            alarmPlaying = true;
        }
    }

    private void stopAlarm() {
        if (alarmPlayer != null) {
            try {
                if (alarmPlayer.isPlaying()) alarmPlayer.stop();
            } catch (IllegalStateException ignored) {
            } finally {
                alarmPlayer.release();
                alarmPlayer = null;
                alarmPlaying = false;
                AlarmSingleton.clearInstance();
            }
        }
    }

    /* ===================== NOTIFICATION ===================== */

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "Emergency Alarm",
                    NotificationManager.IMPORTANCE_HIGH
            );
            channel.setDescription("Fire and smoke emergency alerts");
            getSystemService(NotificationManager.class).createNotificationChannel(channel);
        }
    }

    @SuppressLint("MissingPermission")
    private void showAlarmNotification(boolean flameDetected, boolean smokeDetected) {

        Intent stopIntent = new Intent(this, AlarmReceiver.class);
        stopIntent.setAction(ACTION_STOP_ALARM);

        PendingIntent stopPendingIntent = PendingIntent.getBroadcast(
                this, 0, stopIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        String title;
        String message;

        if (flameDetected && smokeDetected) {
            title = "🔥 FIRE & SMOKE DETECTED!";
            message =
                    "🔥 " + getRandomFireInstruction() +
                            "\n⚠️ " + getRandomSmokeInstruction();

        } else if (flameDetected) {
            title = "🔥 FIRE DETECTED!";
            message = "🔥 " + getRandomFireInstruction();

        } else {
            title = "⚠️ SMOKE DETECTED!";
            message = "⚠️ " + getRandomSmokeInstruction();
        }

        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_warning)
                .setContentTitle(title)
                .setContentText(message) // short preview
                .setStyle(new NotificationCompat.BigTextStyle().bigText(message))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setOngoing(true)
                .addAction(R.drawable.ic_stop, "Stop Alarm", stopPendingIntent);

        NotificationManagerCompat.from(this).notify(NOTIFICATION_ID, builder.build());
    }


    private void cancelAlarmNotification() {
        NotificationManagerCompat.from(this).cancel(NOTIFICATION_ID);
    }

    /* ===================== RANDOMIZED INSTRUCTIONS ===================== */

    private String getRandomSmokeInstruction() {
        List<String> list = new ArrayList<>();
        list.add("Turn off power to the outlet if possible.");
        list.add("Ventilate the room by opening windows or doors.");
        list.add("Do NOT unplug devices if the outlet feels hot.");
        list.add("Approach the area cautiously from a safe distance.");
        list.add("Look for burning smell or discoloration.");
        list.add("Monitor the outlet closely for escalation.");
        list.add("Avoid resetting until the cause is identified.");
        list.add("Call an electrician if smoke persists.");
        Collections.shuffle(list);
        return list.get(0); // ✅ ONE line only
    }

    private String getRandomFireInstruction() {
        List<String> list = new ArrayList<>();
        list.add("Evacuate everyone immediately.");
        list.add("Shut off the main power breaker if safe.");
        list.add("Use a Class C fire extinguisher ONLY.");
        list.add("NEVER use water on electrical fires.");
        list.add("Call emergency services at once.");
        list.add("Do NOT unplug or touch the outlet.");
        list.add("Close doors to contain the fire.");
        Collections.shuffle(list);
        return list.get(0); // ✅ ONE line only
    }


}

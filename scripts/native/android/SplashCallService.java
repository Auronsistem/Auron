package com.auronsistem.aureon;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Person;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.IBinder;

import androidx.core.app.NotificationCompat;

public class SplashCallService extends Service {
    static final String ACTION_START = "com.auronsistem.aureon.CALL_START";
    static final String ACTION_UPDATE = "com.auronsistem.aureon.CALL_UPDATE";
    static final String ACTION_INCOMING = "com.auronsistem.aureon.CALL_INCOMING";
    static final String ACTION_CLEAR_INCOMING = "com.auronsistem.aureon.CALL_CLEAR_INCOMING";
    private static final int INCOMING_ID = 7315;
    private static final String CHANNEL = "splash-active-call";
    private static final int ID = 7314;
    private static volatile boolean active = false;

    private String title = "Llamada de Splash";
    private String subtitle = "Llamada en curso";
    private boolean muted = false;
    private boolean camera = true;

    static boolean isCallActive(Context context) {
        return active;
    }

    @Override
    public void onCreate() {
        super.onCreate();
        NotificationManager manager = getSystemService(NotificationManager.class);
        if (manager != null) {
            manager.createNotificationChannel(new NotificationChannel(
                CHANNEL, "Llamadas de Splash", NotificationManager.IMPORTANCE_HIGH
            ));
        }
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent == null) return START_NOT_STICKY;

        if (ACTION_CLEAR_INCOMING.equals(intent.getAction())) {
            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager != null) manager.cancel(INCOMING_ID);
        } else if (ACTION_INCOMING.equals(intent.getAction())) {
            title = intent.getStringExtra("title");
            subtitle = intent.getStringExtra("subtitle");
            boolean video = intent.getBooleanExtra("video", false);
            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager != null) {
                Intent answerIntent = new Intent(this, MainActivity.class);
                answerIntent.setAction("SPLASH_CALL_ANSWER");
                answerIntent.addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
                PendingIntent answer = PendingIntent.getActivity(this, 11, answerIntent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
                Intent declineIntent = new Intent(this, MainActivity.class);
                declineIntent.setAction("SPLASH_CALL_DECLINE");
                declineIntent.addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
                PendingIntent decline = PendingIntent.getActivity(this, 12, declineIntent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
                Intent openIntent = new Intent(this, MainActivity.class);
                openIntent.setAction("SPLASH_CALL_OPEN");
                openIntent.addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
                PendingIntent open = PendingIntent.getActivity(this, 13, openIntent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
                Person caller = new Person.Builder().setName(title == null ? "Contacto de Splash" : title).build();
                Notification incoming = new Notification.Builder(this, CHANNEL)
                    .setSmallIcon(getApplicationInfo().icon)
                    .setContentTitle(title == null ? "Llamada entrante" : title)
                    .setContentText(subtitle == null ? (video ? "Videollamada entrante" : "Llamada entrante") : subtitle)
                    .setCategory(Notification.CATEGORY_CALL)
                    .setVisibility(Notification.VISIBILITY_PUBLIC)
                    .setContentIntent(open)
                    .setFullScreenIntent(open, true)
                    .setStyle(Notification.CallStyle.forIncomingCall(caller, decline, answer))
                    .build();
                manager.notify(INCOMING_ID, incoming);
            }
        } else if (ACTION_START.equals(intent.getAction())) {
            title = intent.getStringExtra("title");
            subtitle = intent.getStringExtra("subtitle");
            active = true;

            int type = ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE;
            if (intent.getBooleanExtra("video", true)) {
                type |= ServiceInfo.FOREGROUND_SERVICE_TYPE_CAMERA;
            }
            if (Build.VERSION.SDK_INT >= 30) {
                startForeground(ID, buildNotification(), type);
            } else {
                startForeground(ID, buildNotification());
            }
        } else if (ACTION_UPDATE.equals(intent.getAction())) {
            title = intent.getStringExtra("title");
            subtitle = intent.getStringExtra("subtitle");
            muted = intent.getBooleanExtra("muted", muted);
            camera = intent.getBooleanExtra("camera", camera);
            NotificationManager manager = getSystemService(NotificationManager.class);
            if (active && manager != null) manager.notify(ID, buildNotification());
        }
        return START_NOT_STICKY;
    }

    private PendingIntent action(String name, int requestCode) {
        Intent intent = new Intent(this, MainActivity.class);
        intent.setAction("SPLASH_CALL_" + name);
        intent.addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        return PendingIntent.getActivity(
            this, requestCode, intent,
            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
    }

    private Notification buildNotification() {
        String safeTitle = title == null ? "Splash" : title;
        String safeSubtitle = subtitle == null ? "Llamada en curso" : subtitle;

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Person caller = new Person.Builder().setName(safeTitle).build();
            Notification.Builder builder = new Notification.Builder(this, CHANNEL)
                .setSmallIcon(getApplicationInfo().icon)
                .setContentTitle(safeTitle)
                .setContentText(safeSubtitle)
                .setCategory(Notification.CATEGORY_CALL)
                .setVisibility(Notification.VISIBILITY_PUBLIC)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setContentIntent(action("OPEN", 1))
                .setStyle(Notification.CallStyle.forOngoingCall(caller, action("HANGUP", 4)))
                .addAction(0, muted ? "Activar micrófono" : "Silenciar", action("MUTE", 2));

            builder.addAction(0, camera ? "Apagar cámara" : "Activar cámara", action("CAMERA", 3));
            return builder.build();
        }

        return new NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(getApplicationInfo().icon)
            .setContentTitle(safeTitle)
            .setContentText(safeSubtitle)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(action("OPEN", 1))
            .addAction(0, muted ? "Activar micrófono" : "Silenciar", action("MUTE", 2))
            .addAction(0, camera ? "Apagar cámara" : "Activar cámara", action("CAMERA", 3))
            .addAction(0, "Colgar", action("HANGUP", 4))
            .build();
    }

    @Override
    public void onDestroy() {
        NotificationManager manager = getSystemService(NotificationManager.class);
        if (manager != null) manager.cancel(INCOMING_ID);
        active = false;
        stopForeground(true);
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}

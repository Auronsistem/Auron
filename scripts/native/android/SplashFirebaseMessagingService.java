package com.auronsistem.aureon;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Person;
import android.content.Intent;
import android.os.Build;

import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;

import java.util.Map;

public class SplashFirebaseMessagingService extends FirebaseMessagingService {
    private static final String CHANNEL = "splash-incoming-calls";
    private static final int NOTIFICATION_ID = 7315;

    @Override
    public void onNewToken(String token) {
        super.onNewToken(token);
        // The app retrieves this token after sign-in and securely registers it with Supabase.
    }

    @Override
    public void onMessageReceived(RemoteMessage message) {
        super.onMessageReceived(message);
        Map<String, String> data = message.getData();
        if (!"call".equals(data.get("action")) && !"group-call".equals(data.get("action"))) return;

        String caller = value(data.get("callerName"), "Contacto de Splash");
        String subtitle = "true".equals(data.get("video")) ? "Videollamada entrante" : "Llamada entrante";
        String callId = value(data.get("callId"), "");
        String senderId = value(data.get("senderId"), "");
        showIncomingCall(caller, subtitle, callId, senderId, "true".equals(data.get("video")));
    }

    private String value(String value, String fallback) {
        return value == null || value.trim().isEmpty() ? fallback : value;
    }

    private void showIncomingCall(String caller, String subtitle, String callId, String senderId, boolean video) {
        NotificationManager manager = getSystemService(NotificationManager.class);
        if (manager == null) return;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(new NotificationChannel(
                CHANNEL, "Llamadas entrantes de Splash", NotificationManager.IMPORTANCE_HIGH
            ));
        }

        Intent openIntent = callIntent("SPLASH_CALL_OPEN", callId, senderId, video);
        PendingIntent open = PendingIntent.getActivity(this, 31, openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Intent answerIntent = callIntent("SPLASH_CALL_ANSWER", callId, senderId, video);
        PendingIntent answer = PendingIntent.getActivity(this, 32, answerIntent,
            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Intent declineIntent = callIntent("SPLASH_CALL_DECLINE", callId, senderId, video);
        PendingIntent decline = PendingIntent.getActivity(this, 33, declineIntent,
            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Notification.Builder builder = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
            ? new Notification.Builder(this, CHANNEL)
            : new Notification.Builder(this);
        builder.setSmallIcon(getApplicationInfo().icon)
            .setContentTitle(caller)
            .setContentText(subtitle)
            .setCategory(Notification.CATEGORY_CALL)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setContentIntent(open);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Person person = new Person.Builder().setName(caller).build();
            builder.setStyle(Notification.CallStyle.forIncomingCall(person, decline, answer));
        } else {
            builder.addAction(0, "Rechazar", decline);
            builder.addAction(0, "Responder", answer);
            builder.setPriority(Notification.PRIORITY_MAX);
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) builder.setFullScreenIntent(open, true);
        manager.notify(NOTIFICATION_ID, builder.build());
    }

    private Intent callIntent(String action, String callId, String senderId, boolean video) {
        Intent intent = new Intent(this, MainActivity.class);
        intent.setAction(action);
        intent.addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        intent.putExtra("callId", callId);
        intent.putExtra("senderId", senderId);
        intent.putExtra("video", video);
        return intent;
    }
}

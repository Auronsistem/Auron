package com.auronsistem.aureon;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.IBinder;
import androidx.core.app.NotificationCompat;
public class SplashCallService extends Service {
 static final String ACTION_START="com.auronsistem.aureon.CALL_START", ACTION_UPDATE="com.auronsistem.aureon.CALL_UPDATE";
 private static final String CHANNEL="splash-active-call"; private static final int ID=7314; private static volatile boolean active=false;
 private String title="Videollamada de Splash", subtitle="Llamada en curso"; private boolean muted=false,camera=true;
 static boolean isCallActive(Context c){return active;}
 @Override public void onCreate(){super.onCreate(); NotificationManager m=getSystemService(NotificationManager.class); if(m!=null)m.createNotificationChannel(new NotificationChannel(CHANNEL,"Llamadas de Splash",NotificationManager.IMPORTANCE_HIGH));}
 @Override public int onStartCommand(Intent i,int flags,int startId){
  if(i==null)return START_NOT_STICKY;
  if(ACTION_START.equals(i.getAction())){
   title=i.getStringExtra("title"); subtitle=i.getStringExtra("subtitle"); active=true;
   int type=ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE; if(i.getBooleanExtra("video",true))type|=ServiceInfo.FOREGROUND_SERVICE_TYPE_CAMERA;
   if(Build.VERSION.SDK_INT>=30)startForeground(ID,notification(),type); else startForeground(ID,notification());
  } else if(ACTION_UPDATE.equals(i.getAction())){
   title=i.getStringExtra("title"); subtitle=i.getStringExtra("subtitle"); muted=i.getBooleanExtra("muted",muted); camera=i.getBooleanExtra("camera",camera);
   NotificationManager m=getSystemService(NotificationManager.class); if(active&&m!=null)m.notify(ID,notification());
  } return START_NOT_STICKY;
 }
 private PendingIntent action(String name,int code){Intent i=new Intent(this,MainActivity.class);i.setAction("SPLASH_CALL_"+name);i.addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP|Intent.FLAG_ACTIVITY_CLEAR_TOP);return PendingIntent.getActivity(this,code,i,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);}
 private android.app.Notification notification(){return new NotificationCompat.Builder(this,CHANNEL).setSmallIcon(getApplicationInfo().icon).setContentTitle(title==null?"Splash":title).setContentText(subtitle==null?"Llamada en curso":subtitle).setCategory(NotificationCompat.CATEGORY_CALL).setPriority(NotificationCompat.PRIORITY_MAX).setOngoing(true).setOnlyAlertOnce(true).setContentIntent(action("OPEN",1)).addAction(0,muted?"Activar micrófono":"Silenciar",action("MUTE",2)).addAction(0,camera?"Apagar cámara":"Activar cámara",action("CAMERA",3)).addAction(0,"Colgar",action("HANGUP",4)).build();}
 @Override public void onDestroy(){active=false;stopForeground(true);super.onDestroy();}
 @Override public IBinder onBind(Intent i){return null;}
}

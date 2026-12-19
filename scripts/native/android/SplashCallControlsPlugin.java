package com.auronsistem.aureon;
import android.Manifest;
import android.content.Intent;
import android.os.Build;
import com.getcapacitor.PermissionState;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.JSObject;
import com.google.firebase.messaging.FirebaseMessaging;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;
import com.getcapacitor.annotation.Permission;
import com.getcapacitor.annotation.PermissionCallback;
import androidx.core.content.ContextCompat;
@CapacitorPlugin(name="SplashCallControls")
public class SplashCallControlsPlugin extends Plugin {
 @Permission(alias="notifications", strings={Manifest.permission.POST_NOTIFICATIONS})
 @PluginMethod public void requestNotifications(PluginCall call) {
  if (Build.VERSION.SDK_INT < 33 || getPermissionState("notifications") == PermissionState.GRANTED) { call.resolve(); return; }
  requestPermissionForAlias("notifications", call, "notificationPermissionCallback");
 }
 @PermissionCallback private void notificationPermissionCallback(PluginCall call) {
  if (getPermissionState("notifications") == PermissionState.GRANTED) call.resolve();
  else call.reject("Activa las notificaciones para mostrar la llamada en la pantalla de bloqueo.");
 }
 @PluginMethod public void getFcmToken(PluginCall call) {
  FirebaseMessaging.getInstance().getToken().addOnCompleteListener(task -> {
   if (!task.isSuccessful() || task.getResult() == null) { call.reject("No se pudo obtener el token de Firebase."); return; }
   JSObject result = new JSObject(); result.put("token", task.getResult()); call.resolve(result);
  });
 }
 @PluginMethod public void clearIncoming(PluginCall call) {
  Intent i=new Intent(getContext(),SplashCallService.class); i.setAction(SplashCallService.ACTION_CLEAR_INCOMING);
  try { getContext().startService(i); call.resolve(); } catch(Exception e) { call.reject("No se pudo cerrar el aviso de llamada.",e); }
 }
 @PluginMethod public void incoming(PluginCall call) {
  Intent i=new Intent(getContext(),SplashCallService.class); i.setAction(SplashCallService.ACTION_INCOMING);
  i.putExtra("title",call.getString("title","Contacto de Splash"));
  i.putExtra("subtitle",call.getString("subtitle","Llamada entrante"));
  i.putExtra("video",call.getBoolean("video",false));
  try { getContext().startService(i); call.resolve(); } catch(Exception e) { call.reject("No se pudo mostrar la llamada entrante del sistema.",e); }
 }
 @PluginMethod public void start(PluginCall call) {
  Intent i=new Intent(getContext(),SplashCallService.class); i.setAction(SplashCallService.ACTION_START);
  i.putExtra("title",call.getString("title","Videollamada de Splash")); i.putExtra("subtitle",call.getString("subtitle","Llamada en curso")); i.putExtra("video",call.getBoolean("video",true));
  try { ContextCompat.startForegroundService(getContext(),i); call.resolve(); } catch(Exception e) { call.reject("No se pudo activar el control nativo de llamada.",e); }
 }
 @PluginMethod public void update(PluginCall call) {
  Intent i=new Intent(getContext(),SplashCallService.class); i.setAction(SplashCallService.ACTION_UPDATE);
  i.putExtra("title",call.getString("title","Videollamada de Splash")); i.putExtra("subtitle",call.getString("subtitle","Llamada en curso"));
  i.putExtra("muted",call.getBoolean("muted",false)); i.putExtra("camera",call.getBoolean("camera",true));
  getContext().startService(i); call.resolve();
 }
 @PluginMethod public void stop(PluginCall call) { getContext().stopService(new Intent(getContext(),SplashCallService.class)); call.resolve(); }
}

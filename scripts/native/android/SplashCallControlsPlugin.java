package com.auronsistem.aureon;
import android.content.Intent;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;
import androidx.core.content.ContextCompat;
@CapacitorPlugin(name="SplashCallControls")
public class SplashCallControlsPlugin extends Plugin {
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

package com.auronsistem.aureon;
import android.app.PictureInPictureParams;
import android.content.Intent;
import android.content.res.Configuration;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.util.Rational;
import com.getcapacitor.BridgeActivity;
public class MainActivity extends BridgeActivity {
 @Override public void onCreate(android.os.Bundle state) { registerPlugin(SplashCallControlsPlugin.class); super.onCreate(state); final Intent launchIntent=getIntent(); new Handler(Looper.getMainLooper()).postDelayed(() -> dispatchCallAction(launchIntent), 900); }
 @Override protected void onNewIntent(Intent intent) { super.onNewIntent(intent); setIntent(intent); new Handler(Looper.getMainLooper()).postDelayed(() -> dispatchCallAction(intent), 350); }
 @Override protected void onUserLeaveHint() { super.onUserLeaveHint(); if (Build.VERSION.SDK_INT >= 26 && SplashCallService.isCallActive(this)) { try { enterPictureInPictureMode(new PictureInPictureParams.Builder().setAspectRatio(new Rational(16,9)).build()); } catch (Exception ignored) {} } }
 private void dispatchCallAction(Intent intent) {
  if (intent == null || intent.getAction() == null || !intent.getAction().startsWith("SPLASH_CALL_")) return;
  String action=intent.getAction().replace("SPLASH_CALL_","").toLowerCase();
  if (getBridge()!=null) {
   org.json.JSONObject payload = new org.json.JSONObject();
   try {
    payload.put("action", action);
    payload.put("callId", intent.getStringExtra("callId"));
    payload.put("senderId", intent.getStringExtra("senderId"));
    payload.put("video", intent.getBooleanExtra("video", false));
   } catch (org.json.JSONException ignored) {}
   getBridge().triggerWindowJSEvent("splashcallaction", payload.toString());
  }
  intent.setAction(null);
 }
 @Override public void onPictureInPictureModeChanged(boolean pip, Configuration config) { super.onPictureInPictureModeChanged(pip,config); if(getBridge()!=null)getBridge().triggerWindowJSEvent("splashpipmode","{\"active\":" + pip + "}"); }
}

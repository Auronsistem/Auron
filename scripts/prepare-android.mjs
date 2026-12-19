import { mkdir, readFile, writeFile, copyFile } from "node:fs/promises";
import { resolve } from "node:path";
const root=process.cwd(), android=resolve(root,"android"), manifestPath=resolve(android,"app/src/main/AndroidManifest.xml");
const firebaseConfig=resolve(root,"google-services.json");
const androidFirebaseConfig=resolve(android,"app/google-services.json");
await copyFile(firebaseConfig,androidFirebaseConfig);
let manifest=await readFile(manifestPath,"utf8");
const permissions=["android.permission.FOREGROUND_SERVICE","android.permission.FOREGROUND_SERVICE_CAMERA","android.permission.FOREGROUND_SERVICE_MICROPHONE","android.permission.POST_NOTIFICATIONS","android.permission.USE_FULL_SCREEN_INTENT"];
for(const name of permissions)if(!manifest.includes(name))manifest=manifest.replace("<application",'<uses-permission android:name="'+name+'" />\n    <application');
if(!manifest.includes("SplashCallService"))manifest=manifest.replace("</application>",'<service android:name=".SplashCallService" android:exported="false" android:foregroundServiceType="camera|microphone" />\n    </application>');
if(!manifest.includes("android:showWhenLocked"))manifest=manifest.replace("<activity",'<activity android:showWhenLocked="true" android:turnScreenOn="true"');
if(!manifest.includes("android:supportsPictureInPicture"))manifest=manifest.replace("<activity",'<activity android:supportsPictureInPicture="true" android:resizeableActivity="true" android:launchMode="singleTop"');
await writeFile(manifestPath,manifest);
const dir=resolve(android,"app/src/main/java/com/auronsistem/aureon"); await mkdir(dir,{recursive:true});
for(const file of ["MainActivity.java","SplashCallControlsPlugin.java","SplashCallService.java","SplashFirebaseMessagingService.java"])await copyFile(resolve(root,"scripts/native/android",file),resolve(dir,file));
if(!manifest.includes("SplashFirebaseMessagingService"))manifest=manifest.replace("</application>",'<service android:name=".SplashFirebaseMessagingService" android:exported="false"><intent-filter><action android:name="com.google.firebase.MESSAGING_EVENT" /></intent-filter></service>\n    </application>');
await writeFile(manifestPath,manifest);

const appGradle=resolve(android,"app/build.gradle");
const rootGradle=resolve(android,"build.gradle");
let rootBuild=await readFile(rootGradle,"utf8");
if(!rootBuild.includes("com.google.gms:google-services")) {
  if(rootBuild.includes("dependencies {")) rootBuild=rootBuild.replace("dependencies {","dependencies {\n        classpath 'com.google.gms:google-services:4.4.2'");
  else throw new Error("No se encontró el bloque dependencies en android/build.gradle");
  await writeFile(rootGradle,rootBuild);
}
let appBuild=await readFile(appGradle,"utf8");
if(!appBuild.includes("com.google.gms.google-services")) {
  if(appBuild.includes("apply plugin: 'com.android.application'")) appBuild=appBuild.replace("apply plugin: 'com.android.application'","apply plugin: 'com.android.application'\napply plugin: 'com.google.gms.google-services'");
  else if(appBuild.includes("plugins {")) appBuild=appBuild.replace(/(plugins\s*\{[\s\S]*?\})/, "$1\napply plugin: 'com.google.gms.google-services'");
  else throw new Error("No se encontró el bloque de plugins en android/app/build.gradle");
}
if(!appBuild.includes("firebase-messaging")) {
  if(appBuild.includes("dependencies {")) appBuild=appBuild.replace("dependencies {","dependencies {\n    implementation platform('com.google.firebase:firebase-bom:34.0.0')\n    implementation 'com.google.firebase:firebase-messaging'");
  else throw new Error("No se encontró el bloque dependencies en android/app/build.gradle");
}
await writeFile(appGradle,appBuild);
console.log("Splash Android native call controls and PiP configured.");

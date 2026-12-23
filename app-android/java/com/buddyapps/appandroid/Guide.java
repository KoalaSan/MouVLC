package com.buddyapps.appandroid;
import android.app.*;
import android.content.*;
import android.location.*;
import android.os.*;
import android.speech.tts.TextToSpeech;
import android.media.*;
import java.util.*;
import java.util.concurrent.*;
import static com.buddyapps.appandroid.Roads.*;

public class Guide extends Service implements LocationListener {
 static volatile Roads roads;
 static Route route;
 static Place end;
 static int avoid;
 static boolean shortest,active;
 static String status="";
 static Location fix;
 static Tracker track=new Tracker();
 static Runnable listener;
 final Handler timer=new Handler(Looper.getMainLooper());
 LocationManager gps;TextToSpeech voice;boolean ready,over,rerouting;
 ToneGenerator tone;SharedPreferences prefs;int last=-1,stage=0;long stamp;
 ExecutorService work=Executors.newSingleThreadExecutor();
 public IBinder onBind(Intent i){return null;}
 static void changed(){if(listener!=null)listener.run();}
 Notification note(){
  PendingIntent open=PendingIntent.getActivity(this,0,new Intent(this,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),PendingIntent.FLAG_IMMUTABLE);
  PendingIntent stop=PendingIntent.getService(this,1,new Intent(this,Guide.class).setAction("STOP"),PendingIntent.FLAG_IMMUTABLE);
  return new Notification.Builder(this,"guide").setContentTitle("MouVLC · Navegación").setContentText(status).setSmallIcon(R.drawable.nav_arrow).setContentIntent(open).setOngoing(true).setOnlyAlertOnce(true).addAction(new Notification.Action.Builder(R.drawable.nav_check,"Finalizar",stop).build()).build();
 }
 public int onStartCommand(Intent intent,int flags,int id){
  if(intent==null||"STOP".equals(intent.getAction())||route==null){stopSelf();return START_NOT_STICKY;}
  if(active)return START_NOT_STICKY;
  prefs=getSharedPreferences("local",0);track=new Tracker();fix=null;status="Buscando señal GPS…";
  getSystemService(NotificationManager.class).createNotificationChannel(new NotificationChannel("guide","Guía de viaje",NotificationManager.IMPORTANCE_LOW));
  try{
   startForeground(23,note());
   gps=getSystemService(LocationManager.class);
   gps.requestLocationUpdates(LocationManager.GPS_PROVIDER,1000,0,this);
   active=true;stamp=SystemClock.elapsedRealtime();
   voice=new TextToSpeech(this,s->{if(s==0&&voice!=null)ready=voice.setLanguage(new Locale("es","ES"))>=0;});
   timer.postDelayed(new Runnable(){public void run(){if(!active)return;if(SystemClock.elapsedRealtime()-stamp>12000){fix=null;quiet();update("Sin señal GPS reciente");}timer.postDelayed(this,4000);}},4000);
  }catch(Exception e){status="No se pudo iniciar el GPS";stopSelf();}
  changed();return START_NOT_STICKY;
 }
 void update(String s){status=s;getSystemService(NotificationManager.class).notify(23,note());changed();}
 void quiet(){if(voice!=null)voice.stop();}
 void alert(String s){
  if(prefs.getBoolean("silent",false))return;
  int level=prefs.getInt("volume",75);
  if(ready&&prefs.getBoolean("voice",true)){Bundle b=new Bundle();b.putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME,level/100f);voice.speak(s,TextToSpeech.QUEUE_FLUSH,b,"turn");}
  if(prefs.getBoolean("tone",false))try{if(tone==null)tone=new ToneGenerator(AudioManager.STREAM_MUSIC,level);tone.startTone(ToneGenerator.TONE_PROP_BEEP,140);}catch(Exception ignored){}
  if(prefs.getBoolean("vibrate",true))getSystemService(Vibrator.class).vibrate(VibrationEffect.createOneShot(180,VibrationEffect.DEFAULT_AMPLITUDE));
 }
 public void onLocationChanged(Location l){
  if(!active||rerouting)return;
  long now=SystemClock.elapsedRealtime();
  if(!l.hasAccuracy()||l.getAccuracy()>35||now-l.getElapsedRealtimeNanos()/1000000>6000){quiet();fix=null;update("GPS impreciso · Guía en pausa");return;}
  if(fix!=null&&l.distanceTo(fix)>70*Math.max(1,(now-stamp)/1000.)+45)return;
  fix=l;stamp=now;Route r=route;
  if(!track.update(r,l.getLatitude(),l.getLongitude(),l.getAccuracy(),now)){
   quiet();update("Fuera de la ruta · Verificando GPS");
   if(track.misses>=4&&roads!=null&&end!=null){
    rerouting=true;update("Recalculando…");
    Place origin=new Place(l.getLatitude(),l.getLongitude(),"GPS"),target=end;
    work.execute(()->{Route replacement=roads.route(origin,target,r.mode,avoid,shortest);timer.post(()->{
     if(!active||route!=r)return;rerouting=false;track.misses=0;
     if(replacement!=null){route=replacement;track=new Tracker();last=-1;update("Ruta actualizada");}
     else update("Sin alternativa local");});});
   }return;
  }
  int i=track.maneuver(r);double left=r.dist[i]-track.progress;
  if(r.dist[r.last()]-track.progress<18&&l.getAccuracy()<22&&prefs.getBoolean("arrival",true)){
   if(last!=-2){alert("Fin de la ruta");last=-2;}update("Fin de la ruta · Pulsa Finalizar");return;
  }
  int step=left<25?2:left<(r.mode<=2?180:70)?1:0;
  if(last!=i){last=i;stage=0;}
  boolean turn=step>stage&&prefs.getBoolean("turn",true);
  if(turn){stage=step;alert("En "+Math.round(left)+" metros, "+r.instructions[i]);}
  int limit=r.limits[track.index];double speed=l.hasSpeed()?l.getSpeed()*3.6:-1;
  if(limit==0||speed<limit-2)over=false;
  if(!turn&&!over&&limit>0&&speed>limit+prefs.getInt("tolerance",5)&&prefs.getBoolean("speed",true)){alert("Superas el límite indicado en el mapa");over=true;}
  update(meters(left)+" · "+r.instructions[i]);
 }
 public void onStatusChanged(String p,int s,Bundle b){}
 public void onProviderDisabled(String p){fix=null;quiet();update("GPS desactivado");}
 public void onProviderEnabled(String p){}
 public void onDestroy(){active=false;timer.removeCallbacksAndMessages(null);work.shutdownNow();if(gps!=null)gps.removeUpdates(this);if(voice!=null){voice.stop();voice.shutdown();}if(tone!=null)tone.release();stopForeground(true);fix=null;route=null;end=null;changed();super.onDestroy();}
}

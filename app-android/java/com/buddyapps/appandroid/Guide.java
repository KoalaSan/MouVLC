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
 static Network.Ride transitRide;
 static int transitIndex,transitApproach=-1;
 static boolean transitBoarded,transitTargetAlerted;
 static String transitStatus="";
 static int avoid;
 static boolean shortest,active;
 static String status="";
 static Location fix;
 static Tracker track=new Tracker();
 static Runnable listener;
 final Handler timer=new Handler(Looper.getMainLooper());
 LocationManager gps;TextToSpeech voice;boolean ready,rerouting;
 ToneGenerator tone;SharedPreferences prefs;int last=-1,stage=0;long stamp;
 static volatile boolean over;
 ExecutorService work=Executors.newSingleThreadExecutor();
 public IBinder onBind(Intent i){return null;}
 static void changed(){if(listener!=null)listener.run();}
 Notification note(){
  PendingIntent open=PendingIntent.getActivity(this,0,new Intent(this,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),PendingIntent.FLAG_IMMUTABLE);
  PendingIntent stop=PendingIntent.getService(this,1,new Intent(this,Guide.class).setAction("STOP"),PendingIntent.FLAG_IMMUTABLE);
  Notification.Builder builder=new Notification.Builder(this,"guide").setContentTitle("MouVLC · Navegación").setContentText(status).setSmallIcon(R.drawable.nav_arrow).setContentIntent(open).setOngoing(true).setOnlyAlertOnce(true);
  if(transitRide!=null&&!transitBoarded){
   PendingIntent board=PendingIntent.getService(this,2,new Intent(this,Guide.class).setAction("BOARD"),PendingIntent.FLAG_IMMUTABLE);
   builder.addAction(new Notification.Action.Builder(R.drawable.nav_check,"He subido",board).build());
  }
  return builder.addAction(new Notification.Action.Builder(R.drawable.nav_check,"Finalizar",stop).build()).build();
 }
 public int onStartCommand(Intent intent,int flags,int id){
  if(intent==null||"STOP".equals(intent.getAction())||route==null&&transitRide==null){stopSelf();return START_NOT_STICKY;}
  if(active&&"BOARD".equals(intent.getAction())){
   if(transitRide==null||fix==null){update("GPS pendiente · acércate a la parada para subir");return START_STICKY;}
   Network.Stop stop=transitRide.t.calls.get(transitRide.i).stop;
   float meters=distance(fix,stop);
   if(meters>Math.max(120,fix.getAccuracy()*2)){update("Acércate a "+stop.name+" · "+Math.round(meters)+" m");return START_STICKY;}
   transitBoarded=true;transitStatus="L"+transitRide.t.line+" · "+transitRide.t.head+" · Horario programado";
   alert("Avisos de paradas activados");update(transitStatus);return START_STICKY;
  }
  if(active)return START_NOT_STICKY;
  prefs=getSharedPreferences("local",0);track=new Tracker();fix=null;status="Buscando señal GPS…";
  if(transitRide!=null){transitIndex=transitRide.i;transitApproach=-1;transitBoarded=false;transitTargetAlerted=false;}
  getSystemService(NotificationManager.class).createNotificationChannel(new NotificationChannel("guide","Guía de viaje",NotificationManager.IMPORTANCE_LOW));
  try{
   if(checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION)!=android.content.pm.PackageManager.PERMISSION_GRANTED){status="Permiso de ubicación precisa necesario";stopSelf();return START_NOT_STICKY;}
   startForeground(23,note());
   gps=getSystemService(LocationManager.class);
   gps.requestLocationUpdates(LocationManager.GPS_PROVIDER,1000,0,this);
   active=true;stamp=SystemClock.elapsedRealtime();
   String language=prefs.getString("language","es");
   Locale locale="ca".equals(language)?new Locale("ca","ES"):"en".equals(language)?Locale.UK:new Locale("es","ES");
   voice=new TextToSpeech(this,s->{if(s==0&&voice!=null)ready=voice.setLanguage(locale)>=0;});
   timer.postDelayed(new Runnable(){public void run(){if(!active)return;if(SystemClock.elapsedRealtime()-stamp>12000){fix=null;quiet();update(transitRide==null?"Sin señal GPS reciente":"Sin señal GPS · próxima parada según horario: "+transitRide.t.calls.get(Math.min(transitIndex+1,transitRide.j)).stop.name);}timer.postDelayed(this,4000);}},4000);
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
  float allowedAccuracy=transitRide==null?35:50;
  if(!Explore.freshFix(l,6000,allowedAccuracy)){quiet();fix=null;update(transitRide==null?"GPS impreciso · Guía en pausa":"GPS impreciso · próxima parada sigue siendo la prevista");return;}
  if(fix!=null&&l.distanceTo(fix)>70*Math.max(1,(now-stamp)/1000.)+45)return;
  fix=l;stamp=now;
  if(transitRide!=null){updateTransit(l);return;}
  Route r=route;if(r==null)return;
  if(!track.update(r,l.getLatitude(),l.getLongitude(),l.getAccuracy(),now)){
   quiet();update("Fuera de la ruta · Verificando GPS");
   if(r.online&&track.misses>=4){update("Fuera de ruta · Vuelve a planificar");return;}if(track.misses>=4&&roads!=null&&end!=null){
    rerouting=true;update("Recalculando…");
    Place origin=new Place(l.getLatitude(),l.getLongitude(),"GPS"),target=end;
    final Roads graph=roads;
    work.execute(()->{Route candidate=null;try{candidate=graph.route(origin,target,r.mode,avoid,shortest);}catch(RuntimeException ignored){}
     final Route replacement=candidate;timer.post(()->{
     rerouting=false;if(!active||route!=r)return;track.misses=0;
     if(replacement!=null){route=replacement;track=new Tracker();last=-1;update("Ruta actualizada");}
     else update("Sin alternativa local · revisa la ruta");});});
   }return;
  }
   int i=track.maneuver(r);double left=r.dist[i]-track.progress;
   if(GpsPolicy.arrived(r.dist[r.last()]-track.progress,l.getAccuracy())){
    if(last!=-2){if(prefs.getBoolean("arrival",true))alert("Fin de la ruta");last=-2;}update("Fin de la ruta · Pulsa Finalizar");return;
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
 void updateTransit(Location location){
   Network.Ride ride=transitRide;
   if(ride==null)return;
   Network.Stop board=ride.t.calls.get(ride.i).stop;
   if(!transitBoarded){
    float meters=distance(location,board);
    transitStatus=meters<=Math.max(120,location.getAccuracy()*2)
        ?"En "+board.name+" · pulsa He subido para activar avisos"
        :"Ve a "+board.name+" · "+Math.round(meters)+" m aproximadamente";
    update(transitStatus);return;
   }
   int next=transitIndex+1;
   if(next>ride.j){
    update("Fin del trayecto en transporte · "+ride.t.calls.get(ride.j).stop.name);
    return;
   }
   Network.Stop stop=ride.t.calls.get(next).stop;
   float meters=distance(location,stop);
   int remaining=ride.j-transitIndex;
   if(remaining==2&&meters>Math.max(110,location.getAccuracy()*1.8)&&meters<=Math.max(500,location.getAccuracy()*3)&&!transitTargetAlerted){
    alert("Te quedan dos paradas para "+ride.t.calls.get(ride.j).stop.name);
    transitTargetAlerted=true;
   }
   if(meters<=Math.max(110,location.getAccuracy()*1.8)){
    transitIndex=next;transitApproach=-1;transitTargetAlerted=false;
    if(transitIndex>=ride.j){
     alert("Bájate aquí: "+stop.name);
     if(ride.next!=null){
      transitRide=ride.next;transitIndex=transitRide.i;transitBoarded=false;
      alert("Transbordo a línea "+transitRide.t.line+" dirección "+transitRide.t.head);
      transitStatus="Transbordo en "+stop.name+" · L"+transitRide.t.line;
     }else transitStatus="Has llegado a "+stop.name+" · Fin del trayecto";
     update(transitStatus);return;
    }
    next=transitIndex+1;stop=ride.t.calls.get(next).stop;meters=distance(location,stop);
   }
   if(meters<=Math.max(450,location.getAccuracy()*3)&&transitApproach!=next){
    transitApproach=next;
    if(ride.j-transitIndex!=2)alert("Próxima parada: "+stop.name);
   }
   transitStatus="L"+ride.t.line+" · "+ride.t.head+" · Próxima: "+stop.name+" · "+Math.round(meters)+" m · Horario programado";
   update(transitStatus);
 }
 float distance(Location location,Network.Stop stop){
   float[] result=new float[1];Location.distanceBetween(location.getLatitude(),location.getLongitude(),stop.lat,stop.lon,result);return result[0];
 }
 public void onStatusChanged(String p,int s,Bundle b){}
 public void onProviderDisabled(String p){fix=null;quiet();update("GPS desactivado");}
 public void onProviderEnabled(String p){}
 public void onDestroy(){active=false;timer.removeCallbacksAndMessages(null);work.shutdownNow();if(gps!=null)gps.removeUpdates(this);if(voice!=null){voice.stop();voice.shutdown();}if(tone!=null)tone.release();stopForeground(true);fix=null;route=null;end=null;transitRide=null;transitIndex=0;transitBoarded=false;transitStatus="";changed();super.onDestroy();}
}

package com.buddyapps.appandroid;
import android.app.*;
import android.content.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.lang.reflect.*;
import java.util.ArrayList;

/** Test APK only. Uses synthetic release metadata and local exception summaries, no network. */
public final class SettingsSmokeInstrumentation extends Instrumentation {
 @Override public void onCreate(Bundle args){super.onCreate(args);start();}
 private static void require(boolean value,String detail){if(!value)throw new AssertionError(detail);}
 private static Object invoke(Object o,String name,Class<?>[] types,Object... args)throws Exception{
  Method m=o.getClass().getDeclaredMethod(name,types);m.setAccessible(true);return m.invoke(o,args);
 }
 private static ArrayList<String> labels(View v){
  ArrayList<String> out=new ArrayList<>();if(v instanceof TextView){CharSequence value=((TextView)v).getText();if(value!=null)out.add(value.toString());}
  if(v instanceof ViewGroup){ViewGroup g=(ViewGroup)v;for(int i=0;i<g.getChildCount();i++)out.addAll(labels(g.getChildAt(i)));}
  return out;
 }
 private static TextView control(View v,String value){
  if(v instanceof TextView){TextView t=(TextView)v;if(value.contentEquals(t.getText())||value.contentEquals(t.getContentDescription()==null?"":t.getContentDescription()))return t;}
  if(v instanceof ViewGroup){ViewGroup g=(ViewGroup)v;for(int i=0;i<g.getChildCount();i++){TextView found=control(g.getChildAt(i),value);if(found!=null)return found;}}
  return null;
 }
 private static ArrayList<String> panel(SuiteUpdates u)throws Exception{
  Field field=SuiteUpdates.class.getDeclaredField("panel");field.setAccessible(true);Dialog d=(Dialog)field.get(u);
  require(d!=null&&d.isShowing(),"update panel not shown");return labels(d.getWindow().getDecorView());
 }
 private static boolean contains(ArrayList<String> labels,String value){for(String label:labels)if(label.contains(value))return true;return false;}
 private static java.io.File syntheticZip(MainActivity a)throws Exception{
  java.io.File f=new java.io.File(a.getCacheDir(),"qa-local-gtfs.zip");
  try(java.util.zip.ZipOutputStream z=new java.util.zip.ZipOutputStream(new java.io.FileOutputStream(f))){
   String[][] entries={
    {"calendar.txt","service_id,monday,tuesday,wednesday,thursday,friday,saturday,sunday,start_date,end_date\na,1,1,1,1,1,1,1,20270101,20271231\n"},
    {"stops.txt","stop_id,stop_name,stop_lat,stop_lon\na,QA Inicio,39.4,-0.4\nb,QA Fin,39.5,-0.3\n"},
    {"routes.txt","route_id,route_short_name,route_color\nr,QA,123456\n"},
    {"trips.txt","route_id,service_id,trip_id,trip_headsign\nr,a,t,QA Fin\n"},
    {"stop_times.txt","trip_id,arrival_time,departure_time,stop_id,stop_sequence\nt,10:00:00,10:00:00,a,1\nt,10:10:00,10:10:00,b,2\n"}};
   for(String[] pair:entries){z.putNextEntry(new java.util.zip.ZipEntry(pair[0]));z.write(pair[1].getBytes("UTF-8"));z.closeEntry();}
  }
  return f;
 }
 interface UiWork {void run()throws Exception;}
 private void ui(UiWork work)throws Exception{
  final Throwable[] problem={null};
  runOnMainSync(()->{try{work.run();}catch(Throwable ex){problem[0]=ex;}});
  if(problem[0]!=null)throw new AssertionError(problem[0]);waitForIdleSync();
 }
 private void capture(MainActivity activity,String name)throws Exception{
  waitForIdleSync();SystemClock.sleep(220);
  android.graphics.Bitmap image=getUiAutomation().takeScreenshot();require(image!=null,"screenshot "+name);
  try(java.io.FileOutputStream out=new java.io.FileOutputStream(new java.io.File(activity.getCacheDir(),name+".png"))){require(image.compress(android.graphics.Bitmap.CompressFormat.PNG,100,out),"screenshot encoded");}finally{image.recycle();}
 }
 @Override public void onStart(){
  Bundle result=new Bundle();MainActivity a=null;
  try{
   Context target=getTargetContext();require(target.getPackageName().endsWith(".debug"),"Only debug package allowed");
   require(!java.util.Arrays.asList(target.getAssets().list("")).contains("portales.tsv"),"restricted Catastro index absent");
   target.getSharedPreferences("local",0).edit().putBoolean("suite-onboarding-complete",true).putString("language","es").commit();
   target.getSharedPreferences("mouvlc-diagnostics",0).edit().clear().commit();
   a=(MainActivity)startActivitySync(new Intent(target,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TASK));waitForIdleSync();
   final MainActivity activity=a;
   long until=SystemClock.elapsedRealtime()+30000;
   while(Guide.roads==null&&SystemClock.elapsedRealtime()<until)SystemClock.sleep(100);
   require(Guide.roads!=null && Guide.roads.portals("Calle Bétera 11 Burjassot",39.47,-.38).isEmpty(),"base map loaded without Catastro");
   require(!Guide.roads.search(Roads.approximateStreet("Bétera 11 Burjassot"),39.47,-.38).isEmpty(),"offline approximate street search");
   long launchUntil=SystemClock.elapsedRealtime()+5000;final boolean[] launched={false};
   while(!launched[0]&&SystemClock.elapsedRealtime()<launchUntil){runOnMainSync(()->launched[0]=activity.launchOverlay==null);if(!launched[0])SystemClock.sleep(100);}
   require(launched[0]&&!LaunchSplash.shouldPlay(),"cold splash completed once");
   ui(()->{
    require(activity.explore.navHud!=null && activity.explore.navHud.getParent()==activity.explore.root && activity.explore.navHud.getVisibility()==View.GONE,"inactive navigation HUD attached once and hidden");
    for(int i=0;i<activity.explore.navHud.getChildCount();i++)require(activity.explore.navHud.getChildAt(i).getParent()==activity.explore.navHud,"navigation HUD single-parent child");
   });
   final Roads.Place original=new Roads.Place(39.4672,-.3774,"QA origen manual"),destination=new Roads.Place(39.4581,-.3539,"QA destino");
   ui(()->{Explore map=activity.explore;map.start=original;map.end=destination;map.mode=1;map.plan();});
   long untilRoute=SystemClock.elapsedRealtime()+15000;boolean[] routeReady={false};
   while(!routeReady[0]&&SystemClock.elapsedRealtime()<untilRoute){runOnMainSync(()->routeReady[0]=activity.explore.route!=null);if(!routeReady[0])SystemClock.sleep(120);}
   require(routeReady[0],"actual offline car route calculated");
   ui(()->{
    Explore map=activity.explore;Roads.Route previous=map.route;
    require(contains(labels(map.panel),"Estimación")&&contains(labels(map.panel),"Iniciar"),"car route result and guide entry visible");
    android.location.Location fix=new android.location.Location("synthetic-offline");
    fix.setLatitude(39.47);fix.setLongitude(-.38);fix.setAccuracy(8);fix.setElapsedRealtimeNanos(SystemClock.elapsedRealtimeNanos());
    int token=map.token;
    map.applyLocation(fix,false);
    require(map.start==original&&map.end==destination&&map.token==token&&map.route==previous,"centering GPS preserves selected route and calculation");
    require(map.previewFix!=null&&map.previewFix.getLatitude()==39.47,"fresh preview");
    fix.setElapsedRealtimeNanos(SystemClock.elapsedRealtimeNanos()-30000000000L);
    map.applyLocation(fix,true);
    require(map.start==original,"stale fix cannot replace manual origin");
    fix.setElapsedRealtimeNanos(SystemClock.elapsedRealtimeNanos());
    map.applyLocation(fix,true);
    require(map.start!=original&&map.end==destination&&map.start.lat==39.47,"explicit fresh origin changes route");
    map.start=original;map.end=destination;map.selectMode(3);
   });
   untilRoute=SystemClock.elapsedRealtime()+15000;routeReady[0]=false;
   while(!routeReady[0]&&SystemClock.elapsedRealtime()<untilRoute){runOnMainSync(()->routeReady[0]=activity.explore.route!=null&&activity.explore.route.mode==8);if(!routeReady[0])SystemClock.sleep(120);}
   require(routeReady[0],"actual offline walking route calculated");
   capture(activity,"qa-gps-walking");
   ui(()->{Explore map=activity.explore;map.start=map.end=null;map.previewFix=null;map.mode=1;map.plan();});
   Class<?> release=Class.forName("com.buddyapps.appandroid.SuiteUpdates$Release");Constructor<?> constructor=release.getDeclaredConstructors()[0];constructor.setAccessible(true);
   Object r=constructor.newInstance("v2.0.6","2.0.6","MouVLC-2.0.6.apk",new String(new char[64]).replace('\0','a'),33L,100L,"Notas sintéticas");
   SuiteUpdates u=activity.updates;
   ui(()->{
    invoke(u,"offer",new Class<?>[]{release},r);
    Field f=SuiteUpdates.class.getDeclaredField("panel");f.setAccessible(true);Dialog offered=(Dialog)f.get(u);
    TextView later=control(offered.getWindow().getDecorView(),"Más tarde");
    require(later!=null&&later.performClick(),"real Later action");
    require(f.get(u)==null,"Later dismisses offer");
    SharedPreferences prefs=activity.getSharedPreferences("suite-updates",0);
    require(prefs.getLong("dismissed_version",-1)==33L&&UpdatePolicy.shouldPrompt(true,System.currentTimeMillis(),33L,33L,prefs.getLong("dismissed_at",0)),"manual check bypasses snooze");
    TextView mapAction=control(activity.explore.top,"Buscar actualizaciones");
    require(mapAction!=null&&mapAction.performClick(),"updates directly reachable on map after Later");
    require(contains(panel(u),"Actualizaciones de MouVLC"),"same update panel opens after Later");
   });capture(activity,"qa-after-later");
   ui(()->{invoke(u,"detach",new Class<?>[]{});});
   ui(()->{
    invoke(u,"offer",new Class<?>[]{release},r);
    ArrayList<String> shown=panel(u);require(contains(shown,"2.0.6")&&contains(shown,"Notas sintéticas")&&contains(shown,"100 bytes")&&contains(shown,"Actualizar ahora")&&contains(shown,"Más tarde")&&contains(shown,"Disponible"),"offer hero/version, notes, size, actions");
   });capture(activity,"qa-update-offer");
   ui(()->{
    invoke(u,"renderDownload",new Class<?>[]{release},r);
    Field started=SuiteUpdates.class.getDeclaredField("downloadStartedAt");started.setAccessible(true);started.setLong(u,SystemClock.elapsedRealtime()-1000);
    invoke(u,"progress",new Class<?>[]{release,long.class,boolean.class},r,50L,false);
    require(contains(panel(u),"50% · 50 / 100 bytes")&&contains(panel(u),"Velocidad:")&&contains(panel(u),"Cancelar descarga"),"real progress renderer and speed/cancel");
   });capture(activity,"qa-update-progress");
   ui(()->{invoke(u,"progress",new Class<?>[]{release,long.class,boolean.class},r,100L,true);require(contains(panel(u),"Verificando actualización")&&contains(panel(u),"SHA-256")&&!contains(panel(u),"Descargando"),"verification hero and state");});capture(activity,"qa-update-verify");
   ui(()->{invoke(u,"rejected",new Class<?>[]{release},r);require(contains(panel(u),"Reintentar"),"error retry");});capture(activity,"qa-update-error");
   ui(()->{
    invoke(u,"verified",new Class<?>[]{java.io.File.class,release},new java.io.File(activity.getCacheDir(),"unused-synthetic.apk"),r);
    require(contains(panel(u),"Android te pedirá confirmar")&&contains(panel(u),"Instalar"),"explicit installation action");
   });capture(activity,"qa-update-install");
   ui(()->{
    Field active=SuiteUpdates.class.getDeclaredField("downloadActive");active.setAccessible(true);Field cancelled=SuiteUpdates.class.getDeclaredField("cancelRequested");cancelled.setAccessible(true);
    active.setBoolean(u,true);cancelled.setBoolean(u,false);u.detach();require(cancelled.getBoolean(u),"cancel signal on closing active download");active.setBoolean(u,false);cancelled.setBoolean(u,false);
    for(int i=0;i<10;i++)CrashLog.record(activity,new IllegalStateException("synthetic private route 39.1234, -0.1234"));
    require(CrashLog.history(activity).length()==8,"bounded crash history");
    String report=CrashLog.report(activity);require(!report.contains("synthetic")&&!report.contains("39.1234")&&!report.contains("-0.1234"),"no location or message in report");
    target.getSharedPreferences("mouvlc-diagnostics",0).edit().clear().commit();
   });
   java.io.File zip=syntheticZip(activity);
   runOnMainSync(()->activity.onActivityResult(713,Activity.RESULT_OK,new Intent().setData(android.net.Uri.fromFile(zip))));
   final boolean[] done={false};
   long importUntil=SystemClock.elapsedRealtime()+20000;
   while(!done[0]&&SystemClock.elapsedRealtime()<importUntil){
    runOnMainSync(()->done[0]=!activity.busy&&activity.p==3&&activity.net!=null&&activity.net.stops.size()==2);
    if(!done[0])SystemClock.sleep(100);
   }
   require(done[0],"synthetic file imported from actual Activity result");
   java.io.File targetFile=new java.io.File(activity.getFilesDir(),"feed3.zip");
   require(targetFile.isFile()&&targetFile.length()==zip.length(),"valid local GTFS persisted");
   zip.delete();

   result.putString("stream","PASS cold splash, offer, bytes/percent/speed/cancel, verify, rejected/retry, install confirmation, bounded privacy-safe crash summaries, synthetic local GTFS import; synthetic only.\n");finish(Activity.RESULT_OK,result);
  }catch(Throwable ex){result.putString("stream","FAIL "+android.util.Log.getStackTraceString(ex));finish(Activity.RESULT_CANCELED,result);}
 }
}

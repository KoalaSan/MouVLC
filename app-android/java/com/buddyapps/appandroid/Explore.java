package com.buddyapps.appandroid;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.*;
import android.view.*;
import android.widget.*;
import android.location.*;
import android.os.*;
import android.net.Uri;
import java.util.*;
import java.util.concurrent.*;
import java.time.*;
import java.net.*;
import java.io.*;
import org.json.*;
import static com.buddyapps.appandroid.Roads.*;
import static com.buddyapps.appandroid.Network.*;

class Explore {
 final MainActivity a;final SharedPreferences prefs;
 final ExecutorService worker=Executors.newSingleThreadExecutor();
 Future<?> calculation;Place start,end;Route route,walkToStop,walkFromStop;int mode=1,token;boolean expanded,follow=true,locating,wasActive;
 String message="Preparando la red local…";
 Network.Ride publicRide;List<Network.Ride> publicRides=Collections.emptyList();Network.Trip publicTrip;Network.Stop selectedPublicStop;
 static class PublicPlan{List<Network.Ride> rides=Collections.emptyList();Route access,egress;String message="";}
 PublicPlan publicPlan;
 boolean publicQueried;Location previewFix;
 Street map;FrameLayout root;LinearLayout panel,top;TextView prompt,guide,metrics;boolean boardState;
 final String[] modes={"Coche","Moto","Bici","A pie","Bus / metro","Tren"};
 final int[] icons={R.drawable.nav_car,R.drawable.nav_arrow,R.drawable.nav_bike,R.drawable.nav_foot,R.drawable.nav_bus,R.drawable.nav_train};
 final Runnable callback=()->sync();
 int dp(int x){return a.dp(x);}
 boolean yes(String k){return prefs.getBoolean(k,false);}
 int avoid(){return (yes("toll")?1:0)+(yes("highway")?2:0)+(yes("stairs")?4:0);}
 boolean autoLocationStarted;
 Explore(MainActivity activity){
  a=activity;prefs=a.prefs;Guide.listener=callback;
  if(Guide.active){route=Guide.route;end=Guide.end;mode=Guide.transitRide!=null?16:route.mode;publicRide=Guide.transitRide;wasActive=true;}
  if(Guide.roads==null)worker.execute(()->{
   try{Guide.roads=new Roads(a.getAssets().open("valencia.bin"));a.runOnUiThread(()->{message="";if(end!=null&&start!=null&&!Guide.active)plan();else refresh();});}
   catch(Exception e){a.runOnUiThread(()->{message="No se pudo leer el mapa local";refresh();});}
  });else message="";
 }
 void close(){if(Guide.listener==callback)Guide.listener=null;worker.shutdownNow();cancelGPS();}
 class Street extends Plot {
  Street(){super(Explore.this.a,null,s->{selectedPublicStop=s;expanded=true;refresh();});stops=mode==16&&host.net!=null?host.net.stops.values():Collections.emptyList();zoom=14;}
  void hold(float x,float y){
   if(Guide.active)return;
   double lon=(cx+(x-getWidth()/2)/world())*360-180,lat=Math.toDegrees(Math.atan(Math.sinh(Math.PI*(1-2*(cy+(y-getHeight()/2)/world())))));
   choose(new Place(lat,lon,String.format(Locale.ROOT,"%.5f, %.5f",lat,lon)));
  }
  public boolean onTouchEvent(MotionEvent e){if(e.getAction()==MotionEvent.ACTION_MOVE)follow=false;return super.onTouchEvent(e);}
  void point(Canvas c,double lat,double lon,int color){
   float px=x(mx(lon)),py=y(my(lat));pen.setColor(Color.WHITE);c.drawCircle(px,py,10*u,pen);pen.setColor(color);c.drawCircle(px,py,7*u,pen);
  }
  void drawWalk(Canvas c,Route walk,int color){
   if(walk==null)return;
   Path p=new Path();for(int i=0;i<walk.lat.length;i++){float xx=x(mx(walk.lon[i])),yy=y(my(walk.lat[i]));if(i==0)p.moveTo(xx,yy);else p.lineTo(xx,yy);}
   pen.setStyle(Paint.Style.STROKE);pen.setStrokeWidth(7*u);pen.setColor(Color.WHITE);c.drawPath(p,pen);
   pen.setStrokeWidth(4*u);pen.setColor(color);pen.setPathEffect(new DashPathEffect(new float[]{8*u,6*u},0));c.drawPath(p,pen);pen.setPathEffect(null);pen.setStyle(Paint.Style.FILL);
  }
  void drawRideStops(Canvas c,Network.Ride ride){
   for(int i=ride.i;i<=ride.j;i++){
    Network.Call call=ride.t.calls.get(i);float sx=x(mx(call.stop.lon)),sy=y(my(call.stop.lat));
    pen.setColor(Color.WHITE);c.drawCircle(sx,sy,7*u,pen);pen.setColor(0xff1263d5);c.drawCircle(sx,sy,4*u,pen);
   }
  }
  protected void onDraw(Canvas c){
   c.drawColor(host.dark?0xff243443:0xffe6edf2);streets(c);
   if(mode==16&&host.net!=null){
    drawWalk(c,walkToStop,0xff00a47a);
    drawWalk(c,walkFromStop,0xffe89022);
    pen.setStyle(Paint.Style.STROKE);pen.setStrokeWidth(5*u);
    for(Network.Trace t:host.net.traces.values()){
     Path p=new Path();boolean start=false;
     for(int i=0;i<t.count;i+=2){
      float xx=x(t.xy[i]),yy=y(t.xy[i+1]);
      if(!start){p.moveTo(xx,yy);start=true;}else p.lineTo(xx,yy);
     }
     int color=host.blue;try{color=Color.parseColor("#"+t.color);}catch(Exception ignored){}
     boolean selected=publicRide!=null&&(publicRide.t.line.equals(t.line)||publicRide.next!=null&&publicRide.next.t.line.equals(t.line));
     if(selected){pen.setColor(host.dark?0xff061322:Color.WHITE);pen.setStrokeWidth(7*u);c.drawPath(p,pen);}
     pen.setColor(color);pen.setStrokeWidth((selected?4:2)*u);pen.setAlpha(selected?235:60);c.drawPath(p,pen);pen.setAlpha(255);
    }
    if(publicRide!=null){
     pen.setStyle(Paint.Style.FILL);
     drawRideStops(c,publicRide);
     if(publicRide.next!=null)drawRideStops(c,publicRide.next);
    }
    pen.setStyle(Paint.Style.FILL);
   }
   Route r=Explore.this.route;
   if(r!=null){
    Path p=new Path();for(int i=0;i<r.lat.length;i++){float xx=x(mx(r.lon[i])),yy=y(my(r.lat[i]));if(i==0)p.moveTo(xx,yy);else p.lineTo(xx,yy);}
    pen.setStyle(Paint.Style.STROKE);pen.setStrokeWidth(9*u);pen.setColor(Color.WHITE);c.drawPath(p,pen);
    pen.setStrokeWidth(5*u);pen.setColor(r.mode==4?0xff008664:0xff1263d5);if(r.mode==8)pen.setPathEffect(new DashPathEffect(new float[]{6*u,8*u},0));c.drawPath(p,pen);pen.setPathEffect(null);pen.setStyle(Paint.Style.FILL);
   }
   if(start!=null)point(c,start.lat,start.lon,0xff086ada);if(end!=null)point(c,end.lat,end.lon,0xffec522a);
   if(previewFix!=null&&(!Guide.active||Guide.fix==null))point(c,previewFix.getLatitude(),previewFix.getLongitude(),0xff00886a);
   if(Guide.fix!=null)point(c,Guide.fix.getLatitude(),Guide.fix.getLongitude(),0xff00886a);
  }
  void center(double lat,double lon,double z){cx=mx(lon);cy=my(lat);zoom=z;invalidate();}
  void fit(){
    if(mode==16&&publicRide!=null){
     Place first=start!=null?start:new Place(publicRide.t.calls.get(publicRide.i).stop.lat,publicRide.t.calls.get(publicRide.i).stop.lon,"");
     Network.Ride finalRide=publicRide.next==null?publicRide:publicRide.next;
     Place last=end!=null?end:new Place(finalRide.t.calls.get(finalRide.j).stop.lat,finalRide.t.calls.get(finalRide.j).stop.lon,"");
     double km=distance(first.lat,first.lon,last.lat,last.lon)/1000;
     double z=km<1?15:km<3?14:km<8?13:12;
     center((first.lat+last.lat)/2,(first.lon+last.lon)/2,z);
     return;
    }
    if(route==null){Place p=end!=null?end:start;if(p!=null)center(p.lat,p.lon,15);return;}
   double l=1,t=1,b=0,r=0;for(int i=0;i<route.lat.length;i++){double x=mx(route.lon[i]),y=my(route.lat[i]);l=Math.min(l,x);r=Math.max(r,x);t=Math.min(t,y);b=Math.max(b,y);}
   int width=getWidth(),height=getHeight();if(width<1||height<1)return;
   int inset=top.getHeight(),bottom=panel.getHeight()+dp(24);
   if(land()){bottom=0;width-=panel.getWidth();}
   zoom=Math.min(17,Math.max(9,Math.log(Math.min(width*.72/Math.max(1e-8,r-l),Math.max(dp(80),height-inset-bottom)*.76/Math.max(1e-8,b-t))/(256*u))/Math.log(2)));
   cx=(l+r)/2+(getWidth()-width)/2/world();cy=(t+b)/2+(bottom-inset)/2/world();invalidate();
  }
 }
 boolean land(){return a.getResources().getConfiguration().orientation==2;}
 void floatView(View v,int w,int h,int g,int x,int y){
  FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(w,h,g);lp.setMargins(dp(x),dp(y),dp(x),dp(y));root.addView(v,lp);v.setElevation(dp(4));
 }
 TextView btn(LinearLayout l,String text,int icon,Runnable action){TextView v=a.button(l,text,icon,action);v.setTextSize(14);v.setMinHeight(dp(46));return v;}
 void show(){
  Guide.listener=callback;
  root=new FrameLayout(a);root.setBackgroundColor(a.bg);root.setOnApplyWindowInsetsListener((v,i)->{v.setPadding(i.getSystemWindowInsetLeft(),i.getSystemWindowInsetTop(),i.getSystemWindowInsetRight(),i.getSystemWindowInsetBottom());return i;});
  map=new Street();root.addView(map,-1,-1);top=a.box(false);panel=a.box(false);panel.setBackground(a.shape(a.card,24));panel.setPadding(dp(12),0,dp(12),dp(10));
  floatView(top,land()?dp(330):-1,-2,Gravity.TOP|Gravity.START,10,8);
  floatView(panel,land()?dp(305):-1,-2,Gravity.BOTTOM|Gravity.END,8,6);
  LinearLayout controls=a.box(false);
  for(int dir:new int[]{1,-1,0}){TextView z=btn(controls,dir==1?"+":dir<0?"−":"◎",0,()->{if(dir==0){follow=true;if(Guide.active)sync();else gps();}else map.change(map.zoom+dir,map.getWidth()/2,map.getHeight()/2);});z.setTextSize(23);z.setContentDescription(dir==0?"Mi ubicación":dir>0?"Ampliar":"Reducir");}
  floatView(controls,dp(52),-2,Gravity.CENTER_VERTICAL|Gravity.END,9,0);
  TextView credit=new TextView(a);credit.setText(" © OpenStreetMap contributors ");credit.setTextSize(11);credit.setTextColor(0xff103450);credit.setBackgroundColor(0xeeffffff);credit.setOnClickListener(v->a.open("https://www.openstreetmap.org/copyright"));
  floatView(credit,-2,-2,Gravity.BOTTOM|Gravity.START,10,0);
  panel.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->credit.setTranslationY(land()?-dp(5):-v.getHeight()-dp(9)));
  a.setContentView(root);root.requestApplyInsets();refresh();map.post(()->{
   if(Guide.active)sync();
   else{
    map.fit();
    if(start==null&&!autoLocationStarted&&!locating){
     autoLocationStarted=true;
     navigation=false;
     gps();
    }
   }
  });
 }
 void selectMode(int index){
  int provider=index==5?2:index==4&&a.p==2?0:a.p;
  if(index>=4&&provider!=a.p){
   if(a.busy){toast("Espera a que termine la descarga actual");return;}
   a.p=provider;prefs.edit().putInt("provider",provider).apply();a.net=null;
   publicRide=null;publicRides=Collections.emptyList();publicQueried=false;walkToStop=walkFromStop=null;
  }
  mode=index>=4?16:1<<index;plan();
 }
 void refresh(){
  if(a.tab!=5||panel==null||a.isDestroyed())return;top.removeAllViews();panel.removeAllViews();
  if(mode==16&&a.net!=null&&start!=null&&end!=null&&!publicQueried){plan();return;}
  if(Guide.active){
   guide=a.label(top,Guide.status,20,true);guide.setBackground(a.shape(0xff006354,20));guide.setTextColor(Color.WHITE);guide.setPadding(dp(16),dp(16),dp(16),dp(16));
   metrics=a.label(panel,Guide.transitRide!=null?"Seguimiento del teléfono · horario programado":"GPS",16,true);LinearLayout l=a.box(true);a.add(panel,l);
   boardState=Guide.transitBoarded;
   if(Guide.transitRide!=null&&!Guide.transitBoarded)btn(l,"He subido",0,()->a.startService(new Intent(a,Guide.class).setAction("BOARD")));
   btn(l,"Avisos",0,this::settings);btn(l,"Finalizar",0,()->a.stopService(new Intent(a,Guide.class))).setTextColor(0xffe64a32);
   sync();return;
  }
  prompt=btn(top,end==null?"¿Adónde vas?":end.name,R.drawable.nav_search,()->search(false,""));prompt.setSingleLine();prompt.setTextSize(18);prompt.setElevation(dp(3));
  HorizontalScrollView modeScroll=new HorizontalScrollView(a);
  modeScroll.setHorizontalScrollBarEnabled(false);
  modeScroll.setBackground(a.shape(a.card,22));
  LinearLayout choices=a.box(true);modeScroll.addView(choices,-1,-2);a.add(top,modeScroll);
  for(int i=0;i<6;i++){
   int j=i;
   TextView v=btn(choices,modes[i],0,()->selectMode(j));
   v.setMinWidth(dp(78));
   int profile=j>=4?16:1<<j;
   boolean selected=profile==mode&&(j<4||j==4&&a.p!=2||j==5&&a.p==2);
   android.graphics.drawable.Drawable icon=a.getDrawable(icons[i]).mutate();
   icon.setTint(selected?Color.WHITE:a.ink);
   v.setCompoundDrawablesWithIntrinsicBounds(null,icon,null,null);
   v.setPadding(dp(6),dp(4),dp(6),dp(4));v.setTextSize(11);
   if(selected)primary(v);
  }
  if(mode==16){
   TextView operator=btn(top,a.net==null?"Red: "+names[a.p]:"Red: "+names[a.p]+" · Horarios",0,()->{
    if(Guide.active)return;
    new AlertDialog.Builder(a).setTitle("Red de transporte").setItems(Network.names,(dialog,index)->{
     if(a.p==index)return;
     a.p=index;prefs.edit().putInt("provider",index).apply();a.net=null;publicRide=null;publicRides=Collections.emptyList();publicQueried=false;walkToStop=walkFromStop=null;
     a.load(false);
    }).show();
   });
   operator.setTextSize(12);
  }
  TextView handle=a.label(panel,expanded?"⌄":"━",14,true);handle.setGravity(Gravity.CENTER);handle.setPadding(0,0,0,0);handle.setOnClickListener(v->{expanded=!expanded;refresh();});
  panel.setOnTouchListener(new View.OnTouchListener(){float y;public boolean onTouch(View v,MotionEvent e){if(e.getAction()==0)y=e.getRawY();if(e.getAction()==1&&Math.abs(y-e.getRawY())>dp(25)){expanded=y>e.getRawY();refresh();}return true;}});
  handle.setOnTouchListener(panelTouch());
  if(mode==16){
   if(publicRide!=null){
    Network.Ride finalRide=publicRide.next==null?publicRide:publicRide.next;
    String origin=publicRide.t.calls.get(publicRide.i).stop.name;
    String destination=finalRide.t.calls.get(finalRide.j).stop.name;
    String alternatives=publicRides.size()>1?" · "+publicRides.size()+" alternativas":"";
    TextView v=a.label(panel,"L"+publicRide.t.line+" · "+Network.clock(publicRide.start)+" → "+Network.clock(finalRide.end)+"\n"+origin+" → "+destination+" · Horario programado"+alternatives,16,true);
    v.setTextColor(a.dark?0xff64e2b4:0xff00654c);
    v.setOnClickListener(w->publicSteps());
   }else a.label(panel,message.isEmpty()?"Sin horarios locales en este intervalo":message,18,true);
   if(publicRide!=null)a.label(panel,walkToStop==null?"Acceso a pie sin ruta en la red local":"Camina a "+publicRide.t.calls.get(publicRide.i).stop.name+" · "+walkToStop.summary(),14,false);
   if(publicRide!=null)a.label(panel,walkFromStop==null?"Salida a pie sin ruta en la red local":"Desde la última parada · "+walkFromStop.summary(),14,false);
  }else if(route!=null){TextView v=a.label(panel,route.summary()+"  ·  Estimación",18,true);v.setTextColor(a.dark?0xff64e2b4:0xff00654c);v.setOnClickListener(w->steps());}
  else a.label(panel,message.isEmpty()?(end==null?"Explora València":"Elige el origen"):message,18,true);
  if(mode==16&&start==null){
   LinearLayout l=a.box(true);a.add(panel,l);
   btn(l,"Mi ubicación",0,this::gps);
   btn(l,"Elegir origen",0,()->search(true,""));
  }
  if(start!=null||end!=null){
   LinearLayout l=a.box(true);a.add(panel,l);TextView v=btn(l,start==null?"Elegir origen":start.name,0,()->search(true,""));v.setSingleLine();
   if(end!=null&&start!=null)btn(l,"⇅ Invertir",0,()->{Place p=start;start=end;end=p;plan();});
   btn(l,"Limpiar",0,()->{start=end=null;plan();});
  }else if(!land())a.label(panel,"Busca un lugar o mantén pulsado el mapa.",14,false);
  if(expanded&&!land()){
   LinearLayout l=a.box(true);a.add(panel,l);btn(l,"Casa",0,()->saved("Casa"));btn(l,"Trabajo",0,()->saved("Trabajo"));btn(l,"Coche",0,()->saved("Coche"));
   if(end!=null){l=a.box(true);a.add(panel,l);btn(l,"Guardar",0,()->save(end));btn(l,"Compartir",0,()->share(end));}
  }
  if(expanded&&mode==16&&publicRide!=null){
   if(publicRides.size()>1){
    a.label(panel,"Alternativas · horarios programados",14,true);
    for(Network.Ride option:publicRides){
     Network.Ride finalLeg=option.next==null?option:option.next;
     btn(panel,"L"+option.t.line+" · "+Network.clock(option.start)+" → "+Network.clock(finalLeg.end),0,()->selectPublicRide(option));
    }
   }
   Network.Ride finalLeg=publicRide.next==null?publicRide:publicRide.next;
   a.label(panel,"Paradas · bájate en "+finalLeg.t.calls.get(finalLeg.j).stop.name,15,true);
   ScrollView stopsScroll=new ScrollView(a);LinearLayout stops= a.box(false);stopsScroll.addView(stops);a.add(panel,stopsScroll);
   stopsScroll.getLayoutParams().height=dp(170);
   for(int i=publicRide.i;i<=publicRide.j;i++)addPublicStop(stops,publicRide,i);
   if(publicRide.next!=null){
    a.label(stops,"Transbordo · L"+publicRide.next.t.line+" "+publicRide.next.t.head,14,true);
    for(int i=publicRide.next.i;i<=publicRide.next.j;i++)addPublicStop(stops,publicRide.next,i);
   }
  }
  if(mode==16&&selectedPublicStop!=null&&a.net!=null){
   Network.Stop stop=selectedPublicStop;
   a.label(panel,stop.name+" · Parada "+stop.id,15,true);
   List<String> lines=new ArrayList<>();
   a.net.byLine.forEach((line,stops)->{if(stops.contains(stop))lines.add(line);});
   a.label(panel,"Líneas "+String.join(", ",lines),13,false);
   List<Departure> departures=departures(stop);
   for(int i=0;i<Math.min(3,departures.size());i++){
    Departure d=departures.get(i);a.label(panel,Network.clock(d.time)+" · L"+d.line+" "+d.head,13,false);
   }
   LinearLayout actions=a.box(true);a.add(panel,actions);
   btn(actions,"Origen",0,()->{start=place(stop);selectedPublicStop=null;plan();});
   btn(actions,"Destino",0,()->{end=place(stop);selectedPublicStop=null;plan();});
  }
  LinearLayout actions=a.box(true);a.add(panel,actions);btn(actions,"Más",0,this::menu);
  if(route!=null||mode==16&&publicRide!=null)btn(actions,"Paradas",0,route!=null?this::steps:this::publicSteps);else btn(actions,"Avisos",0,this::settings);
  String actionText=Guide.active?"Finalizar":route!=null?"Iniciar":mode==16?(publicRide!=null?"Seguir viaje":start==null?"Mi ubicación":end==null?"Elegir destino":"Consultar"):end==null?"Buscar":start==null?"Usar GPS":"Calcular";
  TextView action=btn(actions,actionText,0,()->{
   if(Guide.active){a.stopService(new Intent(a,Guide.class));return;}
   if(route!=null)begin();
   else if(mode==16&&publicRide!=null)beginTransit();
   else if(mode==16&&start==null)gps();
   else if(end==null)search(false,"");
   else if(start==null)gps();
   else plan();
  });primary(action);
  map.invalidate();
 }
 View.OnTouchListener panelTouch(){return new View.OnTouchListener(){float y;public boolean onTouch(View v,MotionEvent e){if(e.getAction()==0)y=e.getRawY();if(e.getAction()==1){float dy=y-e.getRawY();expanded=Math.abs(dy)<dp(15)?!expanded:dy>0;refresh();}return true;}};}
 void primary(TextView t){t.setTextColor(Color.WHITE);t.setBackground(a.shape(0xff095fc8,22));}
 void toast(String s){Toast.makeText(a,s,Toast.LENGTH_LONG).show();}
 void sync(){
  if(a.isDestroyed()||a.tab!=5)return;
  if(!Guide.active){if(wasActive){wasActive=false;route=null;publicRide=null;publicRides=Collections.emptyList();publicQueried=false;start=null;previewFix=null;message="Guía finalizada";a.getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);refresh();}return;}
  if(!wasActive||guide==null){wasActive=true;refresh();return;}
  if(Guide.transitRide!=null&&boardState!=Guide.transitBoarded){refresh();return;}
  a.getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);route=Guide.route;
  if(Guide.transitRide!=null)publicRide=Guide.transitRide;
  guide.setText(Guide.status);
  Location l=Guide.fix;String info="Esperando GPS";
  metrics.setTextColor(a.ink);metrics.setBackground(null);metrics.setPadding(0,0,0,0);
  if(Guide.transitRide!=null){
   info="Seguimiento del teléfono · horario programado · "+(l==null?"sin señal GPS":("±"+Math.round(l.getAccuracy())+" m"));
   if(l!=null&&follow)map.center(l.getLatitude(),l.getLongitude(),16);
  }else if(l!=null&&route!=null){
   if(follow)map.center(l.getLatitude(),l.getLongitude(),16);
   int index=Math.max(0,Math.min(Guide.track.index,route.last()));
   int limit=route.limits[index];double remaining=route.dist[route.last()]-Guide.track.progress;
   info=meters(remaining)+" restantes · ±"+Math.round(l.getAccuracy())+" m";
   if(route.mode==CAR||route.mode==MOTO){
    info+=(l.hasSpeed()?" · "+Math.round(l.getSpeed()*3.6)+" km/h":" · Velocidad sin señal");
    info+=limit>0?" · Límite OSM "+limit+" km/h":" · Límite OSM desconocido";
    boolean overLimit=limit>0&&l.hasSpeed()&&l.getSpeed()*3.6>limit+prefs.getInt("tolerance",5);
    metrics.setTextColor(overLimit?Color.WHITE:a.ink);
    metrics.setBackground(overLimit?a.shape(0xffc62828,12):null);
    int inset=overLimit?dp(8):0;metrics.setPadding(inset,inset,inset,inset);
   }else{
    metrics.setTextColor(a.ink);metrics.setBackground(null);metrics.setPadding(0,0,0,0);
   }
  }
  metrics.setText(info);map.invalidate();
 }
 boolean back(){if(Guide.active){a.moveTaskToBack(true);return true;}if(expanded){expanded=false;refresh();return true;}if(end!=null){end=null;plan();return true;}return false;}
 List<Network.Stop> nearbyStops(Place place){
  List<Network.Stop> stops=new ArrayList<>(a.net.stops.values());
  stops.sort(Comparator.comparingDouble(s->distance(place.lat,place.lon,s.lat,s.lon)));
  List<Network.Stop> result=new ArrayList<>();
  for(Network.Stop stop:stops){
   if(distance(place.lat,place.lon,stop.lat,stop.lon)>2500)break;
   result.add(stop);if(result.size()==3)break;
  }
  return result;
 }
 static class Departure{long time;String line,head;Departure(long time,String line,String head){this.time=time;this.line=line;this.head=head;}}
 List<Departure> departures(Network.Stop stop){
  List<Departure> result=new ArrayList<>();ZonedDateTime now=ZonedDateTime.now(Network.TZ);
  for(int offset=0;offset<=1;offset++){
   LocalDate date=now.toLocalDate().plusDays(offset);long base=Network.zero(date);
   Set<String> active=a.net.active(date);
   for(Network.Trip trip:a.net.trips.values())if(active.contains(trip.service)){
    for(Network.Call call:trip.calls)if(call.stop==stop&&call.board){
     long departure=base+call.d;if(departure>=now.toEpochSecond()&&departure<now.toEpochSecond()+86400){
      result.add(new Departure(departure,trip.line,trip.head));
     }
    }
   }
  }
  result.sort(Comparator.comparingLong(d->d.time));
  return result;
 }
 Place place(Network.Stop stop){return new Place(stop.lat,stop.lon,stop.name);}
 Route walking(Place from,Network.Stop to){return Guide.roads.route(from,place(to),WALK,avoid(),false);}
 Route walking(Network.Stop from,Place to){return Guide.roads.route(place(from),to,WALK,avoid(),false);}
 PublicPlan publicPlan(Place origin,Place destination){
  PublicPlan result=new PublicPlan();
  List<Network.Stop> starts=nearbyStops(origin),ends=nearbyStops(destination);
  if(starts.isEmpty()||ends.isEmpty()){result.message="No hay paradas de transporte dentro de 2,5 km";return result;}
  Map<String,Network.Ride> unique=new HashMap<>();
  Map<Network.Stop,Route> access=new HashMap<>();
  long now=ZonedDateTime.now(Network.TZ).toEpochSecond();
  for(Network.Stop from:starts){
   Route walk=walking(origin,from);access.put(from,walk);
   long walkSeconds=walk==null?0:walk.seconds;
   for(Network.Stop to:ends){
    if(from==to)continue;
    ZonedDateTime departure=Instant.ofEpochSecond(now+walkSeconds).atZone(Network.TZ);
    for(Network.Ride ride:a.net.find(from,to,departure,false)){
     String key=ride.t.line+"|"+ride.start+"|"+ride.t.calls.get(ride.j).stop.id;
     unique.put(key,ride);
    }
   }
  }
  if(unique.isEmpty()){
   Map<String,Network.Ride> transfers=new HashMap<>();
   for(Network.Stop from:starts)for(Network.Stop to:ends)if(from!=to){
    Route walk=access.get(from);long seconds=walk==null?0:walk.seconds;
    ZonedDateTime departure=Instant.ofEpochSecond(now+seconds).atZone(Network.TZ);
    for(Network.Ride ride:a.net.changes(from,to,departure,12)){
     String key=ride.t.line+"|"+ride.start+"|"+ride.next.t.line+"|"+ride.next.start;
     transfers.put(key,ride);
    }
   }
   result.rides=new ArrayList<>(transfers.values());
   result.rides.sort(Comparator.comparingLong(r->r.next==null?r.end:r.next.end));
   if(result.rides.size()>6)result.rides=new ArrayList<>(result.rides.subList(0,6));
  }else{
   result.rides=new ArrayList<>(unique.values());
   result.rides.sort(Comparator.comparingLong(r->r.next==null?r.end:r.next.end));
   if(result.rides.size()>6)result.rides=new ArrayList<>(result.rides.subList(0,6));
  }
  if(result.rides.isEmpty()){result.message="Sin itinerario en los horarios programados";return result;}
  Network.Ride firstRide=result.rides.get(0);
  Network.Ride finalRide=firstRide.next==null?firstRide:firstRide.next;
  result.access=access.get(firstRide.t.calls.get(firstRide.i).stop);
  result.egress=walking(finalRide.t.calls.get(finalRide.j).stop,destination);
  return result;
 }
 void plan(){
  int id=++token;if(calculation!=null)calculation.cancel(true);route=null;message="";expanded=false;publicQueried=false;
  if(start==null||end==null||Guide.roads==null){refresh();map.fit();return;}
  if(mode==16){
   publicRide=null;publicRides=Collections.emptyList();publicPlan=null;walkToStop=walkFromStop=null;
   if(a.net==null&&!a.busy)a.load(false);
   if(a.net!=null){
    publicQueried=true;
    message="Consultando horarios locales…";refresh();
    Place s=start,d=end;
    calculation=worker.submit(()->{
     PublicPlan journey=publicPlan(s,d);
     a.runOnUiThread(()->{
      if(a.isDestroyed()||token!=id)return;
      publicPlan=journey;publicRides=journey.rides;publicRide=publicRides.isEmpty()?null:publicRides.get(0);
      walkToStop=journey.access;walkFromStop=journey.egress;message=journey.message;
      refresh();map.invalidate();map.post(()->map.fit());
     });
    });
   }else refresh();
   return;
  }
  Place s=start,d=end;int m=mode,skip=avoid();boolean shortWay=yes("short");message="Calculando…";refresh();
  calculation=worker.submit(()->{Route r=Guide.roads.route(s,d,m,skip,shortWay);a.runOnUiThread(()->{
   if(a.isDestroyed()||token!=id)return;route=r;message=r==null?"Sin ruta local · Revisa los puntos":"";refresh();map.post(()->map.fit());});});
 }
 void choose(Place p){new AlertDialog.Builder(a).setTitle(p.name).setItems(new String[]{"Ir aquí","Salir de aquí","Guardar lugar","Compartir punto"},(d,i)->{if(i==2)save(p);else if(i==3)share(p);else{if(i==0)end=p;else start=p;plan();}}).show();}
 void search(boolean origin,String initial){
  if(Guide.roads==null){toast("Preparando el índice local");return;}
  LinearLayout l=a.box(false);EditText q=new EditText(a);q.setHint("Calle, lugar o coordenadas");q.setSingleLine();l.addView(q,-1,dp(55));ListView list=new ListView(a);l.addView(list,-1,dp(220));
  TextView online=btn(l,"Buscar dirección online",0,()->{});
  online.setVisibility(View.GONE);
  AlertDialog dialog=new AlertDialog.Builder(a).setTitle(origin?"Origen":"Destino").setView(l).setNegativeButton("Cerrar",null).create();
  final boolean[] onlineBusy={false};
  Runnable filter=()->{
   String query=q.getText().toString().trim();List<Place> found=new ArrayList<>();
   if(query.isEmpty()){for(String key:prefs.getAll().keySet())if(key.startsWith("place."))found.add(read(key));}
   else{
    try{String[] xy=query.split(",");double y=Double.parseDouble(xy[0]),x=Double.parseDouble(xy[1]);if(Math.abs(y)<85&&Math.abs(x)<180)found.add(new Place(y,x,query));}catch(Exception ignored){}
    found.addAll(Guide.roads.search(query,Math.toDegrees(Math.atan(Math.sinh(Math.PI*(1-2*map.cy)))),map.cx*360-180));
   }
   boolean noLocalMatches=query.length()>2&&found.isEmpty();
   q.setError(noLocalMatches?"Sin coincidencias locales":null);
   online.setVisibility(noLocalMatches?View.VISIBLE:View.GONE);
   list.setAdapter(new ArrayAdapter<Place>(a,android.R.layout.simple_list_item_1,found){
    public View getView(int i,View v,ViewGroup g){TextView text=(TextView)super.getView(i,v,g);Place p=getItem(i);text.setSingleLine(false);text.setText(p.name+String.format(Locale.ROOT,"\n%.5f, %.5f",p.lat,p.lon));return text;}
   });
  };
  online.setOnClickListener(v->{
   String query=q.getText().toString().trim();
   if(query.length()<3||onlineBusy[0])return;
   new AlertDialog.Builder(a).setTitle("Búsqueda online")
    .setMessage("Se enviará «"+query+"» y tu dirección IP a Photon, un geocodificador de OpenStreetMap mantenido por Komoot. Tu ubicación GPS no se enviará. ¿Continuar?")
    .setNegativeButton("Cancelar",null)
    .setPositiveButton("Buscar",(confirm,which)->{
     onlineBusy[0]=true;online.setEnabled(false);online.setText("Buscando online…");
     worker.execute(()->{
      List<Place> results=new ArrayList<>();String failure=null;
      try{results=geocode(query);}catch(Exception e){failure="No se pudo consultar el geocodificador. Comprueba la conexión e inténtalo de nuevo.";}
      List<Place> found=results;String error=failure;
      a.runOnUiThread(()->{
       onlineBusy[0]=false;online.setEnabled(true);online.setText("Buscar dirección online");
       if(a.isDestroyed()||!dialog.isShowing())return;
       if(error!=null){q.setError(error);return;}
       if(found.isEmpty()){q.setError("No hay resultados en el área de MouVLC");return;}
       q.setError(null);
       list.setAdapter(new ArrayAdapter<Place>(a,android.R.layout.simple_list_item_1,found){
        public View getView(int i,View v,ViewGroup g){TextView text=(TextView)super.getView(i,v,g);Place p=getItem(i);text.setSingleLine(false);text.setText(p.name+String.format(Locale.ROOT,"\n%.5f, %.5f",p.lat,p.lon));return text;}
       });
      });
     });
    }).show();
  });
  q.addTextChangedListener(new android.text.TextWatcher(){public void beforeTextChanged(CharSequence s,int x,int y,int z){}public void onTextChanged(CharSequence s,int x,int y,int z){}public void afterTextChanged(android.text.Editable e){filter.run();}});
  list.setOnItemClickListener((v,w,i,id)->{Place p=(Place)list.getItemAtPosition(i);dialog.dismiss();if(origin)start=p;else end=p;plan();});q.setText(initial);dialog.show();
 }
 List<Place> geocode(String query)throws IOException,JSONException{
  Uri uri=Uri.parse("https://photon.komoot.io/api/").buildUpon()
   .appendQueryParameter("q",query).appendQueryParameter("limit","8")
   .appendQueryParameter("bbox","-1.8,37.7,0.8,40.9").build();
  HttpURLConnection connection=(HttpURLConnection)new URL(uri.toString()).openConnection();
  connection.setConnectTimeout(10000);connection.setReadTimeout(15000);
  connection.setRequestProperty("User-Agent","MouVLC/2.0.0-beta10 (Android; public transport map)");
  try{
   int code=connection.getResponseCode();
   if(code!=200)throw new IOException("Geocoder HTTP "+code);
   StringBuilder body=new StringBuilder();
   try(BufferedReader reader=new BufferedReader(new InputStreamReader(connection.getInputStream(),"UTF-8"))){
    char[] buffer=new char[4096];int count,total=0;
    while((count=reader.read(buffer))!=-1){total+=count;if(total>1000000)throw new IOException("Geocoder response too large");body.append(buffer,0,count);}
   }
   JSONArray features=new JSONObject(body.toString()).optJSONArray("features");
   List<Place> result=new ArrayList<>();
   if(features==null)return result;
   for(int i=0;i<features.length()&&result.size()<8;i++){
    JSONObject feature=features.optJSONObject(i);if(feature==null)continue;
    JSONObject geometry=feature.optJSONObject("geometry"),properties=feature.optJSONObject("properties");
    JSONArray coordinates=geometry==null?null:geometry.optJSONArray("coordinates");
    if(coordinates==null||coordinates.length()<2||properties==null)continue;
    double lon=coordinates.optDouble(0,Double.NaN),lat=coordinates.optDouble(1,Double.NaN);
    if(!Double.isFinite(lat)||!Double.isFinite(lon)||lat<37.7||lat>40.9||lon< -1.8||lon>0.8)continue;
    StringBuilder label=new StringBuilder();
    for(String key:new String[]{"name","housenumber","street","city","district","state"}){
     String value=properties.optString(key,"").trim();
     if(!value.isEmpty()&&!label.toString().contains(value)){if(label.length()>0)label.append(", ");label.append(value);}
    }
    if(label.length()==0)label.append(query);
    result.add(new Place(lat,lon,label.toString()));
   }
   return result;
  }finally{connection.disconnect();}
 }
 void save(Place p){String[] labels={"Casa","Trabajo","Coche",p.name};new AlertDialog.Builder(a).setTitle("Guardar en el dispositivo").setItems(labels,(d,i)->{prefs.edit().putString("place."+labels[i],p.lat+","+p.lon).apply();toast("Guardado · "+labels[i]);}).show();}
 Place read(String k){String[] s=prefs.getString(k,"").split(",");return new Place(Double.parseDouble(s[0]),Double.parseDouble(s[1]),k.substring(6));}
 void saved(String name){String k="place."+name;if(prefs.contains(k)){end=read(k);plan();}else toast("Mantén pulsado el mapa para guardar "+name);}
 void share(Place p){a.startActivity(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,p.name+" https://www.openstreetmap.org/?mlat="+p.lat+"&mlon="+p.lon),"Compartir punto"));}
 void menu(){
  String[] labels={"Preferencias y avisos","Lugares guardados","Gasolineras","Aparcamientos","Carga eléctrica","Farmacias","Hospitales","Restaurantes","Valenbisi","Tráfico DGT ↗","Tema","Mapas sin conexión","Datos y licencias","Transporte público","Privacidad"};
  new AlertDialog.Builder(a).setTitle("MouVLC").setItems(labels,(d,i)->{
   if(i==0)settings();else if(i<=7)search(false,new String[]{"","","gasolinera","aparcamiento","cargador","farmacia","hospital","restaurante"}[i]);
   else if(i==8)Bikes.show(a);else if(i==9)a.open("https://www.dgt.es/conoce-el-estado-del-trafico/informacion-e-incidencias-de-trafico/");
   else if(i==10)new AlertDialog.Builder(a).setItems(new String[]{"Automático","Claro","Oscuro","AMOLED"},(x,j)->{prefs.edit().putInt("theme",j).apply();showTheme();}).show();
   else if(i==11)new AlertDialog.Builder(a).setTitle("Mapas sin conexión")
    .setMessage("La red de calles y el cálculo de rutas de València funcionan sin Internet dentro de la cobertura local. El fondo cartográfico no se descarga por zonas en esta versión: el servicio público de teselas OpenStreetMap prohíbe las descargas masivas y la precarga. MouVLC conserva solo la caché temporal permitida de las teselas que ya has visto.")
    .setPositiveButton("Ver política de mapas",(x,j)->a.open("https://operations.osmfoundation.org/policies/tiles/"))
    .setNegativeButton("Cerrar",null).show();
   else if(i==12)new AlertDialog.Builder(a).setMessage("MouVLC 2.0 beta · © OpenStreetMap contributors · ODbL 1.0, extracto Geofabrik. Horarios de Cercanías Renfe · Open Data Renfe, CC BY 4.0. Transporte programado, sin posición en directo del tren. Sin tráfico en el cálculo. La ubicación se procesa en el dispositivo; el mapa solicita teselas de la zona visible. La señalización real tiene prioridad.")
    .setPositiveButton("OpenStreetMap",(x,j)->a.open("https://www.openstreetmap.org/copyright"))
    .setNegativeButton("Renfe CC BY 4.0",(x,j)->a.open("https://data.renfe.com/dataset/horarios-cercanias")).show();
   else if(i==13)a.go(4);
   else new AlertDialog.Builder(a).setTitle("Privacidad").setMessage("MouVLC no usa publicidad, registro ni analítica. Tu ubicación se usa en el dispositivo para calcular rutas y seguimiento. No se publica, vende ni comparte tu historial. Las teselas y horarios se descargan desde fuentes públicas.").setPositiveButton("Entendido",null).show();
  }).show();
 }
 void showTheme(){a.render();}
 void settings(){
  String[] keys={"voice","vibrate","turn","arrival","speed","tone","silent","short","toll","highway","stairs"};
  String[] title={"Voz","Vibración","Avisos de giro","Aviso de llegada","Exceso de velocidad · +5 km/h","Sonido breve","Silencio total","Ruta más corta","Evitar peajes","Evitar vías rápidas","Evitar escaleras"};
  LinearLayout l=a.box(false);ScrollView sc=new ScrollView(a);sc.addView(l);
  for(int i=0;i<(Guide.active?7:keys.length);i++){String k=keys[i];CheckBox c=new CheckBox(a);c.setText(title[i]);c.setChecked(prefs.getBoolean(k,i<5));c.setOnCheckedChangeListener((v,on)->prefs.edit().putBoolean(k,on).apply());l.addView(c,-1,dp(46));}
  TextView titleView=new TextView(a);titleView.setText("   Volumen de voz y sonido");l.addView(titleView);SeekBar bar=new SeekBar(a);bar.setProgress(prefs.getInt("volume",75));l.addView(bar,-1,dp(46));
  new AlertDialog.Builder(a).setTitle("Avisos y ruta").setView(sc).setPositiveButton("Listo",null).setOnDismissListener(d->{prefs.edit().putInt("volume",bar.getProgress()).apply();if(!Guide.active&&route!=null)plan();}).show();
 }
 void steps(){
  if(route==null)return;List<String> items=new ArrayList<>();for(int i=0;i<route.lat.length;i++)if(route.instructions[i]!=null)items.add(meters(route.dist[i])+"  ·  "+route.instructions[i]);
  new AlertDialog.Builder(a).setTitle(route.summary()).setItems(items.toArray(new String[0]),null).setNegativeButton("Cerrar",null).show();
 }
 void publicSteps(){
  if(publicRide==null)return;
  expanded=!expanded;refresh();map.invalidate();
 }
 void addPublicStop(LinearLayout list,Network.Ride ride,int index){
  Network.Call call=ride.t.calls.get(index);
  long epoch=ride.base+(index==ride.i?call.d:call.a);
  boolean destination=index==ride.j;
  TextView stop=a.label(list,(destination?"● ":"○ ")+Network.clock(epoch)+"  "+call.stop.name,14,destination);
  stop.setOnClickListener(v->map.center(call.stop.lat,call.stop.lon,15));
 }
 void selectPublicRide(Network.Ride selected){
  publicRide=selected;walkToStop=walkFromStop=null;map.invalidate();refresh();
  if(start==null||end==null)return;
  Place origin=start,destination=end;int id=++token;
  calculation=worker.submit(()->{
   Network.Stop first=selected.t.calls.get(selected.i).stop;
   Network.Ride finalRide=selected.next==null?selected:selected.next;
   Network.Stop last=finalRide.t.calls.get(finalRide.j).stop;
   Route access=walking(origin,first),egress=walking(last,destination);
   a.runOnUiThread(()->{
    if(a.isDestroyed()||token!=id)return;
    walkToStop=access;walkFromStop=egress;refresh();map.invalidate();
   });
  });
 }
 boolean navigation;LocationListener once;Location pendingFix;final Handler gpsHandler=new Handler(Looper.getMainLooper());Runnable gpsTimeout;
 boolean precise(){return a.checkSelfPermission("android.permission.ACCESS_FINE_LOCATION")==PackageManager.PERMISSION_GRANTED;}
 boolean hasLocation(){return precise()||a.checkSelfPermission("android.permission.ACCESS_COARSE_LOCATION")==PackageManager.PERMISSION_GRANTED;}
 void request(boolean nav){
  navigation=nav;ArrayList<String> permissions=new ArrayList<>();
  if(!hasLocation()){permissions.add("android.permission.ACCESS_COARSE_LOCATION");permissions.add("android.permission.ACCESS_FINE_LOCATION");}
  else if(nav&&!precise())permissions.add("android.permission.ACCESS_FINE_LOCATION");
  if(nav&&Build.VERSION.SDK_INT>=33&&a.checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=0)permissions.add("android.permission.POST_NOTIFICATIONS");
  if(permissions.isEmpty())permission();else a.requestPermissions(permissions.toArray(new String[0]),51);
 }
 void begin(){new AlertDialog.Builder(a).setTitle("Guía GPS · Beta").setMessage("Ruta estimada sin tráfico. Puede faltar información de giros, accesos y límites. Comprueba los puntos en el mapa y respeta las señales. El GPS seguirá activo hasta finalizar la guía.").setPositiveButton("Iniciar",(d,i)->request(true)).setNegativeButton("Cancelar",null).show();}
 void beginTransit(){
  if(publicRide==null)return;
  new AlertDialog.Builder(a).setTitle("Seguir viaje en transporte")
   .setMessage("Usaremos el GPS de este teléfono para mostrar dónde estás y avisarte de las paradas. Los horarios son programados: no hay posición en directo del autobús o metro. El seguimiento continúa en segundo plano hasta que lo finalices.")
   .setPositiveButton("Iniciar seguimiento",(dialog,index)->request(true)).setNegativeButton("Ahora no",null).show();
 }
 void gps(){request(false);}
 void cancelGPS(){if(once!=null){a.getSystemService(LocationManager.class).removeUpdates(once);once=null;}if(gpsTimeout!=null){gpsHandler.removeCallbacks(gpsTimeout);gpsTimeout=null;}pendingFix=null;}
 void acceptOrigin(Location l,LocationListener target){
  if(l==null||once!=target)return;
  cancelGPS();previewFix=new Location(l);
  String label="Mi ubicación";
  if(l.getAccuracy()>50){label+=" · ±"+Math.round(l.getAccuracy())+" m";toast("Origen aproximado (±"+Math.round(l.getAccuracy())+" m). Comprueba el punto en el mapa.");}
  start=new Place(l.getLatitude(),l.getLongitude(),label);
  if(map!=null){map.center(l.getLatitude(),l.getLongitude(),16);follow=true;map.invalidate();}
  plan();
 }
 void permission(){
  if(!hasLocation()){toast("Sin permiso de ubicación. Puedes elegir el origen manualmente.");return;}
  if(navigation&&!precise()){toast("Para iniciar el seguimiento, concede ubicación precisa y vuelve a intentarlo.");return;}
  LocationManager manager=a.getSystemService(LocationManager.class);
  cancelGPS();
  if(navigation&&(route!=null||mode==16&&publicRide!=null)){
   Guide.route=mode==16?null:route;Guide.transitRide=mode==16?publicRide:null;Guide.end=end;
   Guide.shortest=yes("short");Guide.avoid=avoid();follow=true;
   a.startForegroundService(new Intent(a,Guide.class));return;
  }
  toast("Buscando ubicación…");
  once=new LocationListener(){public void onLocationChanged(Location l){
    if(once!=this||!l.hasAccuracy()||l.getAccuracy()>1000)return;
    if(pendingFix==null||l.getAccuracy()<pendingFix.getAccuracy())pendingFix=new Location(l);
    if(l.getAccuracy()<=50)acceptOrigin(l,this);
   }
   public void onStatusChanged(String s,int i,Bundle b){}public void onProviderEnabled(String s){}public void onProviderDisabled(String s){}};
  boolean requested=false;
  try{
   for(String provider:manager.getProviders(true)){
    if(LocationManager.GPS_PROVIDER.equals(provider)&&!precise())continue;
    if(LocationManager.GPS_PROVIDER.equals(provider)||LocationManager.NETWORK_PROVIDER.equals(provider)){
     manager.requestLocationUpdates(provider,1000,0,once);requested=true;
    }
   }
  }catch(SecurityException e){cancelGPS();toast("No se pudo acceder a la ubicación. Revisa los permisos.");return;}
  if(!requested){cancelGPS();toast("Ubicación desactivada. Activa los servicios de ubicación o elige el origen manualmente.");return;}
  LocationListener target=once;
  gpsTimeout=()->{
   if(once!=target)return;
   if(pendingFix!=null)acceptOrigin(pendingFix,target);
   else{cancelGPS();toast("No se recibió ubicación. Elige el origen manualmente.");}
  };
  gpsHandler.postDelayed(gpsTimeout,15000);
 }
}

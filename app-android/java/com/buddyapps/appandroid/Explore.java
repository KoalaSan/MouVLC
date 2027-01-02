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
 final Zones zones;Runnable layerLabel;
 final MainActivity a;final SharedPreferences prefs;
 final ExecutorService worker=Executors.newSingleThreadExecutor();
 Future<?> calculation;Place start,end;Route route,walkToStop,walkFromStop;int mode=1,token;boolean expanded,follow=true,locating,wasActive;
 String message="Preparando la red local…";
 Network.Ride publicRide;List<Network.Ride> publicRides=Collections.emptyList();Network.Trip publicTrip;Network.Stop selectedPublicStop;
 static class PublicPlan{List<Network.Ride> rides=Collections.emptyList();Route access,egress;String message="";}
 PublicPlan publicPlan;
 boolean publicQueried;Location previewFix;
 final Map<String,Network> renfeCache=new HashMap<>();
 /** Prefer a downloaded Renfe window that covers both ends of the trip over the built-in Valencia feed. */
 Network activeNet(){
  Network net=a.net;
  if(a.p==2&&start!=null&&end!=null){
   Network regional=Catalog.matchingRenfe(new File(a.getFilesDir(),"renfe"),start.lat,start.lon,end.lat,end.lon,renfeCache);
   if(regional!=null)return regional;
  }
  return net;
 }
 Street map;FrameLayout root,navHud;LinearLayout panel,top;TextView prompt,guide,metrics;
 TextView navPrimary,navAfter,navArrow,navSpeed,navLimit,navTime,navDist,navArrival,navMute,navCompass,navBoard;LinearLayout navSpeedCard;
 boolean boardState;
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
  zones=new Zones(this);zones.init();
 }
 void close(){zones.close();if(Guide.listener==callback)Guide.listener=null;worker.shutdownNow();cancelGPS();}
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
   if(end instanceof City&&previews.isEmpty()&&route==null&&zoom<=15){
    pen.setStyle(Paint.Style.STROKE);pen.setStrokeWidth(2*u);pen.setColor(0xffe33c38);
    pen.setPathEffect(new DashPathEffect(new float[]{5*u,4*u},0));
    for(double[] ring:((City)end).rings){
     Path shape=new Path();shape.moveTo(x(ring[0]),y(ring[1]));
     for(int k=2;k<ring.length;k+=2)shape.lineTo(x(ring[k]),y(ring[k+1]));
     shape.close();c.drawPath(shape,pen);
    }
    pen.setPathEffect(null);pen.setStyle(Paint.Style.FILL);
   }
   if(mode==16&&host.net!=null&&!outside()&&Guide.roads!=null&&Guide.roads.area==null){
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
   for(int j=previews.size()-1;j>=0;j--){
    if(Guide.active&&j!=0)continue;boolean active=j==0;Journey line=previews.get((chosen+j)%previews.size());Path path=new Path();
    for(int k=0;k<line.lat.length;k++){float xx=x(mx(line.lon[k])),yy=y(my(line.lat[k]));if(k==0)path.moveTo(xx,yy);else path.lineTo(xx,yy);}
    pen.setStyle(Paint.Style.STROKE);pen.setColor(0xeaffffff);pen.setStrokeWidth(8*u);c.drawPath(path,pen);
    pen.setStrokeWidth(5*u);pen.setColor(active?0xff075ae0:0xff8393a8);c.drawPath(path,pen);pen.setStyle(Paint.Style.FILL);
   }
   Route r=Explore.this.route;
   if(r!=null&&previews.isEmpty()){
    Path p=new Path();for(int i=0;i<r.lat.length;i++){float xx=x(mx(r.lon[i])),yy=y(my(r.lat[i]));if(i==0)p.moveTo(xx,yy);else p.lineTo(xx,yy);}
    pen.setStyle(Paint.Style.STROKE);pen.setStrokeWidth(9*u);pen.setColor(Color.WHITE);c.drawPath(p,pen);
    pen.setStrokeWidth((Guide.active?7:5)*u);pen.setColor(Guide.active||r.mode==4?0xff008664:0xff1263d5);if(r.mode==8)pen.setPathEffect(new DashPathEffect(new float[]{6*u,8*u},0));c.drawPath(p,pen);pen.setPathEffect(null);pen.setStyle(Paint.Style.FILL);
    if(Guide.active&&Guide.track.index>0){
     Path done=new Path();for(int i=0;i<=Guide.track.index&&i<r.lat.length;i++){float xx=x(mx(r.lon[i])),yy=y(my(r.lat[i]));if(i==0)done.moveTo(xx,yy);else done.lineTo(xx,yy);}
     pen.setStrokeWidth(5*u);pen.setColor(0xff6b7f90);c.drawPath(done,pen);
    }
   }
   if(!Guide.active&&previews.size()>1&&getHeight()-top.getHeight()-panel.getHeight()>210*u){
    Journey alt=previews.get((chosen+1)%previews.size());int k=alt.lat.length/3;
    float w=pen.measureText(alt.duration)+20*u;
    float ax=Math.max(10*u,Math.min(x(mx(alt.lon[k]))-w,getWidth()-w-10*u)),ay=y(my(alt.lat[k]));
    float mainY=y(my(previews.get(chosen).lat[previews.get(chosen).lat.length/2]));
    if(Math.abs(mainY-ay)>45*u&&ay>top.getHeight()+44*u&&ay<getHeight()-panel.getHeight()-44*u){
     pen.setColor(Color.WHITE);c.drawRoundRect(ax,ay-22*u,ax+w,ay+9*u,10*u,10*u,pen);pen.setColor(0xff364356);c.drawText(alt.duration,ax+10*u,ay,pen);
    }
   }
   if(!Guide.active&&!previews.isEmpty()){
    Journey j=previews.get(chosen);int mid=j.lat.length/2;float xx=x(mx(j.lon[mid])),yy=y(my(j.lat[mid]));
    float width=pen.measureText(j.duration)+20*u;
    xx=Math.max(8*u,Math.min(xx,getWidth()-width-8*u));
    yy=Math.max(top.getHeight()+50*u,Math.min(yy,getHeight()-panel.getHeight()-48*u));
    pen.setColor(0xff075ae0);c.drawRoundRect(xx,yy-22*u,xx+width,yy+9*u,10*u,10*u,pen);pen.setColor(Color.WHITE);c.drawText(j.duration,xx+10*u,yy,pen);
   }
   if(previews.isEmpty()&&route!=null&&route.mode==8){
    pen.setColor(0xff075ae0);pen.setStyle(Paint.Style.FILL);
    for(int k=0;k<route.lat.length;k++)c.drawCircle(x(mx(route.lon[k])),y(my(route.lat[k])),3*u,pen);
   }
   if(start!=null)point(c,start.lat,start.lon,0xff086ada);if(end!=null){
    float px=x(mx(end.lon)),py=y(my(end.lat));
    pen.setStyle(Paint.Style.FILL);pen.setColor(0x33000000);c.drawOval(px-8*u,py-3*u,px+8*u,py+3*u,pen);
    Path pin=new Path();pin.moveTo(px,py);pin.cubicTo(px-4*u,py-9*u,px-14*u,py-15*u,px-14*u,py-24*u);
    pin.arcTo(new RectF(px-14*u,py-38*u,px+14*u,py-10*u),180,180);
    pin.cubicTo(px+14*u,py-15*u,px+4*u,py-9*u,px,py);
    pen.setStyle(Paint.Style.STROKE);pen.setStrokeWidth(3*u);pen.setColor(Color.WHITE);c.drawPath(pin,pen);
    pen.setStyle(Paint.Style.FILL);pen.setColor(0xffdf3538);c.drawPath(pin,pen);pen.setColor(Color.WHITE);c.drawCircle(px,py-24*u,5*u,pen);
   }
   Location live=Guide.active&&freshFix(Guide.fix,12000,50)?Guide.fix:null;
   Location fix=Guide.active?live:freshFix(previewFix,120000,1000)?previewFix:null;
   if(fix!=null&&fix.hasAccuracy()){
    float accuracy=(float)(fix.getAccuracy()*world()/(40075017*Math.cos(Math.toRadians(fix.getLatitude()))));
    pen.setColor(0x250560ec);c.drawCircle(x(mx(fix.getLongitude())),y(my(fix.getLatitude())),Math.min(accuracy,2f*getWidth()),pen);
   }
   if(!Guide.active&&fix!=null)point(c,fix.getLatitude(),fix.getLongitude(),0xff075ae0);
   if(live!=null){
    float gx=x(mx(live.getLongitude())),gy=y(my(live.getLatitude()));
    if(Guide.active&&Guide.route!=null){
     c.save();c.translate(gx,gy);c.rotate(live.hasBearing()?live.getBearing():0);
     pen.setStyle(Paint.Style.FILL);pen.setColor(Color.WHITE);
     Path car=new Path();car.moveTo(0,-14*u);car.lineTo(11*u,12*u);car.lineTo(0,7*u);car.lineTo(-11*u,12*u);car.close();
     pen.setStrokeWidth(3*u);pen.setStyle(Paint.Style.FILL_AND_STROKE);c.drawPath(car,pen);
     pen.setStyle(Paint.Style.FILL);pen.setColor(0xff075ae0);Path inner=new Path();
     inner.moveTo(0,-10*u);inner.lineTo(7*u,8*u);inner.lineTo(0,4*u);inner.lineTo(-7*u,8*u);inner.close();c.drawPath(inner,pen);
     c.restore();
    }else point(c,live.getLatitude(),live.getLongitude(),0xff075ae0);
   }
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
    if(route==null&&previews.isEmpty()){Place p=end!=null?end:start;if(p!=null)center(p.lat,p.lon,end==null?15:end instanceof City||end instanceof Towns.Town?12:18);return;}
   double[] ys=route==null?previews.get(chosen).lat:route.lat,xs=route==null?previews.get(chosen).lon:route.lon;
   double l=1,t=1,b=0,r=0;for(int i=0;i<ys.length;i++){double x=mx(xs[i]),y=my(ys[i]);l=Math.min(l,x);r=Math.max(r,x);t=Math.min(t,y);b=Math.max(b,y);}
   int width=getWidth(),height=getHeight();if(width<1||height<1)return;
   int inset=top.getHeight(),bottom=panel.getHeight()+dp(24);
   if(land()){bottom=0;width-=panel.getWidth();}
   zoom=Math.min(19,Math.max(4,Math.log(Math.min(width*.72/Math.max(1e-8,r-l),Math.max(dp(80),height-inset-bottom)*.76/Math.max(1e-8,b-t))/(256*u))/Math.log(2)));
   cx=(l+r)/2+(getWidth()-width)/2/world();cy=(t+b)/2+(bottom-inset)/2/world();invalidate();
  }
 }
 boolean land(){return a.getResources().getConfiguration().orientation==2;}
 void floatView(View v,int w,int h,int g,int x,int y){
  FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(w,h,g);lp.setMargins(dp(x),dp(y),dp(x),dp(y));root.addView(v,lp);v.setElevation(dp(4));
 }
 TextView btn(LinearLayout l,String text,int icon,Runnable action){TextView v=a.button(l,text,icon,action);v.setTextSize(14);v.setMinHeight(dp(46));return v;}
 TextView navBtn(int icon,String text,Runnable run){
  TextView v=new TextView(a);v.setText(text);v.setTextSize(13);v.setTextColor(Color.WHITE);
  v.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));v.setGravity(Gravity.CENTER);
  v.setBackground(a.shape(0xdd0b1620,28));v.setMinWidth(dp(50));v.setMinHeight(dp(50));
  v.setContentDescription(text);if(icon!=0){android.graphics.drawable.Drawable dr=a.getDrawable(icon).mutate();dr.setTint(Color.WHITE);v.setCompoundDrawablesWithIntrinsicBounds(null,dr,null,null);v.setCompoundDrawablePadding(dp(3));}
  v.setOnClickListener(x->run.run());return v;
 }
 // The HUD is a single overlay; controls must never be attached to both root and HUD.
 void hudFloat(View v,int w,int h,int g,int x,int y){
  FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(w,h,g);lp.setMargins(dp(x),dp(y),dp(x),dp(y));navHud.addView(v,lp);v.setElevation(dp(4));
 }
 /** Turn-by-turn navigation HUD over the map, inspired by Google Maps but on real GPS and OSM data. */
 void buildNavHud(){
  navHud=new FrameLayout(a);navHud.setVisibility(View.GONE);navHud.setClickable(false);root.addView(navHud,-1,-1);
  LinearLayout banner=a.box(true);banner.setBackground(a.shape(0xff006354,24));banner.setPadding(dp(14),dp(14),dp(14),dp(14));
  banner.setElevation(dp(6));hudFloat(banner,land()?dp(360):-1,-2,Gravity.TOP|Gravity.START,10,8);
  navArrow=new TextView(a);navArrow.setText("↑");navArrow.setTextSize(40);navArrow.setTextColor(Color.WHITE);
  navArrow.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));navArrow.setGravity(Gravity.CENTER);navArrow.setContentDescription("Maniobra");
  banner.addView(navArrow,dp(62),-1);
  LinearLayout words=a.box(false);banner.addView(words,new LinearLayout.LayoutParams(0,-2,1f));
  navPrimary=a.label(words,"Preparando guía…",24,true);navPrimary.setTextColor(Color.WHITE);navPrimary.setMaxLines(2);
  navAfter=a.label(words,"",14,false);navAfter.setTextColor(0xffc9efe7);
  LinearLayout side=a.box(false);side.setClickable(false);hudFloat(side,-2,-2,Gravity.TOP|Gravity.END,10,8);
  navCompass=navBtn(R.drawable.nav_arrow,"N",()->{follow=!follow;if(follow&&Guide.fix!=null)map.center(Guide.fix.getLatitude(),Guide.fix.getLongitude(),17);sync();});side.addView(navCompass,-1,dp(50));
  side.addView(navBtn(R.drawable.nav_search,"",()->search(false,"")),-1,dp(50));
  navMute=navBtn(0,yes("silent")?"🔇":"🔊",()->{prefs.edit().putBoolean("silent",!yes("silent")).apply();navMute.setText(yes("silent")?"🔇":"🔊");toast(yes("silent")?"Avisos silenciados":"Avisos activados");});side.addView(navMute,-1,dp(50));
  side.addView(navBtn(R.drawable.nav_left,"",zones::layers),-1,dp(50));
  navSpeedCard=a.box(false);navSpeedCard.setBackground(a.shape(0xdd0b1620,26));navSpeedCard.setPadding(dp(12),dp(6),dp(12),dp(6));
  hudFloat(navSpeedCard,-2,-2,Gravity.BOTTOM|Gravity.START,10,land()?10:108);
  navSpeed=a.label(navSpeedCard,"--",26,true);navSpeed.setTextColor(Color.WHITE);
  a.label(navSpeedCard,"km/h",11,false).setTextColor(0xffbacbd9);
  navLimit=a.label(navSpeedCard,"",11,true);navLimit.setTextColor(0xffbacbd9);
  TextView report=navBtn(0,"⚠ Notificar",()->a.open("https://www.dgt.es/conoce-el-estado-del-trafico/informacion-e-incidencias-de-trafico/"));
  hudFloat(report,-2,-2,Gravity.BOTTOM|Gravity.END,10,land()?10:108);
  LinearLayout eta=a.box(true);eta.setBackground(a.shape(0xff0b0d10,28));eta.setPadding(dp(10),dp(6),dp(10),dp(6));
  hudFloat(eta,land()?dp(340):-1,-2,Gravity.BOTTOM|Gravity.START,8,6);
  TextView close=new TextView(a);close.setText("×");close.setTextSize(28);close.setTextColor(Color.WHITE);close.setGravity(Gravity.CENTER);
  close.setContentDescription("Finalizar navegación");close.setOnClickListener(v->a.stopService(new Intent(a,Guide.class)));eta.addView(close,dp(50),dp(56));
  LinearLayout info=a.box(false);eta.addView(info,new LinearLayout.LayoutParams(0,-2,1f));
  navTime=a.label(info,"",22,true);navTime.setTextColor(0xff64e2b4);
  LinearLayout sub=a.box(true);info.addView(sub);
  navDist=a.label(sub,"",13,true);navDist.setTextColor(Color.WHITE);
  navArrival=a.label(sub,"",13,false);navArrival.setTextColor(0xffbacbd9);
  TextView details=navBtn(0,"✦",this::steps);details.setMinWidth(dp(48));eta.addView(details,dp(52),dp(56));
  navBoard=new TextView(a);navBoard.setText("✓ He subido");navBoard.setTextSize(15);
  navBoard.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));navBoard.setTextColor(Color.WHITE);
  navBoard.setGravity(Gravity.CENTER);navBoard.setMinHeight(dp(50));navBoard.setBackground(a.shape(0xff006354,26));
  navBoard.setContentDescription("Confirmar que has subido al vehículo");
  navBoard.setOnClickListener(v->a.startService(new Intent(a,Guide.class).setAction("BOARD")));
  hudFloat(navBoard,dp(160),-2,Gravity.BOTTOM|Gravity.START,10,land()?70:168);
 }
 void show(){
  Guide.listener=callback;
  root=new FrameLayout(a);root.setBackgroundColor(a.bg);root.setOnApplyWindowInsetsListener((v,i)->{v.setPadding(i.getSystemWindowInsetLeft(),i.getSystemWindowInsetTop(),i.getSystemWindowInsetRight(),i.getSystemWindowInsetBottom());return i;});
  map=new Street();root.addView(map,-1,-1);top=a.box(false);top.setBackground(a.shape(overlayCard(),24));top.setPadding(dp(4),dp(3),dp(4),dp(3));panel=a.box(false);panel.setBackground(a.shape(overlayCard(),24));panel.setPadding(dp(12),0,dp(12),dp(10));
  floatView(top,land()?dp(330):-1,-2,Gravity.TOP|Gravity.START,10,8);
  floatView(panel,land()?dp(305):-1,-2,Gravity.BOTTOM|Gravity.END,8,6);
  LinearLayout controls=a.box(false);controls.setBackground(a.shape(overlayCard(),28));controls.setPadding(dp(2),dp(2),dp(2),dp(2));
  for(int dir:new int[]{1,-1,0}){TextView z=btn(controls,dir==1?"+":dir<0?"−":"◎",0,()->{if(dir==0){follow=true;if(Guide.active)sync();else centerLocation();}else map.change(map.zoom+dir,map.getWidth()/2,map.getHeight()/2);});z.setTextSize(23);colorOverlay(z,overlayAccent(),overlayInk());z.setContentDescription(dir==0?"Centrar mi ubicación":dir>0?"Ampliar":"Reducir");}

  TextView credit=new TextView(a);credit.setText(" © OpenStreetMap contributors ");credit.setTextSize(11);credit.setTextColor(0xff103450);credit.setBackgroundColor(0xeeffffff);credit.setOnClickListener(v->a.open("https://www.openstreetmap.org/copyright"));
  map.aerial=yes("aerial");map.localOnly=yes("offlineLayer");
  TextView layers=btn(controls,"",0,()->{});
  layerLabel=()->{
   layers.setText("Capas");layers.setContentDescription("Capas y mapas sin conexión");
   credit.setText(map.localOnly?" Sin conexión · © OpenStreetMap ":map.aerial?" PNOA © IGN · © OpenStreetMap ":" © OpenStreetMap · CartoCiudad © IGN ");
  };
  layers.setTextSize(12);layers.setSingleLine(true);colorOverlay(layers,overlayPurple(),overlayInk());layerLabel.run();layers.setOnClickListener(v->zones.layers());
  floatView(controls,dp(largeText()?68:58),-2,Gravity.CENTER_VERTICAL|Gravity.END,9,0);
  floatView(credit,-2,-2,Gravity.BOTTOM|Gravity.START,10,0);
  panel.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->credit.setTranslationY(land()?-dp(5):-v.getHeight()-dp(9)));
  buildNavHud();
  a.setContentView(root);root.requestApplyInsets();refresh();map.post(()->{
   if(Guide.active)sync();
   else{
    if(Guide.roads!=null&&Guide.roads.area!=null&&start==null&&end==null)zones.frame(Guide.roads.area);
    else map.fit();
    if(start==null&&!autoLocationStarted&&!locating&&zones.stored().isEmpty()&&hasLocation()){
     autoLocationStarted=true;
     navigation=false;
     centerLocation();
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
  if(!Guide.active&&Guide.roads!=null&&mode==16&&activeNet()!=null&&start!=null&&end!=null&&!publicQueried){plan();return;}
  if(Guide.active){
   top.setVisibility(View.GONE);panel.setVisibility(View.GONE);
   if(navHud==null)buildNavHud();
   navHud.setVisibility(View.VISIBLE);
   boardState=Guide.transitBoarded;
   sync();return;
  }
  top.setVisibility(View.VISIBLE);panel.setVisibility(View.VISIBLE);
  if(navHud!=null)navHud.setVisibility(View.GONE);
  if(end!=null&&start!=null&&!land()){
   LinearLayout pair=a.box(true);pair.setBackground(a.shape(overlayAccent(),24));a.add(top,pair);
   LinearLayout fields=a.box(false);a.add(pair,fields);
   TextView origin=btn(fields,start.name,R.drawable.mv_ubicacion,()->search(true,""));origin.setSingleLine();origin.setTextSize(16);colorOverlay(origin,overlayCard(),overlayInk());
   prompt=btn(fields,end.name,R.drawable.nav_search,()->search(false,""));prompt.setSingleLine();prompt.setTextSize(16);colorOverlay(prompt,overlayCard(),overlayInk());
   TextView swap=new TextView(a);swap.setText("⇅");swap.setGravity(Gravity.CENTER);swap.setTextSize(24);swap.setTextColor(a.ink);swap.setContentDescription("Invertir ruta");
   swap.setOnClickListener(v->{cancelGPS();Place tmp=start;start=end;end=tmp;plan();});pair.addView(swap,dp(48),dp(56));
  }else{
  prompt=btn(top,end==null?"¿Adónde vas?":end.name,R.drawable.nav_search,()->search(false,""));prompt.setSingleLine();prompt.setTextSize(18);prompt.setElevation(dp(2));colorOverlay(prompt,overlayAccent(),overlayInk());prompt.setMinHeight(dp(52));}
  // Permanent, reachable controls on the map rather than hidden in the More menu.
  LinearLayout shortcuts=a.box(true);a.add(top,shortcuts);
  TextView settings=btn(shortcuts,SettingsPanel.tr(a,"Ajustes","Settings","Configuració"),0,()->new SettingsPanel(a).show());
  TextView updates=btn(shortcuts,largeText()?SettingsPanel.tr(a,"Actualizar","Updates","Actualitza"):SettingsPanel.tr(a,"Actualizaciones","Updates","Actualitzacions"),0,()->a.updates.show());
  updates.setContentDescription(SettingsPanel.tr(a,"Buscar actualizaciones","Check for updates","Busca actualitzacions"));
  TextView changes=btn(shortcuts,SettingsPanel.tr(a,"Novedades","What's new","Novetats"),0,()->new SettingsPanel(a).changes());
  changes.setContentDescription(SettingsPanel.tr(a,"Qué hay de nuevo","What's new","Què hi ha de nou"));
  for(TextView shortcut:new TextView[]{settings,updates,changes}){shortcut.setTextSize(13);shortcut.setMinHeight(dp(46));shortcut.setSingleLine(true);colorOverlay(shortcut,shortcut==changes?overlayPurple():overlayAccent(),overlayInk());}
  HorizontalScrollView modeScroll=new HorizontalScrollView(a);
  modeScroll.setHorizontalScrollBarEnabled(false);
  modeScroll.setBackground(a.shape(overlayCard(),22));
  LinearLayout choices=a.box(true);modeScroll.addView(choices,-1,-2);a.add(top,modeScroll);
  for(int i=0;i<6;i++){
   int j=i;
   String caption=outside()&&i==4?"Transporte":modes[i];
   List<Journey> known=compared.get(i);
   if(known!=null&&outside())caption+="\n"+known.get(0).duration;
   TextView v=btn(choices,caption,0,()->selectMode(j));
   v.setMinWidth(dp(78));
   int profile=j>=4?16:1<<j;
   boolean selected=profile==mode&&(j<4||j==4&&a.p!=2||j==5&&a.p==2);
   android.graphics.drawable.Drawable icon=a.getDrawable(icons[i]).mutate();
   icon.setTint(selected?Color.WHITE:a.ink);
   v.setCompoundDrawablesWithIntrinsicBounds(null,icon,null,null);
   v.setPadding(dp(6),dp(4),dp(6),dp(4));v.setTextSize(11);
   if(!selected)colorOverlay(v,overlayCard(),overlayInk());
   if(selected){primary(v);modeScroll.post(()->modeScroll.scrollTo(Math.max(0,v.getLeft()-dp(115)),0));}
  }
  if(mode==16&&!national){
   TextView operator=btn(top,activeNet()==null?"Red: "+a.names()[a.p]:"Red: "+a.names()[a.p]+" · Horarios",0,()->{
    if(Guide.active||a.busy)return;
    new AlertDialog.Builder(a).setTitle("Red de transporte").setItems(a.names(),(dialog,index)->{
     if(a.p==index)return;
     a.p=index;prefs.edit().putInt("provider",index).apply();a.net=null;publicRide=null;publicRides=Collections.emptyList();publicQueried=false;walkToStop=walkFromStop=null;
     plan();
    }).show();
   });
   operator.setTextSize(12);
  }
  TextView handle=a.label(panel,expanded?"⌄":"━",14,true);handle.setGravity(Gravity.CENTER);handle.setPadding(0,0,0,0);handle.setOnClickListener(v->{expanded=!expanded;refresh();});
  panel.setOnTouchListener(new View.OnTouchListener(){float y;public boolean onTouch(View v,MotionEvent e){if(e.getAction()==0)y=e.getRawY();if(e.getAction()==1&&Math.abs(y-e.getRawY())>dp(25)){expanded=y>e.getRawY();refresh();}return true;}});
  handle.setOnTouchListener(panelTouch());
  if(end!=null&&!land()){
   LinearLayout head=a.box(true);a.add(panel,head);
   TextView title=a.label(head,end.name,20,true);
   final Place photoPlace=end;
   TextView photos=new TextView(a);photos.setText("Fotos");photos.setTextSize(13);photos.setTextColor(a.ink);photos.setBackground(a.shape(a.bg,24));photos.setGravity(Gravity.CENTER);photos.setContentDescription("Fotos de los alrededores");photos.setOnClickListener(v->Gallery.open(a,photoPlace));head.addView(photos,dp(54),dp(46));
   TextView close=new TextView(a);close.setText("×");close.setTextSize(23);close.setTextColor(a.ink);close.setBackground(a.shape(a.bg,24));close.setGravity(Gravity.CENTER);close.setContentDescription("Cerrar destino");close.setOnClickListener(v->{end=null;plan();});head.addView(close,dp(46),dp(46));title.setMaxLines(2);title.setEllipsize(android.text.TextUtils.TruncateAt.END);
   title.setOnClickListener(v->{follow=false;map.center(end.lat,end.lon,end instanceof City||end instanceof Towns.Town?12:18);});
   title.setContentDescription(end.name+". Centrar en el mapa");
  }
  if(mode==16&&outside()&&start!=null){
   LinearLayout filters=a.box(true);a.add(panel,filters);
   btn(filters,departure==null?"Salida · Ahora":departure.atZone(Journey.zone(start.lat,start.lon)).format(java.time.format.DateTimeFormatter.ofPattern("dd/MM HH:mm")),0,this::pickTime);
   btn(filters,"Ahora",0,()->{departure=null;compared.remove(4);compared.remove(5);plan();requestPreview();});
   if(!previews.isEmpty())btn(filters,"Ordenar",0,this::sortTrips);
  }
  if(!previews.isEmpty()){
   HorizontalScrollView tray=new HorizontalScrollView(a);LinearLayout variants=a.box(true);tray.addView(variants);a.add(panel,tray);
   for(int i=0;i<previews.size();i++){
    int idx=i;Journey item=previews.get(i);
    TextView option=btn(variants,item.summary+(mode==16?"\n"+item.times+"\n"+item.lines:""),0,()->{chosen=idx;route=item.guidance;refresh();map.post(()->map.fit());});
    if(mode==16){option.setMaxLines(4);option.setEllipsize(android.text.TextUtils.TruncateAt.END);option.setMaxWidth(dp(285));}
    if(i==chosen)tray.post(()->tray.scrollTo(option.getLeft(),0));
    option.setMinWidth(dp(158));if(i==chosen)primary(option);
   }
   TextView source=a.label(panel,mode==16?"Fuentes · Transitous · © OpenStreetMap · "+(previews.get(chosen).local.getId().equals("Atlantic/Canary")?"Hora canaria":"Hora peninsular"):"Estimación OSRM · © OpenStreetMap · Corregir mapa",12,false);
   source.setOnClickListener(v->a.open(mode==16?"https://transitous.org/sources/":"https://www.openstreetmap.org/fixthemap"));
  }else if(mode==16){
   if(publicRide!=null){
    Network.Ride finalRide=publicRide.next==null?publicRide:publicRide.next;
    String origin=publicRide.t.calls.get(publicRide.i).stop.name;
    String destination=finalRide.t.calls.get(finalRide.j).stop.name;
    String alternatives=publicRides.size()>1?" · "+publicRides.size()+" alternativas":"";
    TextView v=a.label(panel,"L"+publicRide.t.line+" · "+Network.clock(publicRide.start)+" → "+Network.clock(finalRide.end)+"\n"+origin+" → "+destination+" · Horario programado"+alternatives,16,true);
    v.setTextColor(a.dark?0xff64e2b4:0xff00654c);
    v.setOnClickListener(w->publicSteps());
   }else a.label(panel,message.isEmpty()?"Sin horarios locales en este intervalo":message,18,true);
   if(publicRide!=null)a.label(panel,walkToStop==null?"Acceso a pie sin ruta local; horario con margen estimado. Comprueba el recorrido.":"Camina a "+publicRide.t.calls.get(publicRide.i).stop.name+" · "+walkToStop.summary(),14,false);
   if(publicRide!=null)a.label(panel,walkFromStop==null?"Salida a pie sin ruta en la red local":"Desde la última parada · "+walkFromStop.summary(),14,false);
  }else if(route!=null){TextView v=a.label(panel,route.summary()+"  ·  Estimación",18,true);v.setTextColor(a.dark?0xff64e2b4:0xff00654c);v.setOnClickListener(w->steps());}
  else a.label(panel,message.isEmpty()?(end==null?(Guide.roads!=null&&Guide.roads.area!=null?Guide.roads.area.name:"Explora el mapa"):"Elige el origen"):message,18,true);
  if(mode==16&&start==null&&!outside()){
   LinearLayout l=a.box(true);a.add(panel,l);
   btn(l,"Mi ubicación",0,this::gps);
   btn(l,"Elegir origen",0,()->search(true,""));
  }
  if((start!=null||end!=null)&&(land()||start==null||end==null)){
   LinearLayout l=a.box(true);a.add(panel,l);TextView v=btn(l,start==null?"Elegir origen":start.name,0,()->search(true,""));v.setSingleLine();
   if(end!=null&&start!=null)btn(l,"⇅ Invertir",0,()->{cancelGPS();Place p=start;start=end;end=p;plan();});
   btn(l,"Limpiar",0,()->{cancelGPS();start=end=null;plan();});
  }else if(!land()&&end==null)a.label(panel,"Busca un lugar o mantén pulsado el mapa.",14,false);
  if(end==null&&!land()&&mode!=16){
   HorizontalScrollView categories=new HorizontalScrollView(a);categories.setHorizontalScrollBarEnabled(false);
   LinearLayout chips=a.box(true);categories.addView(chips);a.add(panel,categories);
   for(String category:new String[]{"Restaurante","Farmacia","Aparcamiento","Gasolinera","Hospital"}){
    TextView chip=btn(chips,category,0,()->search(false,category));chip.setSingleLine(true);chip.setEllipsize(android.text.TextUtils.TruncateAt.END);LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(dp(largeText()?164:124),dp(48));cp.setMargins(dp(4),dp(3),dp(4),dp(3));chip.setLayoutParams(cp);chip.setBackground(a.shape(a.bg,23));
   }
  }

  if(expanded&&end!=null)btn(panel,"Descargar zona del destino",0,zones::open);
  if(mode==16&&start!=null&&end!=null&&!Guide.active){
   if(!outside()&&publicRide==null&&!message.equals("Consultando horarios locales…")){
    LinearLayout transitActions=a.box(true);a.add(panel,transitActions);
    btn(transitActions,"Horarios sin conexión",0,zones::timetables);
    btn(transitActions,"Consultar online",0,()->{national=true;plan();requestPreview();});
   }else if(national)btn(panel,"Usar horarios locales",0,()->{national=false;plan();});
  }else if(expanded&&start!=null&&end!=null&&Guide.roads!=null&&Guide.roads.inRegion(start)&&Guide.roads.inRegion(end)&&mode!=2)
   btn(panel,national?"Usar red local":"Consultar red nacional",0,()->{national=!national;plan();});
  if(expanded&&!land()){
   LinearLayout l=a.box(true);a.add(panel,l);btn(l,"Casa",0,()->saved("Casa"));btn(l,"Trabajo",0,()->saved("Trabajo"));btn(l,"Coche",0,()->saved("Coche"));

  }
  if(expanded&&end!=null&&(route!=null||publicRide!=null)){
   LinearLayout row=a.box(true);a.add(panel,row);btn(row,"Guardar",0,()->save(end));btn(row,"Compartir",0,()->share(end));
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
  if(mode==16&&selectedPublicStop!=null&&activeNet()!=null){
   Network.Stop stop=selectedPublicStop;
   a.label(panel,stop.name+" · Parada "+stop.id,15,true);
   List<String> lines=new ArrayList<>();
   activeNet().byLine.forEach((line,stops)->{if(stops.contains(stop))lines.add(line);});
   a.label(panel,"Líneas "+String.join(", ",lines),13,false);
   List<Departure> departures=departures(stop);
   for(int i=0;i<Math.min(3,departures.size());i++){
    Departure d=departures.get(i);a.label(panel,Network.clock(d.time)+" · L"+d.line+" "+d.head,13,false);
   }
   LinearLayout actions=a.box(true);a.add(panel,actions);
   btn(actions,"Origen",0,()->{cancelGPS();start=place(stop);selectedPublicStop=null;plan();});
   btn(actions,"Destino",0,()->{end=place(stop);selectedPublicStop=null;plan();});
  }
  LinearLayout actions=a.box(true);a.add(panel,actions);if(end!=null&&route==null&&publicRide==null){
   btn(actions,"Guardar",0,()->save(end));btn(actions,"Compartir",0,()->share(end));
  }btn(actions,"Más",0,this::menu);
  if(route!=null||mode==16&&publicRide!=null)btn(actions,route!=null?"Pasos":"Paradas",0,route!=null?this::steps:this::publicSteps);else if(end==null)btn(actions,"Mapas",0,zones::open);
  boolean outside=outside(); boolean supported=mode!=2;
  String actionText=outside&&!Guide.active?(start==null?"Usar GPS":!supported?"Centrar":previews.isEmpty()?"Ver rutas":mode==16?"Tramos":"Iniciar"):Guide.active?"Finalizar":route!=null?"Iniciar":mode==16?(publicRide!=null?"Seguir viaje":start==null?"Mi ubicación":end==null?"Elegir destino":"Consultar"):end==null?"Buscar":start==null?"Usar GPS":"Calcular";
  TextView action=btn(actions,actionText,0,()->{
   if(Guide.active){a.stopService(new Intent(a,Guide.class));return;}
   if(outside){follow=false;if(start==null)gps();else if(!supported)map.fit();else if(previews.isEmpty())requestPreview();else if(mode==16){
     Journey item=previews.get(chosen);new AlertDialog.Builder(a).setTitle(item.summary).setMessage(item.detail+"Zona horaria "+item.local+" · Transitous").setPositiveButton("Cerrar",null).show();
    }else if(route!=null)begin();return;}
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
 boolean largeText(){return a.getResources().getConfiguration().fontScale>=1.2f;}
 int overlayCard(){return a.dark?0xff19251f:0xfff5f8f5;}
 int overlayAccent(){return a.dark?0xff345946:0xffd5ecdd;}
 int overlayPurple(){return a.dark?0xff40304d:0xffeee2f9;}
 int overlayInk(){return a.dark?0xffe7eee8:0xff19251f;}
 void colorOverlay(TextView v,int bg,int color){v.setBackground(a.shape(bg,22));v.setTextColor(color);}
 void primary(TextView t){t.setTextColor(a.dark?0xff123524:Color.WHITE);t.setBackground(a.shape(a.dark?0xffa4efc6:0xff236b4c,24));}
 void toast(String s){Toast.makeText(a,s,Toast.LENGTH_LONG).show();}
 static String duration(long sec){
  long m=Math.max(1,(sec+30)/60);return (m>=60?(m/60)+" h ":"")+(m%60)+" min";
 }
 void sync(){
  if(a.isDestroyed()||a.tab!=5)return;
  if(!Guide.active){if(wasActive){wasActive=false;previews=Collections.emptyList();route=null;publicRide=null;publicRides=Collections.emptyList();publicQueried=false;start=null;previewFix=null;message="Guía finalizada";a.getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);refresh();}return;}
  if(!wasActive||navHud==null){wasActive=true;refresh();return;}
  if(Guide.transitRide!=null&&boardState!=Guide.transitBoarded){refresh();return;}
  a.getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);route=Guide.route;
  if(Guide.transitRide!=null)publicRide=Guide.transitRide;
  Location l=Guide.fix;String primary=Guide.status,after="";
  navSpeed.setText("--");navLimit.setText("");navSpeedCard.setBackground(a.shape(0xdd0b1620,26));
  navTime.setText("");navDist.setText("");navArrival.setText("");
  if(Guide.transitRide!=null){
   Network.Ride ride=Guide.transitRide;Network.Ride lastRide=ride.next==null?ride:ride.next;
   after="L"+ride.t.line+" · "+ride.t.head+" · Horario programado";
   navTime.setText(Network.clock(lastRide.end));
   navDist.setText("Llegada prevista");
   navArrival.setText(Guide.transitBoarded?"Seguimiento del teléfono":"Pulsa He subido");
   if(l!=null&&follow)map.center(l.getLatitude(),l.getLongitude(),16);
  }else if(l!=null&&route!=null){
   if(follow)map.center(l.getLatitude(),l.getLongitude(),17);
   int index=Math.max(0,Math.min(Guide.track.index,route.last()));
   int i=Guide.track.maneuver(route),j=i+1;
   while(j<route.last()&&route.instructions[j]==null)j++;
   double remaining=Math.max(0,route.dist[route.last()]-Guide.track.progress);
   double left=Math.max(0,route.dist[i]-Guide.track.progress);
   String instruction=route.instructions[i]==null?Guide.status:route.instructions[i];
   primary=meters(left)+"  ·  "+instruction;
   after=j<=route.last()&&route.instructions[j]!=null?"Después · "+route.instructions[j]:end==null?"":"Después · llegada a "+end.name;
   navArrow.setText(instruction.toLowerCase(Locale.ROOT).contains("izquierda")?"↰":instruction.toLowerCase(Locale.ROOT).contains("derecha")?"↱":instruction.toLowerCase(Locale.ROOT).contains("rotonda")?"⟳":"↑");
   long eta=Math.round(route.seconds*remaining/Math.max(1,route.dist[route.last()]));
   navTime.setText(duration(eta));navDist.setText(meters(remaining));
   navArrival.setText("· "+LocalTime.now().plusSeconds(eta).format(java.time.format.DateTimeFormatter.ofPattern("HH:mm")));
   int limit=route.limits[index];double speed=l.hasSpeed()?l.getSpeed()*3.6:-1;
   navSpeed.setText(speed<0?"--":String.valueOf(Math.round(speed)));
   navLimit.setText(limit>0?"Límite "+limit:"");
   if(Guide.over)navSpeedCard.setBackground(a.shape(0xffc62828,26));
  }
  navPrimary.setText(primary);navAfter.setText(after);
  navCompass.setText(follow?"N":"◎");
  if(navBoard!=null)navBoard.setVisibility(Guide.transitRide!=null&&!Guide.transitBoarded?View.VISIBLE:View.GONE);
  map.invalidate();
 }
 boolean back(){if(Guide.active){a.moveTaskToBack(true);return true;}if(expanded){expanded=false;refresh();return true;}if(end!=null){end=null;plan();return true;}return false;}
 List<Network.Stop> nearbyStops(Place place){
  Network net=activeNet();if(net==null)return new ArrayList<>();List<Network.Stop> stops=new ArrayList<>(net.stops.values());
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
  Network net=activeNet();if(net==null)return new ArrayList<>();
  List<Departure> result=new ArrayList<>();ZonedDateTime now=ZonedDateTime.now(Network.TZ);
  for(int offset=0;offset<=1;offset++){
   LocalDate date=now.toLocalDate().plusDays(offset);long base=Network.zero(date);
   Set<String> active=net.active(date);
   for(Network.Trip trip:net.trips.values())if(active.contains(trip.service)){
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
  Network net=activeNet();if(net==null){result.message="Horarios no disponibles";return result;}
  List<Network.Stop> starts=nearbyStops(origin),ends=nearbyStops(destination);
  if(starts.isEmpty()||ends.isEmpty()){result.message="No hay paradas de transporte dentro de 2,5 km";return result;}
  Map<String,Network.Ride> unique=new HashMap<>();
  Map<Network.Stop,Route> access=new HashMap<>();
  long now=ZonedDateTime.now(Network.TZ).toEpochSecond();
  for(Network.Stop from:starts){
   Route walk=walking(origin,from);access.put(from,walk);
   long walkSeconds=GpsPolicy.accessSeconds(walk==null?-1:walk.seconds,distance(origin.lat,origin.lon,from.lat,from.lon));
   for(Network.Stop to:ends){
    if(from==to)continue;
    ZonedDateTime departure=Instant.ofEpochSecond(now+walkSeconds).atZone(Network.TZ);
    for(Network.Ride ride:net.find(from,to,departure,false)){
     String key=ride.t.line+"|"+ride.start+"|"+ride.t.calls.get(ride.j).stop.id;
     unique.put(key,ride);
    }
   }
  }
  if(unique.isEmpty()){
   Map<String,Network.Ride> transfers=new HashMap<>();
   for(Network.Stop from:starts)for(Network.Stop to:ends)if(from!=to){
    Route walk=access.get(from);long seconds=GpsPolicy.accessSeconds(walk==null?-1:walk.seconds,distance(origin.lat,origin.lon,from.lat,from.lon));
    ZonedDateTime departure=Instant.ofEpochSecond(now+seconds).atZone(Network.TZ);
    for(Network.Ride ride:net.changes(from,to,departure,12)){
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
 final Map<Integer,List<Journey>> compared=new HashMap<>();
 Place comparedStart,comparedEnd;long comparedAt;
 int modeKey(){return mode==16?(a.p==2?5:4):Integer.numberOfTrailingZeros(mode);}
 Instant departure;
 void pickTime(){
  ZoneId zone=Journey.zone(start.lat,start.lon);ZonedDateTime now=ZonedDateTime.now(zone);
  DatePickerDialog date=new DatePickerDialog(a,(v,y,m,d)->new TimePickerDialog(a,(t,h,min)->{
   departure=LocalDateTime.of(y,m+1,d,h,min).atZone(zone).toInstant();
   if(departure.isBefore(Instant.now()))departure=null;
   compared.remove(4);compared.remove(5);plan();if(start!=null)requestPreview();
  },now.getHour(),now.getMinute(),true).show(),now.getYear(),now.getMonthValue()-1,now.getDayOfMonth());
  date.getDatePicker().setMinDate(System.currentTimeMillis()-86400000L);date.show();
 }
 void sortTrips(){
  new AlertDialog.Builder(a).setTitle("Ordenar alternativas").setItems(new String[]{"Menor duración","Menos transbordos","Menos tiempo a pie"},(d,i)->{
   previews.sort(Comparator.comparingLong(j->i==1?j.changes:i==2?j.walk:j.seconds));chosen=0;refresh();map.post(()->map.fit());
  }).show();
 }
 List<Journey> previews=Collections.emptyList();
 int chosen;
 static long lastQuery;
 boolean national;
 boolean hasRenfe(){return a.p==2&&start!=null&&end!=null&&Catalog.matchingRenfe(new File(a.getFilesDir(),"renfe"),start.lat,start.lon,end.lat,end.lon,renfeCache)!=null;}
 boolean outside(){
  if(end==null||Guide.roads==null)return false;
  boolean outsideGraph=!Guide.roads.inRegion(end)||(start!=null&&!Guide.roads.inRegion(start));
  if(mode==16)return GpsPolicy.onlineTransit(national,activeNet()!=null||a.file().isFile(),outsideGraph,Guide.roads.area!=null);
  return national||outsideGraph;
 }
 void requestPreview(){
  if(start==null||end==null){toast("Elige origen y destino");return;}
  final Place from=start,to=end;final int id=token;
  final int selectedMode=mode;final boolean transit=mode==16,train=transit&&a.p==2;
  final String when=departure==null?"":"&time="+Uri.encode(departure.toString());
  String profile=mode==1?"car":mode==4?"bike":"foot";
  new AlertDialog.Builder(a).setTitle(transit?"Transporte · Transitous":"Ruta online")
   .setMessage(transit?"Transitous recibirá las coordenadas del origen y destino, la hora y tu IP. Consulta no comercial, bajo demanda, sin seguimiento en directo. Fuentes: transitous.org/sources/":from.name+" → "+to.name+"\n\nFOSSGIS recibe y registra las coordenadas de ambos puntos y tu IP. OSRM calcula la ruta sin tráfico en directo ni tus filtros locales. La guía GPS no recalcula fuera de la red local.")
   .setNegativeButton("Cancelar",null).setPositiveButton("Ver rutas",(d,w)->{
    if(id!=token||a.isDestroyed())return;
    if(SystemClock.elapsedRealtime()-lastQuery<(transit?3000:1100)){toast("Espera unos segundos antes de otra consulta");return;}
    final String serviceKey=transit?"transitous":"osrm";
    final long now=System.currentTimeMillis(),window=prefs.getLong("route-window-"+serviceKey,0L);
    final int count=prefs.getInt("route-count-"+serviceKey,0);
    if(!RouteServicePolicy.allowed(now,window,count,prefs.getLong("route-block-"+serviceKey,0L),transit)){toast("Límite de consultas alcanzado. Usa las rutas locales o vuelve más tarde.");return;}
    if(transit)prefs.edit().putLong("route-window-"+serviceKey,RouteServicePolicy.window(now,window)).putInt("route-count-"+serviceKey,RouteServicePolicy.tally(now,window,count)+1).apply();
    lastQuery=SystemClock.elapsedRealtime();final int requestId=++token;message="Buscando rutas…";refresh();
    calculation=worker.submit(()->{
     List<Journey> routes=new ArrayList<>();HttpURLConnection con=null;
     try{
      String url=transit?String.format(Locale.ROOT,"https://api.transitous.org/api/v5/plan?fromPlace=%.6f,%.6f&toPlace=%.6f,%.6f&numItineraries=3",from.lat,from.lon,to.lat,to.lon)+when+(train?"&transitModes=RAIL":""):String.format(Locale.ROOT,"https://routing.openstreetmap.de/routed-%s/route/v1/driving/%.6f,%.6f;%.6f,%.6f?alternatives=true&overview=full&steps=true&geometries=geojson",profile,from.lon,from.lat,to.lon,to.lat);
      con=(HttpURLConnection)new URL(url).openConnection();con.setUseCaches(false);
      String version=a.getPackageManager().getPackageInfo(a.getPackageName(),0).versionName;
      con.setRequestProperty("User-Agent",RouteServicePolicy.userAgent(version));
      con.setConnectTimeout(8000);con.setReadTimeout(20000);
      int status=con.getResponseCode();
      if(status==429||status==503){prefs.edit().putLong("route-block-"+serviceKey,RouteServicePolicy.retryUntil(System.currentTimeMillis(),con.getHeaderField("Retry-After"))).apply();throw new IOException("Service throttled");}
      if(status!=200)throw new IOException("Service unavailable");
      try(InputStream in=con.getInputStream();ByteArrayOutputStream data=new ByteArrayOutputStream()){
       byte[] buf=new byte[8192];int size;
       while((size=in.read(buf))!=-1){if(data.size()+size>4000000)throw new IOException();data.write(buf,0,size);}
       JSONArray options=new JSONObject(data.toString("UTF-8")).getJSONArray(transit?"itineraries":"routes");
       for(int i=0;i<Math.min(6,options.length());i++)try{
        Journey item=new Journey(options.getJSONObject(i),selectedMode);
        if(!train||item.rail)routes.add(item);
       }catch(JSONException bad){}
      }
     }catch(Exception e){routes.clear();}finally{if(con!=null)con.disconnect();}
     a.runOnUiThread(()->{
      if(token!=requestId||a.isDestroyed()||worker.isShutdown())return;
      if(!routes.isEmpty())compared.put(modeKey(),routes);previews=routes;chosen=0;route=routes.isEmpty()?null:routes.get(0).guidance;message=routes.isEmpty()?(System.currentTimeMillis()<prefs.getLong("route-block-"+serviceKey,0L)?"Servicio temporalmente limitado. Vuelve más tarde o usa rutas locales.":"Sin ruta online. Revisa los puntos o la conexión."):"";
      refresh();map.post(()->map.fit());
     });
    });
   }).show();
 }
 void plan(){
  if(start!=comparedStart||end!=comparedEnd){national=false;departure=null;}
  if(start!=comparedStart||end!=comparedEnd||SystemClock.elapsedRealtime()-comparedAt>300000){
   compared.clear();comparedStart=start;comparedEnd=end;comparedAt=SystemClock.elapsedRealtime();
  }
  previews=Collections.emptyList();chosen=0;
  int id=++token;if(calculation!=null)calculation.cancel(true);route=null;message="";expanded=false;publicQueried=false;
  publicRide=null;publicRides=Collections.emptyList();publicPlan=null;walkToStop=walkFromStop=null;
  if(outside()){
   publicQueried=true;
   if(compared.containsKey(modeKey())){
    previews=compared.get(modeKey());route=previews.get(0).guidance;refresh();map.post(()->map.fit());return;
   }
   message=mode==16?(a.p==2?"Tren · Conexiones y enlaces":"Transporte público · Consulta interurbana"):mode==2?"Moto disponible en el área de València":start==null?"Elige un origen para ver la ruta":"Ruta online · Estimación sin tráfico";refresh();map.fit();return;
  }
  if(start==null||end==null||Guide.roads==null){refresh();map.fit();return;}
  if(mode==16){
   publicRide=null;publicRides=Collections.emptyList();publicPlan=null;walkToStop=walkFromStop=null;
   if(activeNet()==null&&!a.busy&&a.file().isFile())a.load(false);
   if(activeNet()!=null){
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
   }else {message=a.busy?"Abriendo horarios descargados…":"No hay horarios locales cargados";refresh();}
   return;
  }
  Place s=start,d=end;int m=mode,skip=avoid();boolean shortWay=yes("short");message="Calculando…";refresh();
  calculation=worker.submit(()->{Route r=Guide.roads.route(s,d,m,skip,shortWay);a.runOnUiThread(()->{
   if(a.isDestroyed()||token!=id)return;route=r;message=r==null?"Sin ruta local · Revisa los puntos":"";refresh();map.post(()->map.fit());});});
 }
 void choose(Place p){new AlertDialog.Builder(a).setTitle(p.name).setItems(new String[]{"Ir aquí","Salir de aquí","Guardar lugar","Compartir punto","Descargar esta zona"},(d,i)->{if(i==4)zones.configure(p);else if(i==2)save(p);else if(i==3)share(p);else{if(i==0)end=p;else {cancelGPS();start=p;}plan();}}).show();}
 void search(boolean origin,String initial){
  if(Guide.roads==null){toast("Preparando el índice local");return;}
  LinearLayout l=a.box(false);l.setBackground(a.shape(a.card,22));l.setPadding(dp(12),dp(12),dp(12),dp(8));
  LinearLayout bar=a.box(true);l.addView(bar,-1,dp(56));bar.setBackground(a.shape(a.bg,26));
  EditText q=new EditText(a);q.setBackground(null);q.setTextColor(a.ink);q.setHintTextColor(a.dark?0xffbdcad7:0xff536477);q.setPadding(dp(16),0,0,0);q.setTextSize(17);q.setHint(origin?"¿Desde dónde?":"Calle, número y municipio");q.setSingleLine();bar.addView(q,new LinearLayout.LayoutParams(0,-1,1));
  TextView clear=new TextView(a);clear.setText("×");clear.setTextSize(26);clear.setTextColor(a.ink);clear.setGravity(Gravity.CENTER);clear.setContentDescription("Borrar búsqueda");clear.setOnClickListener(v->q.setText(""));bar.addView(clear,dp(48),-1);
  TextView hint=new TextView(a);hint.setTextColor(a.ink);hint.setTextSize(13);hint.setPadding(dp(16),dp(6),dp(12),dp(6));l.addView(hint);
  ListView list=new ListView(a);l.addView(list,-1,dp(136));
  TextView online=btn(l,"Buscar en toda España · Online",0,()->{});
  online.setVisibility(View.GONE);
  Dialog dialog=new Dialog(a);dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);dialog.setContentView(l);
  dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);dialog.getWindow().setGravity(Gravity.TOP);dialog.getWindow().setDimAmount(.20f);
  btn(l,"Volver al mapa",0,dialog::dismiss);primary(online);
  final boolean[] onlineBusy={false};
  Runnable filter=()->{
   String query=q.getText().toString().trim();List<Place> found=new ArrayList<>();
   final double lat=Math.toDegrees(Math.atan(Math.sinh(Math.PI*(1-2*map.cy)))),lon=map.cx*360-180;
   boolean coordinates=false,portal=false;
   String street=streetOnly(query);
   if(query.isEmpty()){for(String key:prefs.getAll().keySet())if(key.startsWith("place."))found.add(read(key));}
   else{
    try{String[] xy=query.split(",",-1);if(xy.length==2){double y=Double.parseDouble(xy[0]),x=Double.parseDouble(xy[1]);if(Math.abs(y)<85&&Math.abs(x)<180){coordinates=true;found.add(new Place(y,x,query));}}}catch(NumberFormatException ignored){}
    if(!coordinates){
     found.addAll(Guide.roads.portals(query,lat,lon));portal=!found.isEmpty();
     if(!portal){
      if(Zones.towns!=null&&query.length()>=3)found.addAll(Zones.towns.search(query,4));
      List<Place> streets=Guide.roads.search(street,lat,lon);
      // A street can be found without a third-party house-number index. Prefer exact local query first.
      if(streets.isEmpty()){
       String approximate=approximateStreet(query);
       if(!approximate.equals(street)){
        List<Place> candidates=Guide.roads.search(approximate,lat,lon);
        if(!candidates.isEmpty()){streets=candidates;street=approximate;}
       }
      }
      if(!street.equals(query)&&Guide.roads.area!=null){
       List<Place> precise=Guide.roads.search(query,lat,lon);
       if(!precise.isEmpty()){streets=precise;street=query;}
      }
      if(found.isEmpty()||!streets.isEmpty()&&!norm(found.get(0).name).startsWith(norm(query)+" ·"))found.addAll(0,streets);
      else found.addAll(streets);
     }
    }
   }
   q.setError(null);
   hint.setText(query.isEmpty()?(found.isEmpty()?"Escribe una calle o un lugar":"Lugares guardados"):portal?"Entrada · D. G. del Catastro (Ministerio de Hacienda)":coordinates?"Coordenadas":found.isEmpty()?"Sin resultados locales":!street.equals(query)?"Calle aproximada · Comprueba municipio y portal":"Resultados sin conexión · Distancia al centro del mapa");
   list.setVisibility(found.isEmpty()?View.GONE:View.VISIBLE);list.getLayoutParams().height=dp(found.size()==1?80:150);list.requestLayout();
   online.setVisibility(query.length()>2&&!coordinates&&!portal?View.VISIBLE:View.GONE);
   list.setAdapter(new ArrayAdapter<Place>(a,android.R.layout.simple_list_item_1,found){
    public View getView(int i,View v,ViewGroup g){TextView text=(TextView)super.getView(i,v,g);Place p=getItem(i);text.setTextColor(a.ink);text.setSingleLine(false);text.setTextSize(16);text.setMinHeight(dp(68));text.setText(p.name+"\n"+(p instanceof Towns.Town?"GeoNames · ":"")+meters(distance(lat,lon,p.lat,p.lon))+" del centro del mapa");return text;}
   });
  };
  online.setOnClickListener(v->{
   String query=q.getText().toString().trim();
   if(query.length()<3||onlineBusy[0])return;
   new AlertDialog.Builder(a).setTitle("Búsqueda online")
    .setMessage("Se enviará «"+query+"» y tu dirección IP a CartoCiudad (IGN) para buscar en España. Tu ubicación GPS no se enviará. ¿Continuar?")
    .setNegativeButton("Cancelar",null)
    .setPositiveButton("Buscar",(confirm,which)->{
     onlineBusy[0]=true;online.setEnabled(false);online.setText("Buscando online…");
     worker.execute(()->{
      List<Place> results=new ArrayList<>();String failure=null;
      try{results=geocode(query);}catch(Exception e){failure="No se pudo consultar el geocodificador. Comprueba la conexión e inténtalo de nuevo.";}
      List<Place> found=results;String error=failure;
      a.runOnUiThread(()->{
       onlineBusy[0]=false;online.setEnabled(true);online.setText("Buscar en toda España · Online");
       if(a.isDestroyed()||!dialog.isShowing()||!query.equals(q.getText().toString().trim()))return;
       if(error!=null){q.setError(error);return;}
       if(found.isEmpty()){q.setError("Sin resultados en España. Añade el municipio.");return;}
       list.getLayoutParams().height=dp(found.size()==1?86:160);list.requestLayout();list.setVisibility(View.VISIBLE);hint.setText("CartoCiudad © IGN · Comprueba el número");q.setError(null);
       list.setAdapter(new ArrayAdapter<Place>(a,android.R.layout.simple_list_item_1,found){
        public View getView(int i,View v,ViewGroup g){TextView text=(TextView)super.getView(i,v,g);Place p=getItem(i);text.setTextColor(a.ink);text.setSingleLine(false);text.setTextSize(16);text.setMinHeight(dp(68));text.setText(p.name+"\nCartoCiudad © IGN");return text;}
       });
      });
     });
    }).show();
  });
  q.addTextChangedListener(new android.text.TextWatcher(){public void beforeTextChanged(CharSequence s,int x,int y,int z){}public void onTextChanged(CharSequence s,int x,int y,int z){}public void afterTextChanged(android.text.Editable e){q.removeCallbacks(filter);list.setAdapter(null);online.setVisibility(View.GONE);hint.setText("Buscando…");q.postDelayed(filter,160);}});
  list.setOnItemClickListener((v,w,i,id)->{Place p=(Place)list.getItemAtPosition(i);dialog.dismiss();if(origin){cancelGPS();start=p;}else end=p;plan();});dialog.show();dialog.getWindow().setLayout(a.getResources().getDisplayMetrics().widthPixels-dp(20),-2);q.setText(initial);dialog.setOnDismissListener(x->q.removeCallbacks(filter));if(initial.isEmpty()){q.requestFocus();dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE);}
 }
 static class City extends Place {
  final List<double[]> rings=new ArrayList<>();
  City(double lat,double lon,String name,String geometry){
   super(lat,lon,name);
   java.util.regex.Matcher m=java.util.regex.Pattern.compile("\\(([^()]+)\\)").matcher(geometry);
   while(m.find()&&rings.size()<100){
    String[] coords=m.group(1).split(",");double[] ring=new double[coords.length*2];int count=0;
    for(int i=0;i<coords.length;i+=Math.max(1,coords.length/1500)){
     String[] pair=coords[i].trim().split(" +");if(pair.length!=2)continue;
     double x=Double.parseDouble(pair[0]),y=Double.parseDouble(pair[1]);
     ring[count++]=mx(x);ring[count++]=my(y);
    }
    if(count>=6)rings.add(Arrays.copyOf(ring,count));
   }
  }
 }
 City city(JSONObject candidate)throws Exception{
  String uri=Uri.parse("https://www.cartociudad.es/geocoder/api/geocoder/find").buildUpon()
   .appendQueryParameter("id",candidate.getString("id")).appendQueryParameter("type",candidate.getString("type")).build().toString();
  HttpURLConnection h=(HttpURLConnection)new URL(uri).openConnection();
  h.setRequestProperty("User-Agent","MouVLC/2.0 (Android)");h.setConnectTimeout(7000);h.setReadTimeout(12000);
  try(InputStream in=h.getInputStream();ByteArrayOutputStream data=new ByteArrayOutputStream()){
   byte[] buf=new byte[8192];int size;
   while((size=in.read(buf))!=-1){if(data.size()+size>5000000)throw new IOException();data.write(buf,0,size);}
   JSONObject f=new JSONObject(data.toString("UTF-8"));double y=f.getDouble("lat"),x=f.getDouble("lng");
   if(!(y>27&&y<44&&x> -19&&x<5))throw new IOException();
   return new City(y,x,f.getString("address")+" · "+f.optString("comunidadAutonoma","España"),f.optString("geom",""));
  }finally{h.disconnect();}
 }
 List<Place> geocode(String query)throws IOException,JSONException{
  Uri uri=Uri.parse("https://www.cartociudad.es/geocoder/api/geocoder/candidates").buildUpon()
   .appendQueryParameter("q",query).appendQueryParameter("limit","8")
   .build();
  HttpURLConnection connection=(HttpURLConnection)new URL(uri.toString()).openConnection();
  connection.setConnectTimeout(10000);connection.setReadTimeout(15000);
  connection.setRequestProperty("User-Agent","MouVLC/2.0.0-beta16 (Android; public transport map)");
  try{
   int code=connection.getResponseCode();
   if(code!=200)throw new IOException("Geocoder HTTP "+code);
   StringBuilder body=new StringBuilder();
   try(BufferedReader reader=new BufferedReader(new InputStreamReader(connection.getInputStream(),"UTF-8"))){
    char[] buffer=new char[4096];int count,total=0;
    while((count=reader.read(buffer))!=-1){total+=count;if(total>1000000)throw new IOException("Geocoder response too large");body.append(buffer,0,count);}
   }
   JSONArray features=new JSONArray(body.toString());
   List<Place> result=new ArrayList<>();
   boolean requestedCity=false;
   for(int i=0;i<features.length()&&result.size()<8;i++){
    JSONObject f=features.optJSONObject(i);if(f==null)continue;
    if(!requestedCity&&("poblacion".equals(f.optString("type"))||"municipio".equals(f.optString("type")))){
     requestedCity=true;
     try{result.add(city(f));}catch(Exception ignored){}
     continue;
    }
    double lat=f.optDouble("lat",Double.NaN),lon=f.optDouble("lng",Double.NaN);
    if(!Double.isFinite(lat)||!Double.isFinite(lon)||lat<27||lat>44||lon< -19||lon>5)continue;
    String name=f.optString("address","").trim();
    if(name.isEmpty()||name.equals("null"))continue;
    String town=f.optString("muni","");
    if(!town.isEmpty()&&!norm(name).contains(norm(town)))name+=" · "+town;
    if(!"portal".equalsIgnoreCase(f.optString("type")))name+=" · Sin portal confirmado";
    else if(!Roads.matchesAddress(query,f.optInt("portalNumber",-1),town))name="Otra sugerencia · "+name;
    result.add(new Place(lat,lon,name));
   }
   result.sort(Comparator.comparingInt(p->p.name.startsWith("Otra sugerencia")?2:p.name.endsWith("Sin portal confirmado")?1:0));
   return result;
  }finally{connection.disconnect();}
 }
 void save(Place p){String[] labels={"Casa","Trabajo","Coche",p.name};new AlertDialog.Builder(a).setTitle("Guardar en el dispositivo").setItems(labels,(d,i)->{prefs.edit().putString("place."+labels[i],p.lat+","+p.lon).apply();toast("Guardado · "+labels[i]);}).show();}
 Place read(String k){String[] s=prefs.getString(k,"").split(",");return new Place(Double.parseDouble(s[0]),Double.parseDouble(s[1]),k.substring(6));}
 void saved(String name){String k="place."+name;if(prefs.contains(k)){end=read(k);plan();}else toast("Mantén pulsado el mapa para guardar "+name);}
 void share(Place p){a.startActivity(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,p.name+" https://www.openstreetmap.org/?mlat="+p.lat+"&mlon="+p.lon),"Compartir punto"));}
 void menu(){
  Dialog d=new Dialog(a);d.requestWindowFeature(Window.FEATURE_NO_TITLE);
  LinearLayout body=a.box(false);body.setBackground(a.shape(a.card,28));body.setPadding(dp(16),dp(10),dp(16),dp(16));
  LinearLayout grab=a.box(true);grab.setGravity(Gravity.CENTER);
  View pill=new View(a);pill.setBackground(a.shape(a.dark?0xff3a5369:0xffcdd8e2,4));grab.addView(pill,dp(36),dp(4));body.addView(grab);
  LinearLayout head=a.box(true);head.setGravity(Gravity.CENTER_VERTICAL);
  TextView title=a.label(head,"MouVLC",22,true);title.setPadding(dp(6),dp(4),dp(6),dp(4));
  a.label(head,"Navegación y movilidad",12,false).setTextColor(a.dark?0xffbacbd9:0xff546575);
  TextView close=new TextView(a);close.setText("×");close.setTextSize(26);close.setTextColor(a.ink);close.setGravity(Gravity.CENTER);
  close.setContentDescription("Cerrar menú");close.setOnClickListener(v->d.dismiss());head.addView(close,dp(48),dp(48));
  body.addView(head);
  EditText q=new EditText(a);q.setHint("Buscar en el menú");q.setSingleLine();q.setTextColor(a.ink);q.setHintTextColor(a.dark?0xffbacbd9:0xff546575);
  q.setBackground(a.shape(a.bg,22));q.setPadding(dp(16),dp(10),dp(16),dp(10));q.setTextSize(15);q.setTypeface(Typeface.create("sans-serif",Typeface.NORMAL));
  body.addView(q,-1,dp(50));
  ScrollView sc=new ScrollView(a);LinearLayout list=a.box(false);sc.addView(list);body.addView(sc,new LinearLayout.LayoutParams(-1,0,1f));
  final int[][] groups={
   {R.drawable.nav_bell,R.drawable.mv_favoritos,R.drawable.mv_bici,R.drawable.mv_metro,R.drawable.nav_arrow},
   {R.drawable.mv_ubicacion,R.drawable.mv_mapa,R.drawable.nav_arrow,R.drawable.mv_ubicacion,R.drawable.mv_ubicacion,R.drawable.mv_ubicacion},
   {R.drawable.mv_luna,R.drawable.mv_mapa,R.drawable.mv_metro,R.drawable.mv_tarjeta,R.drawable.mv_mas}
  };
  final String[][] names={
   {SettingsPanel.tr(a,"Ajustes","Settings","Configuració"),"Lugares guardados","Valenbisi","Transporte público","Tráfico DGT ↗"},
   {"Gasolineras","Aparcamientos","Carga eléctrica","Farmacias","Hospitales","Restaurantes"},
   {"Tema","Mapas sin conexión","Horarios oficiales sin conexión","Datos y licencias","Privacidad"}
  };
  final String[] sections={"TU VIAJE","EXPLORAR CERCA","MAPA Y DATOS"};
  final String[] queries={"","","gasolinera","aparcamiento","cargador","farmacia","hospital","restaurante"};
  Runnable draw=()->{
   list.removeAllViews();String filter=Network.norm(q.getText().toString());
   for(int g=0;g<groups.length;g++){
    LinearLayout rows=a.box(false);boolean any=false;
    for(int i=0;i<names[g].length;i++){
     if(!filter.isEmpty()&&!Network.norm(names[g][i]).contains(filter))continue;
     any=true;final int gi=g,ii=i;
     LinearLayout row=a.box(true);row.setMinimumHeight(dp(56));row.setBackground(a.shape(a.bg,18));
     row.setOnClickListener(v->{d.dismiss();runMenu(gi,ii,queries);});
     ImageView icon=new ImageView(a);android.graphics.drawable.Drawable dr=a.getDrawable(groups[g][i]).mutate();
     dr.setTint(a.dark?0xff8ad2ff:0xff0063a5);icon.setImageDrawable(dr);
     LinearLayout.LayoutParams ip=new LinearLayout.LayoutParams(dp(40),dp(40));ip.setMargins(dp(12),0,dp(14),0);row.addView(icon,ip);
     TextView t=a.label(row,names[g][i],15,true);t.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));t.setPadding(dp(2),dp(8),dp(12),dp(8));
     TextView arrow=new TextView(a);arrow.setText("›");arrow.setTextSize(22);arrow.setTextColor(a.dark?0xff8aa8bd:0xff7c94a8);arrow.setGravity(Gravity.CENTER);
     row.addView(arrow,dp(36),dp(48));list.addView(row);
    }
    if(any){TextView cap=a.label(list,sections[g],12,true);cap.setTextColor(a.dark?0xff8ad2ff:0xff0063a5);cap.setPadding(dp(8),dp(12),dp(8),dp(2));cap.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));}
   }
  };
  q.addTextChangedListener(new android.text.TextWatcher(){
   public void beforeTextChanged(CharSequence t,int x,int y,int z){}
   public void onTextChanged(CharSequence t,int x,int y,int z){}
   public void afterTextChanged(android.text.Editable t){draw.run();}
  });
  draw.run();d.setContentView(body);
  Window w=d.getWindow();w.setBackgroundDrawableResource(android.R.color.transparent);w.setGravity(Gravity.BOTTOM);w.setDimAmount(.35f);
  d.show();w.setLayout(Math.min(a.getResources().getDisplayMetrics().widthPixels-dp(12),dp(560)),Math.min(a.getResources().getDisplayMetrics().heightPixels*3/4,-2));
  q.requestFocus();w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
 }
 void savedPlaces(){
  LinearLayout l=a.box(false);Dialog d=zones.sheet("Lugares guardados",l);
  List<String> keys=new ArrayList<>();
  for(String k:prefs.getAll().keySet())if(k.startsWith("place."))keys.add(k);
  Collections.sort(keys);
  if(keys.isEmpty())a.label(l,"Aún no hay lugares guardados. Mantén pulsado el mapa o usa «Guardar» en un destino para añadir Casa, Trabajo, Coche o cualquier sitio.",14,false);
  for(String k:keys){
   try{
    String name=k.substring(6),v=prefs.getString(k,"");String[] xy=v.split(",");
    Place p=new Place(Double.parseDouble(xy[0]),Double.parseDouble(xy[1]),name);
    LinearLayout row=a.box(true);row.setBackground(a.shape(a.bg,18));l.addView(row);
    TextView t=btn(row,name+"\n"+String.format(Locale.ROOT,"%.5f, %.5f",p.lat,p.lon),0,()->{
     d.dismiss();follow=false;map.center(p.lat,p.lon,17);end=p;plan();
    });t.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
    TextView rm=new TextView(a);rm.setText("×");rm.setTextSize(22);rm.setTextColor(a.ink);rm.setGravity(Gravity.CENTER);rm.setContentDescription("Quitar "+name);
    rm.setOnClickListener(v2->{prefs.edit().remove(k).apply();d.dismiss();savedPlaces();});row.addView(rm,dp(48),dp(56));
   }catch(Exception ignored){}
  }
  a.label(l,"Se guardan solo en este dispositivo.",12,false);
 }
 void runMenu(int g,int i,String[] queries){
  if(g==0){
   if(i==0)settings();else if(i==1)savedPlaces();
   else if(i==2)Bikes.show(a);else if(i==3)a.go(4);
   else a.open("https://www.dgt.es/conoce-el-estado-del-trafico/informacion-e-incidencias-de-trafico/");
  }else if(g==1)search(false,queries[i+2]);
  else if(i==0)new AlertDialog.Builder(a).setTitle("Tema").setItems(new String[]{"Automático","Claro","Oscuro","AMOLED"},(x,j)->{prefs.edit().putInt("theme",j).apply();showTheme();}).show();
  else if(i==1)zones.open();
  else if(i==2)zones.timetables();
  else if(i==3)new SettingsPanel(a).about();
  else SettingsPanel.privacy(a);
 }
 void showTheme(){a.render();}
 void settings(){
  if(!Guide.active){new SettingsPanel(a).show();return;}
  String[] keys={"voice","vibrate","turn","arrival","speed","tone","silent","short","toll","highway","stairs"};
  String[] title={"Voz","Vibración","Avisos de giro","Aviso de llegada","Exceso de velocidad · +5 km/h","Sonido breve","Silencio total","Ruta más corta","Evitar peajes","Evitar vías rápidas","Evitar escaleras"};
  LinearLayout l=a.box(false);ScrollView sc=new ScrollView(a);sc.addView(l);
  for(int i=0;i<(Guide.active?7:keys.length);i++){String k=keys[i];CheckBox c=new CheckBox(a);c.setText(title[i]);c.setChecked(prefs.getBoolean(k,i<5));c.setOnCheckedChangeListener((v,on)->prefs.edit().putBoolean(k,on).apply());l.addView(c,-1,dp(46));}
  TextView titleView=new TextView(a);titleView.setText("   Volumen de voz y sonido");l.addView(titleView);SeekBar bar=new SeekBar(a);bar.setProgress(prefs.getInt("volume",75));l.addView(bar,-1,dp(46));
  AlertDialog.Builder builder=new AlertDialog.Builder(a).setTitle("Avisos y ruta").setView(sc).setPositiveButton("Listo",null).setOnDismissListener(d->{prefs.edit().putInt("volume",bar.getProgress()).apply();if(!Guide.active&&route!=null)plan();});
  if(!Guide.active)builder.setNeutralButton(a.updates.label(),(d,i)->a.updates.show());
  builder.show();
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
 boolean navigation,useFixAsOrigin=true;LocationListener once;Location pendingFix;final Handler gpsHandler=new Handler(Looper.getMainLooper());Runnable gpsTimeout;
 boolean precise(){return a.checkSelfPermission("android.permission.ACCESS_FINE_LOCATION")==PackageManager.PERMISSION_GRANTED;}
 boolean hasLocation(){return precise()||a.checkSelfPermission("android.permission.ACCESS_COARSE_LOCATION")==PackageManager.PERMISSION_GRANTED;}
 void request(boolean nav){request(nav,true);}
 void request(boolean nav,boolean asOrigin){
  cancelGPS();navigation=nav;useFixAsOrigin=asOrigin;ArrayList<String> permissions=new ArrayList<>();
  if(!hasLocation()||nav&&!precise()){permissions.add("android.permission.ACCESS_COARSE_LOCATION");permissions.add("android.permission.ACCESS_FINE_LOCATION");}
  if(nav&&Build.VERSION.SDK_INT>=33&&a.checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=PackageManager.PERMISSION_GRANTED)permissions.add("android.permission.POST_NOTIFICATIONS");
  if(permissions.isEmpty())permission();else a.requestPermissions(permissions.toArray(new String[0]),51);
 }
 void begin(){new AlertDialog.Builder(a).setTitle("Guía GPS · Beta").setMessage("Ruta estimada sin tráfico. Puede faltar información de giros, accesos y límites. Comprueba los puntos en el mapa y respeta las señales. El GPS seguirá activo hasta finalizar la guía.").setPositiveButton("Iniciar",(d,i)->request(true)).setNegativeButton("Cancelar",null).show();}
 void beginTransit(){
  if(publicRide==null)return;
  new AlertDialog.Builder(a).setTitle("Seguir viaje en transporte")
   .setMessage("Usaremos el GPS de este teléfono para mostrar dónde estás y avisarte de las paradas. Los horarios son programados: no hay posición en directo del autobús o metro. El seguimiento continúa en segundo plano hasta que lo finalices.")
   .setPositiveButton("Iniciar seguimiento",(dialog,index)->request(true)).setNegativeButton("Ahora no",null).show();
 }
 void gps(){request(false,true);}
 void centerLocation(){request(false,false);}
 static boolean freshFix(Location l,long maxAge,float maxAccuracy){
  return l!=null&&l.hasAccuracy()&&GpsPolicy.accepts(l.getLatitude(),l.getLongitude(),l.getAccuracy(),SystemClock.elapsedRealtime()-l.getElapsedRealtimeNanos()/1000000,maxAge,maxAccuracy);
 }
 void cancelGPS(){LocationListener listener=once;once=null;if(listener!=null)try{a.getSystemService(LocationManager.class).removeUpdates(listener);}catch(RuntimeException ignored){}if(gpsTimeout!=null){gpsHandler.removeCallbacks(gpsTimeout);gpsTimeout=null;}pendingFix=null;}
 void acceptOrigin(Location l,LocationListener target){
  if(once!=target||!freshFix(l,15000,1000))return;
  boolean asOrigin=useFixAsOrigin;cancelGPS();applyLocation(l,asOrigin);
 }
 void applyLocation(Location l,boolean asOrigin){
  if(!freshFix(l,15000,1000))return;
  previewFix=new Location(l);
  if(asOrigin){
   String label="Mi ubicación";
   if(l.getAccuracy()>50){label+=" · ±"+Math.round(l.getAccuracy())+" m";toast("Origen aproximado (±"+Math.round(l.getAccuracy())+" m). Comprueba el punto en el mapa.");}
   start=new Place(l.getLatitude(),l.getLongitude(),label);plan();
  }else if(map!=null){map.center(l.getLatitude(),l.getLongitude(),16);follow=true;map.invalidate();}
 }
 void permission(){
  if(!hasLocation()){toast("Sin permiso de ubicación. Puedes elegir el origen manualmente.");return;}
  if(navigation&&!precise()){toast("Para iniciar el seguimiento, concede ubicación precisa y vuelve a intentarlo.");return;}
  LocationManager manager=a.getSystemService(LocationManager.class);
  cancelGPS();
  if(navigation){
   if(route==null&&!(mode==16&&publicRide!=null)){toast("Calcula una ruta antes de iniciar la guía");return;}
   if(!manager.isProviderEnabled(LocationManager.GPS_PROVIDER)){toast("Activa el GPS antes de iniciar la guía");return;}
   Guide.route=mode==16?null:route;Guide.transitRide=mode==16?publicRide:null;Guide.end=end;
   Guide.shortest=yes("short");Guide.avoid=avoid();follow=true;
   try{a.startForegroundService(new Intent(a,Guide.class));}catch(RuntimeException ex){Guide.route=null;Guide.transitRide=null;Guide.end=null;toast("No se pudo iniciar la guía. Revisa los permisos y el GPS.");}return;
  }
  toast("Buscando ubicación…");
  once=new LocationListener(){public void onLocationChanged(Location l){
    if(once!=this||!freshFix(l,15000,1000))return;
    if(!freshFix(pendingFix,15000,1000)||l.getAccuracy()<pendingFix.getAccuracy())pendingFix=new Location(l);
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
   if(freshFix(pendingFix,15000,1000))acceptOrigin(pendingFix,target);
   else{cancelGPS();toast("No se recibió ubicación. Elige el origen manualmente.");}
  };
  gpsHandler.postDelayed(gpsTimeout,15000);
 }
}

package com.buddyapps.appandroid;
import android.view.*;
import android.graphics.*;
import android.net.http.HttpResponseCache;
import android.util.LruCache;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;
import java.net.*;
import java.util.function.Consumer;
import static com.buddyapps.appandroid.Network.*;

class Plot extends View {
 static final ExecutorService pool=Executors.newFixedThreadPool(2);
 static final LruCache<String,Bitmap> tiles=new LruCache<>(44);
 final MainActivity host;
 final Network net;
 final float u;
 final Paint pen=new Paint(3),base=new Paint(3);
 final ScaleGestureDetector scale;
 final GestureDetector drag;
 final Set<String> pending=new HashSet<>(),failed=new HashSet<>();
 final List<RectF> markers=new ArrayList<>();
 final List<RectF> labels=new ArrayList<>();
 volatile Set<String> visible=Collections.emptySet();
 Collection<Stop> stops;
 Stop selected;
 String line="";
 double cx=mx(-.376),cy=my(39.47),zoom=13;
 boolean moving,aerial; final Paint photo=new Paint(Paint.FILTER_BITMAP_FLAG);
 final Runnable settle=()->{moving=false;invalidate();};
 double world(){return 256*u*Math.pow(2,zoom);}
 float x(double v){return (float)((v-cx)*world()+getWidth()/2);}
 float y(double v){return (float)((v-cy)*world()+getHeight()/2);}
 float px(Stop s){return x(mx(s.lon));}
 float py(Stop s){return y(my(s.lat));}
 void focus(Stop s){selected=s;if(s!=null){cx=mx(s.lon);cy=my(s.lat);zoom=14;}invalidate();}
 void filter(String id){
  line=id;stops=id.isEmpty()?net.stops.values():net.byLine.get(id);
  if(!id.isEmpty()){
   double l=1,r=0,t=1,b=0;
   for(Stop s:stops){double a=mx(s.lon),d=my(s.lat);l=Math.min(l,a);r=Math.max(r,a);t=Math.min(t,d);b=Math.max(b,d);}
   cx=(l+r)/2;cy=(t+b)/2;
   zoom=Math.max(8,Math.min(16,Math.log(Math.min(getWidth()/(r-l),getHeight()/(b-t))/(310*u))/Math.log(2)));
  }else{cx=mx(-.376);cy=my(39.47);zoom=13;}
  invalidate();
 }
 void change(double n,float fx,float fy){
  double old=world();zoom=Math.max(4,Math.min(19,n));
  cx+=(fx-getWidth()/2)*(1/old-1/world());cy+=(fy-getHeight()/2)*(1/old-1/world());
  invalidate();
 }
 Plot(MainActivity a,Stop initial,Consumer<Stop> select){
  super(a);host=a;net=a.net;u=getResources().getDisplayMetrics().density;stops=net==null?Collections.emptyList():net.stops.values();selected=initial;
  if(initial!=null){cx=mx(initial.lon);cy=my(initial.lat);zoom=13;}
  pen.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));pen.setTextSize(12*u);pen.setStrokeJoin(Paint.Join.ROUND);pen.setStrokeCap(Paint.Cap.ROUND);
  if(a.dark)base.setColorFilter(new ColorMatrixColorFilter(new float[]{-.36f,-.41f,-.08f,0,233,-.19f,-.55f,-.08f,0,241,-.17f,-.37f,-.24f,0,246,0,0,0,1,0}));
  else base.setAlpha(208);
  scale=new ScaleGestureDetector(a,new ScaleGestureDetector.SimpleOnScaleGestureListener(){
   public boolean onScale(ScaleGestureDetector d){change(zoom+Math.log(d.getScaleFactor())/Math.log(2),d.getFocusX(),d.getFocusY());return true;}});
  drag=new GestureDetector(a,new GestureDetector.SimpleOnGestureListener(){
   public boolean onDown(MotionEvent e){return true;} public void onLongPress(MotionEvent e){hold(e.getX(),e.getY());}
   public boolean onScroll(MotionEvent a,MotionEvent b,float dx,float dy){if(!scale.isInProgress()){cx=Math.max(0,Math.min(1,cx+dx/world()));cy=Math.max(0,Math.min(1,cy+dy/world()));invalidate();}return true;}
   public boolean onDoubleTap(MotionEvent e){change(zoom+1,e.getX(),e.getY());return true;}
   public boolean onSingleTapConfirmed(MotionEvent e){Stop match=null;double best=24*u;for(Stop s:stops){double d=Math.hypot(px(s)-e.getX(),py(s)-e.getY());if(d<best){best=d;match=s;}}if(match!=null){selected=match;invalidate();select.accept(match);}return true;}
  });
 }
 void hold(float x,float y){}
 public boolean onTouchEvent(MotionEvent e){getParent().requestDisallowInterceptTouchEvent(true);moving=true;removeCallbacks(settle);postDelayed(settle,180);scale.onTouchEvent(e);drag.onTouchEvent(e);return true;}
 protected void onDetachedFromWindow(){visible=Collections.emptySet();super.onDetachedFromWindow();}
 static volatile long osmBlockedUntil,ignBlockedUntil;
 void request(String key){
  boolean photo=key.endsWith("/ign");
  if(System.currentTimeMillis()<(photo?ignBlockedUntil:osmBlockedUntil))return;
  if(!pending.add(key))return;
  File dir=new File(host.getCacheDir(),"streets");
  pool.execute(()->{
   boolean error=false;
   try{
    if(!visible.contains(key))return;
    synchronized(Plot.class){if(HttpResponseCache.getInstalled()==null)HttpResponseCache.install(dir,48L*1024*1024);}
    String[] parts=key.split("/");
    HttpURLConnection h=(HttpURLConnection)new URL(parts.length==4?"https://www.ign.es/wmts/pnoa-ma?SERVICE=WMTS&REQUEST=GetTile&VERSION=1.0.0&LAYER=OI.OrthoimageCoverage&STYLE=default&TILEMATRIXSET=GoogleMapsCompatible&TILEMATRIX="+parts[0]+"&TILECOL="+parts[1]+"&TILEROW="+parts[2]+"&FORMAT=image/jpeg":"https://tile.openstreetmap.org/"+parts[0]+"/"+parts[1]+"/"+parts[2]+".png").openConnection();
    h.setUseCaches(true);
    h.setRequestProperty("User-Agent",RouteServicePolicy.userAgent(host.getPackageManager().getPackageInfo(host.getPackageName(),0).versionName));
    h.setConnectTimeout(6000);h.setReadTimeout(8000);
    try{
     int code=h.getResponseCode();if(code==429||code==503){long until=RouteServicePolicy.retryUntil(System.currentTimeMillis(),h.getHeaderField("Retry-After"));if(photo)ignBlockedUntil=until;else osmBlockedUntil=until;}
     if(code!=200)throw new IOException();
     try(InputStream in=h.getInputStream()){Bitmap b=BitmapFactory.decodeStream(in);if(b==null)throw new IOException();tiles.put(key,b);}
    }finally{h.disconnect();}
   }catch(Exception e){error=true;}
   finally{boolean fail=error;post(()->{pending.remove(key);if(fail){if(failed.size()>160)failed.clear();failed.add(key);postDelayed(()->{if(failed.remove(key)&&visible.contains(key))invalidate();},60000);}invalidate();});}
  });
 }
 void streets(Canvas c){
  if(localOnly){visible=Collections.emptySet();localMap(c);}
  else tiles(c);
  if(preview!=null)drawBoundary(c,preview,true);
 }
 void tiles(Canvas c){
  int z=(int)Math.round(zoom),n=1<<z;double w=world();
  Set<String> keys=new LinkedHashSet<>();boolean offline=false;int loaded=0;
  for(int i=(int)((cx-getWidth()/2/w)*n);i<=Math.floor((cx+getWidth()/2/w)*n);i++)
   for(int j=(int)((cy-getHeight()/2/w)*n);j<=Math.floor((cy+getHeight()/2/w)*n);j++){
    if(i<0||j<0||i>=n||j>=n)continue;
    String key=z+"/"+i+"/"+j+(aerial?"/ign":"");keys.add(key);Bitmap b=tiles.get(key);
    if(b!=null){loaded++;c.drawBitmap(b,null,new RectF(x(i/(double)n),y(j/(double)n),x((i+1.)/n)+1,y((j+1.)/n)+1),aerial?photo:base);}
    else if(failed.contains(key))offline=true;
   }
  visible=keys;if(!moving)for(String k:keys)if(tiles.get(k)==null&&!failed.contains(k))request(k);
  boolean localFallback=false,localDrawn=false;
  if(!moving&&!keys.isEmpty()&&loaded*2<keys.size()&&Guide.roads!=null){localFallback=true;localDrawn=drawOfflineRoads(c,Guide.roads);}
  if(localFallback||offline){
   pen.setColor(host.ink);
   c.drawText(localFallback?(localDrawn?"Callejero local · cobertura parcial":"Mapa sin cobertura local"):"Mapa offline · cobertura parcial",12*u,22*u,pen);
  }
 }
 double latitude(double mercatorY){return Math.toDegrees(Math.atan(Math.sinh(Math.PI*(1-2*mercatorY))));}
 Area preview;
 boolean localOnly;
 final Paint textPaint=new Paint(Paint.ANTI_ALIAS_FLAG);
 final Paint halo=new Paint(Paint.ANTI_ALIAS_FLAG);
 final Path[] network={new Path(),new Path(),new Path(),new Path()};
 final ArrayList<RectF> nameRects=new ArrayList<>();
 void drawBoundary(Canvas c,Area area,boolean selection){
  RectF box=new RectF(x(mx(area.west)),y(my(area.north)),x(mx(area.east)),y(my(area.south)));
  pen.setStyle(Paint.Style.FILL);pen.setColor(selection?0x26009494:0x08008084);c.drawRect(box,pen);
  pen.setStyle(Paint.Style.STROKE);pen.setColor(host.dark?0xff61dbd0:0xff007474);pen.setStrokeWidth(2*u);
  pen.setPathEffect(new DashPathEffect(new float[]{8*u,5*u},0));c.drawRect(box,pen);pen.setPathEffect(null);pen.setStyle(Paint.Style.FILL);
 }
 void localMap(Canvas c){
  boolean drawn=Guide.roads!=null&&drawOfflineRoads(c,Guide.roads);
  if(Guide.roads!=null&&Guide.roads.area!=null)drawBoundary(c,Guide.roads.area,false);
  if(!drawn){
   String label=Guide.roads==null?"Preparando el mapa…":zoom<13?"Acerca el mapa para ver las calles":"Fuera de la zona guardada";
   pen.setColor(host.ink);pen.setTextSize(13*u);c.drawText(label,Math.max(14*u,getWidth()/2-pen.measureText(label)/2),getHeight()*.45f,pen);pen.setTextSize(12*u);
  }
 }
 boolean drawOfflineRoads(Canvas c,Roads roads){
  double west=(cx-getWidth()/2/world())*360-180,east=(cx+getWidth()/2/world())*360-180;
  int left=Math.max(0,(int)Math.floor((west*1e7-roads.gridMinX)/Roads.GRID_STEP)-1);
  int right=Math.min(roads.gridWidth-1,(int)Math.floor((east*1e7-roads.gridMinX)/Roads.GRID_STEP)+1);
  double north=latitude(cy-getHeight()/2/world()),south=latitude(cy+getHeight()/2/world());
  int top=Math.max(0,(int)Math.floor((south*1e7-roads.gridMinY)/Roads.GRID_STEP)-1);
  int bottom=Math.min(roads.gridHeight-1,(int)Math.floor((north*1e7-roads.gridMinY)/Roads.GRID_STEP)+1);
  if(zoom<12||left>right||top>bottom)return false;
  boolean dense=zoom<14.2;
  for(Path p:network)p.rewind();
  nameRects.clear();Set<String> labelled=new HashSet<>();List<String> names=new ArrayList<>();
  textPaint.setTextSize((zoom<16?10:12)*u);textPaint.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
  textPaint.setColor(host.dark?0xfff0f7ff:0xff203647);textPaint.setTextAlign(Paint.Align.CENTER);
  halo.set(textPaint);halo.setStyle(Paint.Style.STROKE);halo.setStrokeJoin(Paint.Join.ROUND);
  halo.setStrokeWidth(3*u);halo.setColor(host.dark?0xff233549:0xfffcfbfa);
  boolean drawn=false;
  for(int row=top;row<=bottom;row++)for(int col=left;col<=right;col++){
   for(int node:roads.nodeCells[row*roads.gridWidth+col]){
    float x1=x(mx(roads.lon(node))),y1=y(my(roads.lat(node)));
    for(int edge=roads.head[node];edge>=0;edge=roads.next[edge]){
     int target=roads.to[edge],way=roads.way[edge],speed=roads.speed[way]&255;
     int kind=(roads.mask[edge]&3)==0?0:speed<30?1:speed<60?2:3;
     if((dense&&kind==0)||(zoom<13&&kind<2))continue;
     float x2=x(mx(roads.lon(target))),y2=y(my(roads.lat(target)));
     if(Math.max(x1,x2)<0||Math.min(x1,x2)>getWidth()||Math.max(y1,y2)<0||Math.min(y1,y2)>getHeight())continue;
     network[kind].moveTo(x1,y1);network[kind].lineTo(x2,y2);drawn=true;
     if(moving||names.size()>=24||kind<2&&zoom<15)continue;
     String name=roads.names[way];
     if(name.isEmpty()||labelled.contains(name))continue;
     float half=textPaint.measureText(name)/2+6*u;if(half>getWidth()*.30)continue;
     float tx=(x1+x2)/2,ty=(y1+y2)/2;
     if(tx<half||tx>getWidth()-half||ty<16*u||ty>getHeight()-16*u)continue;
     RectF candidate=new RectF(tx-half,ty-12*u,tx+half,ty+12*u);
     boolean overlaps=false;for(RectF r:nameRects)if(RectF.intersects(r,candidate)){overlaps=true;break;}
     if(!overlaps){labelled.add(name);names.add(name);nameRects.add(candidate);}
    }
   }
  }
  pen.setStyle(Paint.Style.STROKE);
  int[] colors=host.dark?new int[]{0xff627981,0xff556a80,0xff8fabc2,0xffffb377}:new int[]{0xff8abbb0,0xffffffff,0xffffeca6,0xfff8be74};
  for(int i=0;i<4;i++){
   float w=u*(i==0?1.2f:i==1?2.3f:i==2?3.5f:5f)*(zoom>=17?2:zoom<14?.6f:1f);
   if(i>0){pen.setColor(host.dark?0xff132c42:0xffbdcbd5);pen.setStrokeWidth(w+1.4f*u);c.drawPath(network[i],pen);}
   pen.setColor(colors[i]);pen.setStrokeWidth(w);c.drawPath(network[i],pen);
  }
  pen.setStyle(Paint.Style.FILL);pen.setAlpha(255);
  for(int i=0;i<names.size();i++){
   RectF r=nameRects.get(i);String s=names.get(i);
   c.drawText(s,r.centerX(),r.centerY()+4*u,halo);c.drawText(s,r.centerX(),r.centerY()+4*u,textPaint);
  }
  return drawn;
 }
 void route(Canvas c,Trace path){
  if(path.line==null||!line.isEmpty()&&!line.equals(path.line))return;
  Path p=new Path();float a=0,b=0;boolean connect=false;
  for(int i=0;i<path.count;i+=2){
   float xx=x(path.xy[i]),yy=y(path.xy[i+1]);
   if(i>0&&Math.max(a,xx)>=0&&Math.min(a,xx)<=getWidth()&&Math.max(b,yy)>=0&&Math.min(b,yy)<=getHeight()){
    if(!connect)p.moveTo(a,b);p.lineTo(xx,yy);connect=true;
   }else connect=false;
   a=xx;b=yy;
  }
  if(p.isEmpty())return;
  int color=host.blue;try{color=Color.parseColor("#"+path.color);}catch(Exception ignored){}
  pen.setStyle(Paint.Style.STROKE);
  if(!line.isEmpty()){
   pen.setColor(host.dark?0xff061322:Color.WHITE);pen.setStrokeWidth(6*u);c.drawPath(p,pen);
  }
  pen.setColor(color);pen.setAlpha(line.isEmpty()?155:255);pen.setStrokeWidth(u*(line.isEmpty()?2:4));c.drawPath(p,pen);pen.setStyle(Paint.Style.FILL);
 }
 void name(Canvas c,Stop s,boolean active){
  float x=px(s),y=py(s);if(x<0||y<0||x>getWidth()||y>getHeight())return;
  String str=android.text.TextUtils.ellipsize(s.name,new android.text.TextPaint(pen),getWidth()*.53f,android.text.TextUtils.TruncateAt.END).toString();
  float w=pen.measureText(str)+16*u,left=Math.max(2*u,Math.min(getWidth()-w-2*u,x-w/2)),top=y>40*u?y-36*u:y+12*u;
  RectF box=new RectF();
  boolean fits=false;
  for(int side=0;side<2;side++){
   float yy=side==0?top:(top<y?y+12*u:y-36*u);
   box.set(left,yy,left+w,yy+24*u);
   if(box.top<3*u||box.bottom>getHeight()-20*u||box.right>getWidth()-68*u&&box.top<127*u)continue;
   boolean clear=true;
   for(RectF r:labels)if(RectF.intersects(r,box)){clear=false;break;}
   if(clear&&!active)for(RectF r:markers)if(RectF.intersects(r,box)){clear=false;break;}
   if(clear){fits=true;top=yy;break;}
  }
  if(!fits)return;
  pen.setColor(active?0xff103450:host.card);c.drawRoundRect(box,9*u,9*u,pen);pen.setColor(active?Color.WHITE:host.ink);c.drawText(str,left+8*u,top+16*u,pen);
  box.inset(-5*u,-6*u);labels.add(box);
 }
 protected void onDraw(Canvas c){
  c.drawColor(host.dark?0xff243443:0xffe6edf2);streets(c);
  if(host.p==0||!line.isEmpty())for(Trace t:net.traces.values())route(c,t);
  markers.clear();
  for(Stop s:stops){
   float x=px(s),y=py(s);if(x<0||y<0||x>getWidth()||y>getHeight())continue;
   markers.add(new RectF(x-7*u,y-7*u,x+7*u,y+7*u));
   float r=(zoom>=14?5:zoom>=12?3.5f:2)*u;
   pen.setColor(0xff103450);c.drawCircle(x,y,r+u,pen);pen.setColor(Color.WHITE);c.drawCircle(x,y,r*.76f,pen);
  }
  labels.clear();
  if(selected!=null&&stops.contains(selected)){float x=px(selected),y=py(selected);pen.setColor(Color.WHITE);c.drawCircle(x,y,10*u,pen);pen.setColor(0xfff56b24);c.drawCircle(x,y,8*u,pen);name(c,selected,true);}
  if(zoom>=12||!line.isEmpty())for(Stop s:stops)if(s!=selected&&labels.size()<(zoom<13?6:11))name(c,s,false);
 }
}

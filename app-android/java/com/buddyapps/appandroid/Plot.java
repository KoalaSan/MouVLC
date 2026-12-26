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
 boolean moving;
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
  double old=world();zoom=Math.max(8,Math.min(18,n));
  cx+=(fx-getWidth()/2)*(1/old-1/world());cy+=(fy-getHeight()/2)*(1/old-1/world());
  invalidate();
 }
 Plot(MainActivity a,Stop initial,Consumer<Stop> select){
  super(a);host=a;net=a.net;u=getResources().getDisplayMetrics().density;stops=net==null?Collections.emptyList():net.stops.values();selected=initial;
  if(initial!=null){cx=mx(initial.lon);cy=my(initial.lat);zoom=13;}
  pen.setTypeface(Typeface.create("sans-serif-medium",0));pen.setTextSize(12*u);pen.setStrokeJoin(Paint.Join.ROUND);pen.setStrokeCap(Paint.Cap.ROUND);
  if(a.dark)base.setColorFilter(new ColorMatrixColorFilter(new float[]{-.36f,-.41f,-.08f,0,233,-.19f,-.55f,-.08f,0,241,-.17f,-.37f,-.24f,0,246,0,0,0,1,0}));
  else base.setAlpha(208);
  scale=new ScaleGestureDetector(a,new ScaleGestureDetector.SimpleOnScaleGestureListener(){
   public boolean onScale(ScaleGestureDetector d){change(zoom+Math.log(d.getScaleFactor())/Math.log(2),d.getFocusX(),d.getFocusY());return true;}});
  drag=new GestureDetector(a,new GestureDetector.SimpleOnGestureListener(){
   public boolean onDown(MotionEvent e){return true;} public void onLongPress(MotionEvent e){hold(e.getX(),e.getY());}
   public boolean onScroll(MotionEvent a,MotionEvent b,float dx,float dy){if(!scale.isInProgress()){cx+=dx/world();cy+=dy/world();invalidate();}return true;}
   public boolean onDoubleTap(MotionEvent e){change(zoom+1,e.getX(),e.getY());return true;}
   public boolean onSingleTapConfirmed(MotionEvent e){Stop match=null;double best=24*u;for(Stop s:stops){double d=Math.hypot(px(s)-e.getX(),py(s)-e.getY());if(d<best){best=d;match=s;}}if(match!=null){selected=match;invalidate();select.accept(match);}return true;}
  });
 }
 void hold(float x,float y){}
 public boolean onTouchEvent(MotionEvent e){getParent().requestDisallowInterceptTouchEvent(true);moving=true;removeCallbacks(settle);postDelayed(settle,180);scale.onTouchEvent(e);drag.onTouchEvent(e);return true;}
 protected void onDetachedFromWindow(){visible=Collections.emptySet();super.onDetachedFromWindow();}
 void request(String key){
  if(!pending.add(key))return;
  File dir=new File(host.getCacheDir(),"streets");
  pool.execute(()->{
   boolean error=false;
   try{
    if(!visible.contains(key))return;
    synchronized(Plot.class){if(HttpResponseCache.getInstalled()==null)HttpResponseCache.install(dir,48L*1024*1024);}
    String[] parts=key.split("/");
    HttpURLConnection h=(HttpURLConnection)new URL("https://tile.openstreetmap.org/"+parts[0]+"/"+parts[1]+"/"+parts[2]+".png").openConnection();
    h.setRequestProperty("User-Agent","MouVLC/2.0 (Android; com.buddyapps.appandroid; Valencia transit map)");
    h.setConnectTimeout(6000);h.setReadTimeout(8000);
    try(InputStream in=h.getInputStream()){Bitmap b=BitmapFactory.decodeStream(in);if(b==null)throw new IOException();tiles.put(key,b);}finally{h.disconnect();}
   }catch(Exception e){error=true;}
   finally{boolean fail=error;post(()->{pending.remove(key);if(fail)failed.add(key);invalidate();});}
  });
 }
 void streets(Canvas c){
  int z=(int)Math.round(zoom),n=1<<z;double w=world();
  Set<String> keys=new LinkedHashSet<>();boolean offline=false;int loaded=0;
  for(int i=(int)((cx-getWidth()/2/w)*n);i<=Math.floor((cx+getWidth()/2/w)*n);i++)
   for(int j=(int)((cy-getHeight()/2/w)*n);j<=Math.floor((cy+getHeight()/2/w)*n);j++){
    if(i<0||j<0||i>=n||j>=n)continue;
    String key=z+"/"+i+"/"+j;keys.add(key);Bitmap b=tiles.get(key);
    if(b!=null){loaded++;c.drawBitmap(b,null,new RectF(x(i/(double)n),y(j/(double)n),x((i+1.)/n)+1,y((j+1.)/n)+1),base);}
    else if(failed.contains(key))offline=true;
   }
  visible=keys;if(!moving)for(String k:keys)if(tiles.get(k)==null&&!failed.contains(k))request(k);
  boolean localFallback=false,localDrawn=false;
  if(!moving&&!keys.isEmpty()&&loaded*2<keys.size()&&Guide.roads!=null){localFallback=true;localDrawn=drawOfflineRoads(c,Guide.roads);}
  if(localFallback||offline){
   pen.setColor(host.ink);
   c.drawText(localFallback?(localDrawn?"Callejero local · cobertura parcial":"Mapa offline · acerca el zoom (cobertura València)"):"Mapa offline · cobertura parcial",12*u,22*u,pen);
  }
 }
 double latitude(double mercatorY){return Math.toDegrees(Math.atan(Math.sinh(Math.PI*(1-2*mercatorY))));}
 boolean drawOfflineRoads(Canvas c,Roads roads){
  double west=(cx-getWidth()/2/world())*360-180,east=(cx+getWidth()/2/world())*360-180;
  int left=Math.max(0,(int)Math.floor((west*1e7-roads.gridMinX)/Roads.GRID_STEP)-1);
  int right=Math.min(roads.gridWidth-1,(int)Math.floor((east*1e7-roads.gridMinX)/Roads.GRID_STEP)+1);
  double north=latitude(cy-getHeight()/2/world()),south=latitude(cy+getHeight()/2/world());
  int northCell=(int)Math.floor((north*1e7-roads.gridMinY)/Roads.GRID_STEP);
  int southCell=(int)Math.floor((south*1e7-roads.gridMinY)/Roads.GRID_STEP);
  int top=Math.max(0,Math.min(roads.gridHeight-1,Math.min(northCell,southCell)-1));
  int bottom=Math.max(0,Math.min(roads.gridHeight-1,Math.max(northCell,southCell)+1));
  if(zoom<15)return false;
  long selectedNodes=0;
  for(int row=top;row<=bottom;row++)for(int col=left;col<=right;col++)selectedNodes+=roads.nodeCells[row*roads.gridWidth+col].length;
  if(selectedNodes==0||selectedNodes>60000)return false;
  c.save();c.clipRect(0,0,getWidth(),getHeight());
  Set<Integer> namedWays=new HashSet<>();int nameCount=0;
  for(int row=top;row<=bottom;row++)for(int col=left;col<=right;col++){
   int[] nodes=roads.nodeCells[row*roads.gridWidth+col];
   for(int node:nodes){
    float x1=x(mx(roads.lon(node))),y1=y(my(roads.lat(node)));
    if(x1< -120*u||x1>getWidth()+120*u||y1< -120*u||y1>getHeight()+120*u)continue;
    for(int edge=roads.head[node];edge>=0;edge=roads.next[edge]){
     int target=roads.to[edge],way=roads.way[edge];
     float x2=x(mx(roads.lon(target))),y2=y(my(roads.lat(target)));
     if(Math.max(x1,x2)<0||Math.min(x1,x2)>getWidth()||Math.max(y1,y2)<0||Math.min(y1,y2)>getHeight())continue;
     boolean major=(roads.speed[way]&255)>=34;
     pen.setColor(host.dark?(major?0xff8598a6:0xff526571):(major?0xff8b9aa4:0xffb3bec5));
     pen.setAlpha(major?220:180);pen.setStrokeWidth(u*(major?2.4f:1.1f));pen.setStyle(Paint.Style.STROKE);
     c.drawLine(x1,y1,x2,y2,pen);
     if(nameCount<18&&zoom>=15&&!roads.names[way].isEmpty()&&namedWays.add(way)&&(major||zoom>=16)){
      String name=android.text.TextUtils.ellipsize(roads.names[way],new android.text.TextPaint(pen),80*u,android.text.TextUtils.TruncateAt.END).toString();
      float tx=(x1+x2)/2,ty=(y1+y2)/2;
      if(tx>8*u&&tx<getWidth()-100*u&&ty>22*u&&ty<getHeight()-24*u){
       pen.setStyle(Paint.Style.FILL);pen.setAlpha(210);pen.setColor(host.dark?0xff263642:0xfff5f7f8);
       float tw=pen.measureText(name);c.drawRoundRect(tx-tw/2-3*u,ty-10*u,tx+tw/2+3*u,ty+3*u,3*u,3*u,pen);
       pen.setAlpha(255);pen.setColor(host.dark?0xffe0e8ed:0xff41515b);pen.setTextSize(9*u);c.drawText(name,tx-tw/2,ty,pen);nameCount++;pen.setTextSize(12*u);
      }
     }
    }
   }
  }
  pen.setStyle(Paint.Style.FILL);pen.setAlpha(255);c.restore();return true;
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

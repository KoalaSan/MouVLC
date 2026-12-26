package com.buddyapps.appandroid;
import java.io.*;
import java.util.*;
import static com.buddyapps.appandroid.Network.norm;

final class Roads {
 static final int CAR=1,MOTO=2,BIKE=4,WALK=8;
 static final int GRID_STEP=25000;
 static class Place {
  final double lat,lon;final String name;
  Place(double lat,double lon,String name){this.lat=lat;this.lon=lon;this.name=name;}
  public String toString(){return name;}
 }
 static double distance(double y,double x,double b,double a){return Math.hypot((y-b)*111100,(x-a)*85900);}
 static String meters(double m){return m>=1000?String.format(Locale.FRANCE,"%.1f km",m/1000):Math.round(m)+" m";}
 final int[] y,x,head,to,next,way;
 final byte[] mask,limit,speed,flags,available;
 final int gridMinY,gridMinX,gridHeight,gridWidth;
 final int[][] nodeCells;
 final String[] names,keys;
 final Place[] places;
 final Map<Integer,List<int[]>> rules=new HashMap<>();
 static String str(DataInputStream d)throws IOException{byte[] b=new byte[d.readUnsignedShort()];d.readFully(b);return new String(b,"UTF-8");}
 Roads(InputStream src)throws IOException{
  try(DataInputStream d=new DataInputStream(new BufferedInputStream(src,131072))){
   int n=d.readInt(),w=d.readInt(),e=d.readInt(),t=d.readInt(),p=d.readInt();
   y=new int[n];x=new int[n];head=new int[n];available=new byte[n];Arrays.fill(head,-1);
   int minY=Integer.MAX_VALUE,minX=Integer.MAX_VALUE,maxY=Integer.MIN_VALUE,maxX=Integer.MIN_VALUE;
   for(int i=0;i<n;i++){y[i]=d.readInt();x[i]=d.readInt();minY=Math.min(minY,y[i]);minX=Math.min(minX,x[i]);maxY=Math.max(maxY,y[i]);maxX=Math.max(maxX,x[i]);}
   gridMinY=minY;gridMinX=minX;gridHeight=(maxY-minY)/GRID_STEP+1;gridWidth=(maxX-minX)/GRID_STEP+1;
   int[] counts=new int[gridHeight*gridWidth];
   for(int i=0;i<n;i++)counts[(y[i]-gridMinY)/GRID_STEP*gridWidth+(x[i]-gridMinX)/GRID_STEP]++;
   nodeCells=new int[counts.length][];
   for(int i=0;i<counts.length;i++)nodeCells[i]=new int[counts[i]];
   Arrays.fill(counts,0);
   for(int i=0;i<n;i++){int cell=(y[i]-gridMinY)/GRID_STEP*gridWidth+(x[i]-gridMinX)/GRID_STEP;nodeCells[cell][counts[cell]++]=i;}
   names=new String[w];limit=new byte[w];speed=new byte[w];flags=new byte[w];
   for(int i=0;i<w;i++){names[i]=str(d);limit[i]=d.readByte();speed[i]=d.readByte();flags[i]=d.readByte();}
   to=new int[e];next=new int[e];way=new int[e];mask=new byte[e];
   for(int i=0;i<e;i++){int u=d.readInt();to[i]=d.readInt();way[i]=d.readInt();mask[i]=d.readByte();available[u]|=mask[i];available[to[i]]|=mask[i]<<4;next[i]=head[u];head[u]=i;}
   for(int i=0;i<t;i++){int a=d.readInt(),b=d.readInt();rules.computeIfAbsent(b,k->new ArrayList<>()).add(new int[]{a,d.readInt(),d.readByte(),d.readByte()});}
   places=new Place[p];keys=new String[p];
   for(int i=0;i<p;i++){places[i]=new Place(d.readInt()/1e7,d.readInt()/1e7,str(d));keys[i]=norm(places[i].name+" "+str(d));}
  }
 }
 List<Place> search(String q,double lat,double lon){
  String key=norm(q).replace("gasolinera","fuel").replace("farmacia","pharmacy").replace("aparcamiento","parking").replace("restaurante","restaurant").replace("cargador","charging_station").replace("carrer ","calle ");
  String[] words=key.split(" +");ArrayList<Integer> ids=new ArrayList<>();
  outer:for(int i=0;i<keys.length;i++){for(String s:words)if(!keys[i].contains(s))continue outer;ids.add(i);}
  ids.sort(Comparator.comparingDouble(i->distance(lat,lon,places[i].lat,places[i].lon)+(keys[i].startsWith(key)?0:2500)));
  List<Place> result=new ArrayList<>();Set<String> seen=new HashSet<>();
  for(int i:ids){Place p=places[i];if(seen.add(p.name+Math.round(p.lat*500)+":"+Math.round(p.lon*500)))result.add(p);if(result.size()==40)break;}
  return result;
 }
 double lat(int i){return y[i]/1e7;} double lon(int i){return x[i]/1e7;}
 int near(Place p,int mode){
  int best=-1;double min=180*180;
  for(int i=0;i<x.length;i++)if((available[i]&mode)!=0){
   double dy=(lat(i)-p.lat)*111100;if(Math.abs(dy)>180)continue;
   double dx=(lon(i)-p.lon)*85900,dd=dx*dx+dy*dy;if(dd<min){min=dd;best=i;}
  }return best;
 }
 boolean legal(int node,int prev,int w,int mode){
  List<int[]> a=rules.get(node);if(a==null)return true;
  for(int[] r:a)if((r[3]&mode)!=0&&r[0]==prev&&((r[1]==w)!=(r[2]==1)))return false;return true;
 }
 static class Item implements Comparable<Item>{
  int e;double cost,rank;Item(int e,double cost,double h){this.e=e;this.cost=cost;rank=cost+h;}
  public int compareTo(Item o){return Double.compare(rank,o.rank);}
 }
 static class Route {
  double[] lat,lon,dist;int[] limits;String[] instructions;int seconds,mode;
  int last(){return lat.length-1;}
  String summary(){int m=Math.max(1,(seconds+30)/60);return (m>=60?m/60+" h ":"")+m%60+" min   ·   "+meters(dist[last()]);}
 }
 double length(int a,int b){return distance(lat(a),lon(a),lat(b),lon(b));}
 int kmh(int mode,int w){return mode==8?5:mode==4?((flags[w]&8)!=0?18:14):speed[w];}
 Route route(Place start,Place end,int mode,int avoid,boolean shortest){
  int a=near(start,mode),b=near(end,mode<<4);
  if(a<0||b<0||a==b)return null;
  float[] best=new float[to.length];Arrays.fill(best,Float.POSITIVE_INFINITY);
  int[] prev=new int[to.length];PriorityQueue<Item> queue=new PriorityQueue<>();queue.add(new Item(-1,0,0));
  while(!queue.isEmpty()){
   if(Thread.currentThread().isInterrupted())return null;
   Item item=queue.poll();int e=item.e,u=e<0?a:to[e];if(e>=0&&item.cost>best[e])continue;
   if(u==b)return build(a,e,prev,mode);
   for(int j=head[u];j>=0;j=next[j]){
    int w=way[j],v=to[j];if((mask[j]&mode)==0||(flags[w]&avoid)!=0)continue;
    if(e>=0&&(!legal(u,way[e],w,mode)||prev[e]>=0&&to[prev[e]]==v))continue;
    float cost=(float)(item.cost+Math.max(.1,length(u,v))*(shortest?1:3.6/kmh(mode,w)));
    if(cost>=best[j])continue;
    best[j]=cost;prev[j]=e;queue.add(new Item(j,cost,length(v,b)*(shortest?1:3.6/(mode==8?5:mode==4?18:90))));
   }
  }return null;
 }
 Route build(int a,int e,int[] prev,int mode){
  int n=1;for(int f=e;f>=0;f=prev[f])n++;
  int[] nodes=new int[n],ws=new int[n];nodes[0]=a;
  for(int i=n-1;i>0;i--){nodes[i]=to[e];ws[i-1]=way[e];e=prev[e];}
  Route r=new Route();r.mode=mode;r.lat=new double[n];r.lon=new double[n];r.dist=new double[n];r.limits=new int[n];r.instructions=new String[n];
  double secs=0,heading=0;
  for(int i=0;i<n;i++){
   int u=nodes[i];r.lat[i]=lat(u);r.lon[i]=lon(u);
   if(i==n-1){r.instructions[i]="Fin de la ruta";break;}
   int v=nodes[i+1],w=ws[i];double m=length(u,v);r.dist[i+1]=r.dist[i]+m;secs+=m*3.6/kmh(mode,w);
   if(mode<=2)r.limits[i]=limit[w]&255;
   double h=Math.atan2((lon(v)-lon(u))*.773,lat(v)-lat(u))*180/Math.PI;
   double angle=(h-heading+540)%360-180;heading=h;
   String turn=null;
   if(i==0)turn="Comienza";
   else if((flags[w]&16)!=0&&(flags[ws[i-1]]&16)==0)turn="Entra en la rotonda";
   else if((flags[w]&16)==0&&(flags[ws[i-1]]&16)!=0)turn="Sal de la rotonda";
   else if((flags[w]&16)==0&&Math.abs(angle)>38&&(head[u]>=0&&next[head[u]]>=0||ws[i-1]!=w))turn=angle>0?"Gira a la derecha":"Gira a la izquierda";
   else if(!names[w].isEmpty()&&!names[w].equals(names[ws[i-1]])&&(flags[w]&16)==0)turn="Continúa";
   if(turn!=null)r.instructions[i]=turn+(names[w].isEmpty()?"":" · "+names[w]);
  }r.seconds=(int)secs;return r;
 }
 static class Tracker {
  int index,misses;double progress,offset;long tick;
  boolean update(Route r,double lat,double lon,float accuracy,long now){
   if(accuracy>35||accuracy<=0||now<=tick)return false;
   double min=Double.MAX_VALUE,at=0;int chosen=0;
   for(int i=Math.max(0,index-4);i<r.last();i++){
    if(tick>0&&r.dist[i]>progress+Math.max(120,(now-tick)*.055))break;
    double x=(r.lon[i]-lon)*85900,y=(r.lat[i]-lat)*111100,dx=(r.lon[i+1]-r.lon[i])*85900,dy=(r.lat[i+1]-r.lat[i])*111100;
    double t=Math.min(1,Math.max(0,-(x*dx+y*dy)/Math.max(.001,dx*dx+dy*dy))),d=Math.hypot(x+t*dx,y+t*dy);
    if(d<min){min=d;chosen=i;at=r.dist[i]+t*(r.dist[i+1]-r.dist[i]);}
   }
   offset=min;if(min>Math.max(24,accuracy*1.35)){misses++;return false;}
   misses=0;tick=now;index=chosen;progress=at;return true;
  }
  int maneuver(Route r){int i=index+1;while(i<r.last()&&(r.instructions[i]==null||r.dist[i]<progress+3))i++;return i;}
 }
}

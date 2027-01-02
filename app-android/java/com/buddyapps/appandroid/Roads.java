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
 static double eastScale(double latitude){return 111195*Math.cos(Math.toRadians(latitude));}
 static double distance(double y,double x,double b,double a){
  double dy=Math.toRadians(y-b),dx=Math.toRadians(x-a);
  if(Math.abs(dx)<.02&&Math.abs(dy)<.02)return Math.hypot((y-b)*111195,(x-a)*eastScale((y+b)*.5));
  double l=Math.sin(dy/2),r=Math.sin(dx/2);
  return 12742000*Math.asin(Math.sqrt(Math.min(1,l*l+r*r*Math.cos(Math.toRadians(y))*Math.cos(Math.toRadians(b)))));
 }
 static String meters(double m){return m>=1000?String.format(Locale.FRANCE,"%.1f km",m/1000):Math.round(m)+" m";}
 final int[] y,x,head,to,next,way;
 final byte[] mask,limit,speed,flags,available;
 final int gridMinY,gridMinX,gridHeight,gridWidth;
 final int[][] nodeCells;
 final String[] names,keys;
 final Place[] places;
 final Map<Integer,List<int[]>> rules=new HashMap<>();
 static String str(DataInputStream d)throws IOException{byte[] b=new byte[d.readUnsignedShort()];d.readFully(b);return new String(b,"UTF-8");}
 final Area area;
 Roads(InputStream src)throws IOException{this(src,null);}
 Roads(InputStream src,Area area)throws IOException{
  this.area=area;
  try(DataInputStream d=new DataInputStream(new BufferedInputStream(src,131072))){
   int n=d.readInt(),w=d.readInt(),e=d.readInt(),t=d.readInt(),p=d.readInt();
   if(n<2||n>500000||w<1||w>240000||e<1||e>1700000||t<0||t>200000||p<0||p>200000)throw new IOException("Contadores de red no válidos");
   if(area!=null&&(n!=area.nodes||w!=area.ways||p!=area.places||n>135000||w>65000||e>380000||p>75000))throw new IOException("Índice de zona no válido");
   y=new int[n];x=new int[n];head=new int[n];available=new byte[n];Arrays.fill(head,-1);
   int minY=Integer.MAX_VALUE,minX=Integer.MAX_VALUE,maxY=Integer.MIN_VALUE,maxX=Integer.MIN_VALUE;
   for(int i=0;i<n;i++){y[i]=d.readInt();x[i]=d.readInt();minY=Math.min(minY,y[i]);minX=Math.min(minX,x[i]);maxY=Math.max(maxY,y[i]);maxX=Math.max(maxX,x[i]);}
   if((long)maxY-minY>10000000||(long)maxX-minX>15000000||minY< -850000000||maxY>850000000||minX< -1800000000||maxX>1800000000)throw new IOException("Extensión no válida");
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
   for(int i=0;i<p;i++){places[i]=new Place(d.readInt()/1e7,d.readInt()/1e7,str(d));keys[i]=norm(places[i].name+" "+str(d)).replace("avenida ","avinguda ").replace("carrer ","calle ");}
   if(d.read()!=-1)throw new IOException("Datos sobrantes");
  }
 }
 final List<String[]> doors=new ArrayList<>();
 void loadDoors(InputStream stream)throws IOException{
  try(BufferedReader reader=new BufferedReader(new InputStreamReader(stream,"UTF-8"))){
   String line;
   while((line=reader.readLine())!=null){
    String[] row=line.split("\t",3);
    if(row.length!=3)continue;
    String street=row[1].replaceFirst("^Cl ","Calle ").replaceFirst("^Av ","Avenida ").replaceFirst("^Pz ","Plaza ");
    doors.add(new String[]{row[0],street,row[2],norm(street),norm(row[0])});
   }
  }
 }
 static final java.util.regex.Pattern ADDRESS=java.util.regex.Pattern.compile("^(.+?) +(?:n[º°.]? *)?([0-9]{1,5}[a-z]?)(?: +(.+))?$");
 static boolean matchesAddress(String query,int number,String town){
  java.util.regex.Matcher m=ADDRESS.matcher(norm(query).replaceAll("[,. /]+"," ").trim());
  if(!m.matches())return true;
  return String.valueOf(number).equals(m.group(2))&&(m.group(3)==null||norm(town).startsWith(m.group(3)));
 }
 List<Place> portals(String query,double lat,double lon){
  List<Place> results=new ArrayList<>();
  java.util.regex.Matcher match=ADDRESS.matcher(norm(query).replaceAll("[,. /]+"," ").trim());
  if(!match.matches())return results;
  String street=match.group(1).replaceFirst("^(calle|c|cl|carrer|av|avenida|avinguda|plaza|placa) +","").replaceFirst("^(de la|de|del) +","");
  if(street.length()<2)return results;
  String town=match.group(3)==null?"":match.group(3).replace("burjasot","burjassot");
  String number=match.group(2);
  for(String[] row:doors){
   if(!row[4].startsWith(town)||!row[3].contains(street))continue;
   for(String item:row[2].split(",")){
    String[] fields=item.split(":");
    if(fields.length!=3||!number.equalsIgnoreCase(fields[0]))continue;
    results.add(new Place(Integer.parseInt(fields[1])/1e6,Integer.parseInt(fields[2])/1e6,row[1]+", "+fields[0]+" · "+row[0]));
   }
  }
  results.sort(Comparator.comparingDouble(p->distance(lat,lon,p.lat,p.lon)));
  return results;
 }
 static String streetOnly(String query){
  return query.replaceFirst("(?iu)[, ]+ *(?:n[º°.]? *)?[0-9]{1,5}[a-z]?$","").trim();
 }
 static String approximateStreet(String query){
  String cleaned=query.replaceAll("[,. /]+"," ").trim();
  java.util.regex.Matcher m=ADDRESS.matcher(cleaned.toLowerCase(java.util.Locale.ROOT));
  // Match a street followed by house number and municipality. Do not invent a portal.
  return m.matches()&&m.group(3)!=null?cleaned.substring(0,m.end(1)).trim():streetOnly(query);
 }
 List<Place> search(String q,double lat,double lon){
  String key=norm(q).replaceAll("[,./]+"," ").replaceFirst("^(avda|av|avenida) +","avinguda ").replaceFirst("^c +","calle ").trim().replace("gasolinera","fuel").replace("farmacia","pharmacy").replace("aparcamiento","parking").replace("restaurante","restaurant").replace("cargador","charging_station").replace("carrer ","calle ");
  if(key.isEmpty())return Collections.emptyList();
  String[] words=key.split(" +");ArrayList<Integer> ids=new ArrayList<>();
  outer:for(int i=0;i<keys.length;i++){for(String s:words)if(!keys[i].contains(s))continue outer;ids.add(i);}
  ids.sort(Comparator.comparingDouble(i->distance(lat,lon,places[i].lat,places[i].lon)+(keys[i].startsWith(key)?0:2500)));
  List<Place> result=new ArrayList<>();Set<String> seen=new HashSet<>();
  for(int i:ids){Place p=places[i];if(seen.add(p.name+Math.round(p.lat*500)+":"+Math.round(p.lon*500)))result.add(p);if(result.size()==40)break;}
  return result;
 }
 double lat(int i){return y[i]/1e7;} double lon(int i){return x[i]/1e7;}
 boolean inRegion(Place p){
  if(area!=null)return area.contains(p);
  double dx=p.lon*1e7-gridMinX,dy=p.lat*1e7-gridMinY;
  return dx>=0&&dy>=0&&dx<gridWidth*GRID_STEP&&dy<gridHeight*GRID_STEP;
 }
 int near(Place p,int mode){
  double scale=eastScale(p.lat);if(!(scale>0))return -1;
  int best=-1;double min=180*180;
  int cy=(int)Math.floor((p.lat*1e7-gridMinY)/GRID_STEP),cx=(int)Math.floor((p.lon*1e7-gridMinX)/GRID_STEP);
  int rx=(int)Math.ceil(180/scale*1e7/GRID_STEP);
  for(int row=Math.max(0,cy-1);row<=Math.min(gridHeight-1,cy+1);row++)
   for(int col=Math.max(0,cx-rx);col<=Math.min(gridWidth-1,cx+rx);col++)
    for(int i:nodeCells[row*gridWidth+col])if((available[i]&mode)!=0){
     double dy=(lat(i)-p.lat)*111195,dx=(lon(i)-p.lon)*scale,dd=dx*dx+dy*dy;
     if(dd<min){min=dd;best=i;}
    }
  return best;
 }
 boolean legal(int node,int prev,int w,int mode){
  List<int[]> a=rules.get(node);if(a==null)return true;
  for(int[] r:a)if((r[3]&mode)!=0&&r[0]==prev&&((r[1]==w)!=(r[2]==1)))return false;return true;
 }
 static class Item implements Comparable<Item>{
  int e;double cost,rank;Item(int e,double cost,double h){this.e=e;this.cost=cost;rank=cost+h;}
  public int compareTo(Item o){return Double.compare(rank,o.rank);}
 }
 static class Route { boolean online;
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
   double h=Math.atan2((lon(v)-lon(u))*Math.cos(Math.toRadians(lat(u))),lat(v)-lat(u))*180/Math.PI;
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
   if(!(accuracy>0&&accuracy<=35)||!Double.isFinite(lat)||!Double.isFinite(lon)||now<=tick)return false;
   double min=Double.MAX_VALUE,at=0,scale=eastScale(lat);int chosen=0;
   for(int i=Math.max(0,index-4);i<r.last();i++){
    if(tick>0&&r.dist[i]>progress+Math.max(120,(now-tick)*.055))break;
    double x=(r.lon[i]-lon)*scale,y=(r.lat[i]-lat)*111195,dx=(r.lon[i+1]-r.lon[i])*scale,dy=(r.lat[i+1]-r.lat[i])*111195;
    double t=Math.min(1,Math.max(0,-(x*dx+y*dy)/Math.max(.001,dx*dx+dy*dy))),d=Math.hypot(x+t*dx,y+t*dy);
    if(d<min){min=d;chosen=i;at=r.dist[i]+t*(r.dist[i+1]-r.dist[i]);}
   }
   offset=min;if(min>Math.max(24,accuracy*1.35)){misses++;return false;}
   misses=0;tick=now;index=chosen;progress=at;return true;
  }
  int maneuver(Route r){int i=index+1;while(i<r.last()&&(r.instructions[i]==null||r.dist[i]<progress+3))i++;return i;}
 }
}

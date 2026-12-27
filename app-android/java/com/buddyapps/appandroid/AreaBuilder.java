package com.buddyapps.appandroid;
import java.io.*;
import java.util.*;
import javax.xml.parsers.SAXParserFactory;
import org.xml.sax.*;
import org.xml.sax.helpers.DefaultHandler;
import static com.buddyapps.appandroid.Roads.*;

/** Streaming compiler for small, bounded OSM neighborhood extracts. */
final class AreaBuilder extends DefaultHandler {
 final Area area;
 static final int ALL=CAR|MOTO|BIKE|WALK;
 static class Point{
  int y,x,index=-1,mask=ALL;
  Point(double lat,double lon){y=(int)Math.round(lat*1e7);x=(int)Math.round(lon*1e7);}
 }
 static class Street{
  String name;int speed,limit,flags;
 }
 static class Label{
  Point point;String name,key;
  Label(Point point,String name,String key){this.point=point;this.name=name;this.key=key;}
 }
 final Map<Long,Point> nodes=new HashMap<>();
 final Map<Long,Integer> ways=new HashMap<>();
 final List<Point> points=new ArrayList<>();
 final List<Street> streets=new ArrayList<>();
 final List<Label> places=new ArrayList<>();
 final Set<String> seen=new HashSet<>();
 final List<int[]> edges=new ArrayList<>(),turns=new ArrayList<>();
 final Map<String,String> tags=new HashMap<>();
 final List<Long> refs=new ArrayList<>();
 Point point;
 long id,from,to,via;
 int level,total;
 boolean complete;
 private AreaBuilder(Area a){area=a;}
 static AreaBuilder parse(File file,Area a)throws Exception{
  // Reject declarations before untrusted XML reaches a parser, including on old Android versions.
  try(InputStream in=new BufferedInputStream(new FileInputStream(file))){
   int last=-1;
   for(int c;(c=in.read())!=-1;last=c){
    if(c==0||last=='<'&&c=='!')throw new IOException("Respuesta XML no válida");
   }
  }
  Area.check();
  AreaBuilder b=new AreaBuilder(a);
  SAXParserFactory factory=SAXParserFactory.newInstance();factory.setNamespaceAware(false);
  try(InputStream in=new BufferedInputStream(new FileInputStream(file))){
   InputSource src=new InputSource(in);src.setEncoding("UTF-8");
   factory.newSAXParser().parse(src,b);
  }
  if(!b.complete||b.edges.size()<2||b.streets.isEmpty())throw new IOException("No se encontraron vías utilizables. Cambia el centro de la zona.");
  b.nodes.clear();b.ways.clear();b.seen.clear();
  return b;
 }
 public InputSource resolveEntity(String pub,String sys)throws SAXException{throw new SAXException("entity");}
 static long number(Attributes a,String field){return Long.parseLong(a.getValue(field));}
 public void startElement(String uri,String local,String q,Attributes a)throws SAXException{
  if(++level>4||(++total%1000==0&&Thread.currentThread().isInterrupted()))throw new SAXException("cancelled");
  if(q.equals("remark")||level==1&&!q.equals("osm"))throw new SAXException("Incomplete data");
  if(q.equals("meta")){String stamp=a.getValue("osm_base");if(stamp!=null&&stamp.length()<=32)area.sourceDate=stamp;}
  if(level==2&&(q.equals("node")||q.equals("way")||q.equals("relation"))){
   tags.clear();refs.clear();id=number(a,"id");point=null;from=to=via=0;
   if(q.equals("node")){
    double y=Double.parseDouble(a.getValue("lat")),x=Double.parseDouble(a.getValue("lon"));
    if(area.contains(y,x)){
     point=new Point(y,x);nodes.put(id,point);
     if(nodes.size()>135000)throw new SAXException("area");
    }
   }
  }else if(level==3){
   if(q.equals("tag")){
    String k=a.getValue("k"),v=a.getValue("v");
    if(k!=null&&v!=null&&k.length()<96&&v.length()<600&&tags.size()<120)tags.put(k,v);
   }else if(q.equals("nd")){
    if(refs.size()>30000)throw new SAXException("way");refs.add(number(a,"ref"));
   }else if(q.equals("member")){
    String role=a.getValue("role"),kind=a.getValue("type");
    if("from".equals(role)&&"way".equals(kind))from=number(a,"ref");
    if("to".equals(role)&&"way".equals(kind))to=number(a,"ref");
    if("via".equals(role)&&"node".equals(kind))via=number(a,"ref");
   }
  }
 }
 public void endElement(String uri,String local,String q)throws SAXException{
  if(level==2){
   if(q.equals("node")&&point!=null)node();
   else if(q.equals("way"))way();
   else if(q.equals("relation"))restriction();
   if(edges.size()>380000||streets.size()>65000||places.size()>75000)throw new SAXException("area");
  }
  if(level==1&&q.equals("osm"))complete=true;
  level--;
 }
 String t(String key){return tags.getOrDefault(key,"");}
 String first(String... keys){for(String k:keys)if(!t(k).isEmpty())return t(k);return "";}
 static boolean yes(String s){return s.equals("yes")||s.equals("true")||s.equals("1");}
 static boolean allow(String value,boolean base){
  return value.isEmpty()?base:yes(value)||value.equals("designated")||value.equals("public")||value.equals("permissive")||value.equals("official");
 }
 int access(int base){
  String a=t("access"),v=first("vehicle","access"),motor=first("motor_vehicle","vehicle","access");
  return (allow(t("motorcar").isEmpty()?motor:t("motorcar"),(base&CAR)!=0)?CAR:0)
     |(allow(t("motorcycle").isEmpty()?motor:t("motorcycle"),(base&MOTO)!=0)?MOTO:0)
     |(allow(t("bicycle").isEmpty()?v:t("bicycle"),(base&BIKE)!=0)?BIKE:0)
     |(allow(t("foot").isEmpty()?a:t("foot"),(base&WALK)!=0)?WALK:0);
 }
 void node(){
  String barrier=t("barrier");
  if(!barrier.isEmpty()){
   int mask=barrier.equals("toll_booth")||barrier.equals("border_control")||barrier.equals("cattle_grid")||barrier.equals("entrance")?ALL:BIKE|WALK;
   if(barrier.equals("wall")||barrier.equals("fence")||barrier.equals("block"))mask=0;
   point.mask=access(mask);
  }
  String key=first("amenity","shop","tourism","public_transport","place","highway"),name=t("name");
  if(!name.isEmpty()&&!key.isEmpty())places.add(new Label(point,name,key+" "+t("name:es")));
  if(!t("addr:street").isEmpty()&&!t("addr:housenumber").isEmpty())
   places.add(new Label(point,t("addr:street")+" "+t("addr:housenumber"),t("addr:city")+" portal"));
 }
 int index(Point p){
  if(p.index<0){p.index=points.size();points.add(p);}
  return p.index;
 }
 int direction(String key,int bit,int mask,String defaultOne){
  String one=t(key);if(one.isEmpty())one=defaultOne;
  if(yes(one))mask&=~(bit<<4);if(one.equals("-1"))mask&=~bit;return mask;
 }
 void way(){
  String h=t("highway");if(yes(t("area"))||refs.size()<2)return;
  String road=h.endsWith("_link")?h.substring(0,h.length()-5):h;
  int speed,base;
  switch(road){
   case "motorway":speed=90;base=3;break;
   case "trunk":speed=70;base=3;break;
   case "primary":speed=38;base=ALL;break;
   case "secondary":speed=34;base=ALL;break;
   case "tertiary":speed=30;base=ALL;break;
   case "residential":case "unclassified":case "road":speed=22;base=ALL;break;
   case "service":case "living_street":speed=12;base=ALL;break;
   case "cycleway":speed=12;base=BIKE;break;
   case "footway":case "pedestrian":case "steps":case "bridleway":speed=8;base=WALK;break;
   case "track":case "path":speed=10;base=WALK|BIKE;break;
   default:return;
  }
  int m=access(base);if(m==0)return;
  boolean round=t("junction").equals("roundabout"),bike=h.equals("cycleway")||!t("cycleway").isEmpty()&&!t("cycleway").equals("no");
  String one=t("oneway");
  if(one.isEmpty()&&(round||h.equals("motorway")))one="yes";
  int mask=m|(m<<4);
  mask=direction("oneway:motorcar",CAR,mask,one);mask=direction("oneway:motorcycle",MOTO,mask,one);
  mask=direction("oneway:bicycle",BIKE,mask,t("cycleway").startsWith("opposite")?"no":one);
  mask=direction("oneway:foot",WALK,mask,"");
  Street w=new Street();w.name=first("name","ref");String raw=t("maxspeed");
  try{
   int n=raw.endsWith(" mph")?(int)Math.round(Integer.parseInt(raw.substring(0,raw.length()-4))*1.609344):Integer.parseInt(raw);
   if(n>0&&n<=160)w.limit=n;
  }catch(NumberFormatException ignored){}
  w.speed=w.limit==0?speed:Math.min(w.limit,speed);
  w.flags=(yes(t("toll"))?1:0)|(base==3?2:0)|(h.equals("steps")?4:0)|(bike?8:0)|(round?16:0);
  Point prev=null,label=null;int idx=streets.size();
  for(Long ref:refs){
   Point p=nodes.get(ref);
   if(prev!=null&&p!=null&&prev!=p){
    int allowed=p.mask&prev.mask;
    int forward=mask&allowed,back=(mask>>4)&allowed;
    if(forward!=0||back!=0){
     int u=index(prev),v=index(p);
     if(forward!=0)edges.add(new int[]{u,v,idx,forward});
     if(back!=0)edges.add(new int[]{v,u,idx,back});
     if(label==null)label=prev;
    }
   }
   prev=p;
  }
  if(label!=null){
   streets.add(w);ways.put(id,idx);
   if(!w.name.isEmpty()&&seen.add(w.name+" "+label.y/12000+" "+label.x/12000))
    places.add(new Label(label,w.name,"calle "+t("name:es")+" "+t("alt_name")));
  }
 }
 void restriction(){
  Point p=nodes.get(via);Integer a=ways.get(from),b=ways.get(to);
  if(p==null||p.index<0||a==null||b==null)return;
  String kind=t("restriction");
  if(!kind.startsWith("no_")&&!kind.startsWith("only_"))return;
  int mask=CAR|MOTO|BIKE;
  for(String exception:t("except").split(";")){
   switch(exception.trim()){
    case "bicycle":mask&=~BIKE;break;
    case "motorcar":mask&=~CAR;break;
    case "motorcycle":mask&=~MOTO;break;
    case "motor_vehicle":mask&=~3;break;
   }
  }
  if(mask!=0)turns.add(new int[]{a,p.index,b,kind.startsWith("only_")?1:0,mask});
 }
 static void str(DataOutputStream d,String s)throws IOException{
  byte[] bytes=s.getBytes("UTF-8");d.writeShort(bytes.length);d.write(bytes);
 }
 void write(DataOutputStream d)throws IOException{
  d.writeInt(points.size());d.writeInt(streets.size());d.writeInt(edges.size());d.writeInt(turns.size());d.writeInt(places.size());
  for(Point p:points){d.writeInt(p.y);d.writeInt(p.x);}
  for(Street s:streets){str(d,s.name);d.writeByte(s.limit);d.writeByte(s.speed);d.writeByte(s.flags);}
  for(int[] edge:edges){d.writeInt(edge[0]);d.writeInt(edge[1]);d.writeInt(edge[2]);d.writeByte(edge[3]);}
  for(int[] r:turns){d.writeInt(r[0]);d.writeInt(r[1]);d.writeInt(r[2]);d.writeByte(r[3]);d.writeByte(r[4]);}
  for(Label l:places){d.writeInt(l.point.y);d.writeInt(l.point.x);str(d,l.name);str(d,l.key);}
 }
}

package com.buddyapps.appandroid;
import java.util.*;
import java.util.zip.*;
import java.io.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.text.Normalizer;
import java.net.*;
import java.nio.file.*;

class Network {
 static final ZoneId TZ=ZoneId.of("Europe/Madrid");
 static final String[] URLS={"https://www.metrovalencia.es/google_transit_feed/google_transit.zip","https://gateway.softoursistemas.com/auth/public/gtfs/atmv-publico/active","https://ssl.renfe.com/ftransit/Fichero_CER_FOMENTO/fomento_transit.zip"};
 static final String RENFE=URLS[2];
 static final String EMT_VAL="https://opendata.vlci.valencia.es/dataset/ab058cf8-ad3e-4d9c-ac89-0c6367ecf351/resource/c81b69e6-c082-44dc-acc6-66fc417b4e66/download/google_transit.zip";
 static final String EMT_MALAGA="https://datosabiertos.malaga.eu/recursos/transporte/EMT/lineasYHorarios/google_transit.zip";
 static final String CRTM="https://www.arcgis.com/sharing/rest/content/items/357e63c2904f43aeb5d8a267a64346d8/data";
 static final String BILBAO="https://ctb-gtfs.s3.eu-south-2.amazonaws.com/metrobilbao.zip";
 static final String COMPOSTELA="https://buses-compostela.github.io/gtfs.zip";
 static boolean permittedUrl(String s){return RENFE.equals(s)||EMT_VAL.equals(s)||EMT_MALAGA.equals(s)||CRTM.equals(s)||BILBAO.equals(s)||COMPOSTELA.equals(s);}
 static boolean permittedProvider(int provider){return provider==2;}
 static final String IMPORT_NOTICE="Descarga directa no habilitada: condiciones del proveedor pendientes. Conserva tu copia anterior o importa un ZIP GTFS autorizado.";
 static Network importLocal(InputStream source,File target)throws Exception{
  File staged=new File(target+".import");
  try{
   try(InputStream in=source;FileOutputStream out=new FileOutputStream(staged)){
    byte[] b=new byte[32768];int read;long total=0;
    while((read=in.read(b))!=-1){if((total+=read)>45000000L)throw new IOException("GTFS demasiado grande");out.write(b,0,read);}
   }
   Network next=new Network(staged);
   if(next.stops.isEmpty()||next.trips.isEmpty())throw new IOException("GTFS sin servicios");
   Files.move(staged.toPath(),target.toPath(),StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);
   return next;
  }finally{staged.delete();}
 }
 static final String[] names={"Metrovalencia","MetroBus","Cercanías Renfe","Red descargada"};
 static String norm(String x){return Normalizer.normalize(x.toLowerCase(Locale.ROOT),Normalizer.Form.NFD).replaceAll("\\p{M}","").trim();}
 static int sec(String x){int i=x.indexOf(':');return Integer.parseInt(x.substring(0,i))*3600+Integer.parseInt(x.substring(i+1,i+3))*60+Integer.parseInt(x.substring(i+4));}
 static long zero(LocalDate d){return d.atTime(12,0).atZone(TZ).toEpochSecond()-43200;}
 static String clock(long t){return Instant.ofEpochSecond(t).atZone(TZ).format(DateTimeFormatter.ofPattern("HH:mm"));}
 static class Stop {
  String id,name,key,zone;double lat,lon;
  Stop(Row r){id=r.g("stop_id");name=r.g("stop_name");zone=r.g("zone_id");key=norm(name+" "+id);lat=Double.parseDouble(r.g("stop_lat"));lon=Double.parseDouble(r.g("stop_lon"));}
  public String toString(){return name+" · "+id;}
 }
 static double mx(double lon){return (lon+180)/360;}
 static double my(double lat){return (1-Math.log(Math.tan(Math.PI/4+Math.toRadians(lat)/2))/Math.PI)/2;}
 static class Trace {
  double[] xy=new double[128];int count,last=-1;String color,line;
  void add(Row r){
   int seq=Integer.parseInt(r.g("shape_pt_sequence"));if(seq<=last)return;last=seq;
   if(count==xy.length)xy=Arrays.copyOf(xy,count*2);
   xy[count++]=mx(Double.parseDouble(r.g("shape_pt_lon")));
   xy[count++]=my(Double.parseDouble(r.g("shape_pt_lat")));
  }
 }
 Map<String,Trace> traces=new LinkedHashMap<>();
 Map<String,Set<Stop>> byLine=new TreeMap<>();
 static class Trip {
  String line,color,head,service,shape;ArrayList<Call> calls=new ArrayList<>();
 }
 static class Call {
  Stop stop;int a,d,n;boolean board,exit;
 }
 static class Ride {
  Ride next;Trip t;int i,j;long start,end,base;
  Ride(Trip t,int i,int j,long b){this.t=t;this.i=i;this.j=j;base=b;start=b+t.calls.get(i).d;end=b+t.calls.get(j).a;}
 }
 static class Row {
  Map<String,Integer> keys=new HashMap<>();String[] values;
  boolean regular(String k){String v=g(k);return v.isEmpty()||v.equals("0");}
  String g(String k){Integer i=keys.get(k);return i==null||i>=values.length?"":values[i].trim();}
  String[] parse(String s){
   if(s.indexOf('"')<0)return s.split(",",-1);
   ArrayList<String> a=new ArrayList<>();StringBuilder b=new StringBuilder();boolean q=false;
   for(int i=0;i<s.length();i++){char c=s.charAt(i);if(c=='"'){if(q&&i+1<s.length()&&s.charAt(i+1)=='"'){b.append(c);i++;}else q=!q;}else if(c==','&&!q){a.add(b.toString());b.setLength(0);}else b.append(c);}
   a.add(b.toString());return a.toArray(new String[0]);
  }
 }
 interface Read{void accept(Row r);}
 static void rows(ZipFile z,String n,Read f)throws IOException{
  ZipEntry e=z.getEntry(n+".txt");if(e==null){if(n.startsWith("calendar"))return;throw new IOException(n);}
  try(BufferedReader br=new BufferedReader(new InputStreamReader(z.getInputStream(e),"UTF-8"),65536)){
   Row r=new Row();String[] keys=r.parse(br.readLine().replace("\ufeff",""));for(int i=0;i<keys.length;i++)r.keys.put(keys[i].trim(),i);
   String s;while((s=br.readLine())!=null)if(!s.trim().isEmpty()){r.values=r.parse(s);f.accept(r);}
  }
 }
 String sourceModified="";
 Map<String,Stop> stops=new LinkedHashMap<>();
 Map<String,Trip> trips=new HashMap<>();
 Map<String,String[]> calendar=new HashMap<>();
 Map<String,Map<String,Boolean>> exceptions=new HashMap<>();
 Map<String,String[]> lines=new HashMap<>();
 Set<String> active(LocalDate d){
  String k=d.format(DateTimeFormatter.BASIC_ISO_DATE);Set<String> a=new HashSet<>();
  calendar.forEach((id,r)->{if(k.compareTo(r[0])>=0&&k.compareTo(r[1])<=0&&r[1+d.getDayOfWeek().getValue()].equals("1"))a.add(id);});
  if(exceptions.containsKey(k))exceptions.get(k).forEach((id,v)->{if(v)a.add(id);else a.remove(id);});return a;
 }
 Network(File file)throws IOException{
  try(ZipFile z=new ZipFile(file)){
   long size=0;Enumeration<? extends ZipEntry> files=z.entries();while(files.hasMoreElements()){ZipEntry e=files.nextElement();size+=e.getSize();if(size>100000000||e.getSize()<0||z.size()>80)throw new IOException();}
   if(z.getEntry("frequencies.txt")!=null)throw new IOException("frequencies");
   rows(z,"calendar",r->calendar.put(r.g("service_id"),new String[]{r.g("start_date"),r.g("end_date"),r.g("monday"),r.g("tuesday"),r.g("wednesday"),r.g("thursday"),r.g("friday"),r.g("saturday"),r.g("sunday")}));
   rows(z,"calendar_dates",r->exceptions.computeIfAbsent(r.g("date"),k->new HashMap<>()).put(r.g("service_id"),r.g("exception_type").equals("1")));
   rows(z,"stops",r->{Stop s=new Stop(r);stops.put(s.id,s);});
   rows(z,"routes",r->lines.put(r.g("route_id"),new String[]{r.g("route_short_name"),r.g("route_color")}));
   rows(z,"trips",r->{Trip t=new Trip();String[] l=lines.get(r.g("route_id"));t.shape=r.g("shape_id");t.line=l[0];t.color=l[1];t.head=r.g("trip_headsign");t.service=r.g("service_id");trips.put(r.g("trip_id"),t);});
   rows(z,"stop_times",r->{Call c=new Call();c.stop=Objects.requireNonNull(stops.get(r.g("stop_id")));c.n=Integer.parseInt(r.g("stop_sequence"));String arr=r.g("arrival_time"),dep=r.g("departure_time");c.a=sec(arr);c.d=arr.equals(dep)?c.a:sec(dep);c.board=r.regular("pickup_type");c.exit=r.regular("drop_off_type");trips.get(r.g("trip_id")).calls.add(c);});
   if(z.getEntry("shapes.txt")!=null)rows(z,"shapes",r->traces.computeIfAbsent(r.g("shape_id"),k->new Trace()).add(r));
   for(Trip t:trips.values()){
    Trace path=traces.get(t.shape);if(path!=null){path.line=t.line;path.color=t.color;}
    Set<Stop> group=byLine.computeIfAbsent(t.line,k->new HashSet<>());for(Call c:t.calls)group.add(c.stop);
   }
   if(trips.isEmpty()||calendar.isEmpty()&&exceptions.isEmpty())throw new IOException();
   for(Trip t:trips.values()){if(t.calls.isEmpty())throw new IOException();t.calls.sort(Comparator.comparingInt(c->c.n));}
  }
 }
 List<Ride> find(Stop from,Stop to,ZonedDateTime when,boolean before){
  ArrayList<Ride> result=new ArrayList<>();LocalDate day=when.toLocalDate();long time=when.toEpochSecond();
  for(int offset=-1;offset<=(before?0:1);offset++){
   LocalDate d=day.plusDays(offset);long b=zero(d);Set<String> ids=active(d);
   for(Trip t:trips.values())if(ids.contains(t.service)){
    List<Call> cs=t.calls;
    for(int i=0;i<cs.size()-1;i++){Call c=cs.get(i);if(c.stop!=from||!c.board)continue;
     for(int j=i+1;j<cs.size();j++){Call v=cs.get(j);if(!v.exit||(to==null?j!=cs.size()-1:v.stop!=to))continue;
      Ride r=new Ride(t,i,j,b);if(r.end>=r.start&&(before?r.end<=time&&r.end>=day.atStartOfDay(TZ).toEpochSecond():r.start>=time&&r.start<time+86400))result.add(r);break;}
    }
   }
  }
  result.sort(Comparator.comparingLong(r->before?-r.start:r.start));return result;
 }
 // One change at the same GTFS stop. Never infer walkable links from proximity.
 List<Ride> changes(Stop from,Stop to,ZonedDateTime when,int minutes){
  Map<Stop,List<Ride>> starts=new HashMap<>(),ends=new HashMap<>();
  long time=when.toEpochSecond();
  for(int off=-1;off<=1;off++){
   LocalDate date=when.toLocalDate().plusDays(off);long base=zero(date);Set<String> ids=active(date);
   for(Trip t:trips.values())if(ids.contains(t.service)){
    List<Call> cs=t.calls;int start=-1;
    for(int j=0;j<cs.size();j++){
     Call v=cs.get(j);
     if(v.stop==from&&v.board&&base+v.d>=time&&base+v.d<time+86400)start=j;
     if(!v.exit)continue;
     if(v.stop==to&&base+v.a>=time&&base+v.a<time+93600){
      for(int i=0;i<j;i++){Call u=cs.get(i);if(u.board&&u.stop!=from&&base+u.d>time)ends.computeIfAbsent(u.stop,k->new ArrayList<>()).add(new Ride(t,i,j,base));}
     }else if(start>=0&&j>start&&v.stop!=from)starts.computeIfAbsent(v.stop,k->new ArrayList<>()).add(new Ride(t,start,j,base));
    }
   }
  }
  Map<String,Ride> best=new HashMap<>();
  for(Stop s:starts.keySet())if(ends.containsKey(s)){
   List<Ride> legs=ends.get(s);legs.sort(Comparator.comparingLong(r->r.start));
   for(Ride first:starts.get(s)){
    String key=first.start+" "+first.t.line;
    for(Ride second:legs){
     if(second.start<first.end+minutes*60||first.t==second.t||first.t.line.equals(second.t.line))continue;
     if(second.start>first.end+5400)break;
     Ride old=best.get(key);
     if(old==null||old.next.end>second.end){first.next=second;best.put(key,first);}
    }
   }
  }
  List<Ride> out=new ArrayList<>(best.values());out.sort(Comparator.comparingLong(a->a.next.end));return out;
 }
 interface Keep{boolean test(Row row);}
 static boolean inBox(String lat,String lon,double south,double north,double west,double east){
  if(lat.isEmpty()||lon.isEmpty())return false;
  try{double y=Double.parseDouble(lat),x=Double.parseDouble(lon);return y>=south&&y<=north&&x>=west&&x<=east;}catch(Exception bad){return false;}
 }
 static boolean inRenfeRegion(String lat,String lon){return inBox(lat,lon,37.7,40.9,-1.8,0.8);}
 static void copyFiltered(ZipFile source,ZipOutputStream output,String name,Keep keep)throws IOException{
  ZipEntry entry=source.getEntry(name+".txt");if(entry==null)return;
  output.putNextEntry(new ZipEntry(name+".txt"));
  try(BufferedReader br=new BufferedReader(new InputStreamReader(source.getInputStream(entry),"UTF-8"),65536)){
   String header=br.readLine();if(header==null)throw new IOException("Empty GTFS "+name);
   output.write((header+"\n").getBytes("UTF-8"));
   Row row=new Row();String[] keys=row.parse(header.replace("\ufeff",""));for(int i=0;i<keys.length;i++)row.keys.put(keys[i].trim(),i);
   String line;while((line=br.readLine())!=null)if(!line.trim().isEmpty()){row.values=row.parse(line);if(keep.test(row))output.write((line+"\n").getBytes("UTF-8"));}
  }finally{output.closeEntry();}
 }
 /** Keep only a geographic window, so big national feeds stay small and fast on the phone. */
 static void filterRegion(File sourceFile,File regionalFile,double south,double north,double west,double east,long maxExpanded)throws IOException{
  Set<String> stopIds=new HashSet<>(),tripIds=new HashSet<>(),routeIds=new HashSet<>(),services=new HashSet<>(),shapes=new HashSet<>();
  try(ZipFile source=new ZipFile(sourceFile);ZipOutputStream output=new ZipOutputStream(new FileOutputStream(regionalFile))){
   long expanded=0;Enumeration<? extends ZipEntry> entries=source.entries();int count=0;
   while(entries.hasMoreElements()){
    ZipEntry entry=entries.nextElement();long size=entry.getSize();
    if(++count>120||size<0||(expanded+=size)>maxExpanded)throw new IOException("GTFS archive limits");
   }
   for(String required:new String[]{"stops.txt","stop_times.txt","trips.txt","routes.txt"})if(source.getEntry(required)==null)throw new IOException("GTFS missing "+required);
   copyFiltered(source,output,"agency",r->true);
   copyFiltered(source,output,"feed_info",r->true);
   copyFiltered(source,output,"stops",r->{
    boolean keep=inBox(r.g("stop_lat"),r.g("stop_lon"),south,north,west,east);
    if(keep)stopIds.add(r.g("stop_id"));return keep;
   });
   copyFiltered(source,output,"stop_times",r->{
    boolean keep=stopIds.contains(r.g("stop_id"));
    if(keep)tripIds.add(r.g("trip_id"));return keep;
   });
   copyFiltered(source,output,"trips",r->{
    boolean keep=tripIds.contains(r.g("trip_id"));
    if(keep){routeIds.add(r.g("route_id"));services.add(r.g("service_id"));if(!r.g("shape_id").isEmpty())shapes.add(r.g("shape_id"));}
    return keep;
   });
   copyFiltered(source,output,"routes",r->routeIds.contains(r.g("route_id")));
   copyFiltered(source,output,"calendar",r->services.contains(r.g("service_id")));
   copyFiltered(source,output,"calendar_dates",r->services.contains(r.g("service_id")));
   copyFiltered(source,output,"shapes",r->shapes.contains(r.g("shape_id"))&&inBox(r.g("shape_pt_lat"),r.g("shape_pt_lon"),south,north,west,east));
   copyFiltered(source,output,"transfers",r->stopIds.contains(r.g("from_stop_id"))&&stopIds.contains(r.g("to_stop_id")));
  }
  if(stopIds.isEmpty()||tripIds.isEmpty())throw new IOException("No GTFS service in the selected area");
 }
 static void filterRenfe(File sourceFile,File regionalFile)throws IOException{
  filterRegion(sourceFile,regionalFile,37.7,40.9,-1.8,0.8,400000000L);
 }
 /** Download a public GTFS ZIP with a hard size limit. */
 static String fetchTo(String url,File target)throws IOException{
  if(!permittedUrl(url))throw new IOException(IMPORT_NOTICE);
  String modified="";int redirects=0;
  while(true){
   HttpURLConnection h=(HttpURLConnection)new URL(url).openConnection();h.setUseCaches(false);
   h.setConnectTimeout(15000);h.setReadTimeout(45000);h.setInstanceFollowRedirects(false);
   h.setRequestProperty("User-Agent","MouVLC/2.0 (Android; https://github.com/KoalaSan/MouVLC)");
   try{
    int code=h.getResponseCode();
    if(code==301||code==302||code==303||code==307||code==308){
     String next=h.getHeaderField("Location");h.disconnect();
     if(next==null||++redirects>4)throw new IOException("Too many redirects");
     URL redirect=new URL(new URL(url),next);if(!"https".equals(redirect.getProtocol()))throw new IOException("Redirección insegura");
     url=redirect.toString();continue;
    }
    if(code!=200)throw new IOException("HTTP "+code);
    modified=h.getHeaderField("Last-Modified")==null?"":h.getHeaderField("Last-Modified");
    File part=new File(target+".part");
    try(InputStream in=h.getInputStream();FileOutputStream out=new FileOutputStream(part)){
     byte[] buf=new byte[32768];int n,total=0;
     while((n=in.read(buf))!=-1){if((total+=n)>45000000)throw new IOException("GTFS too large");out.write(buf,0,n);}
    }
    if(part.length()<100)throw new IOException("Empty GTFS");
    Files.move(part.toPath(),target.toPath(),StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);
    return modified;
   }finally{h.disconnect();}
  }
 }
 static Network fetch(File target,int p)throws Exception{
  if(!permittedProvider(p))throw new IOException(IMPORT_NOTICE);
  HttpURLConnection h=(HttpURLConnection)new URL(URLS[p]).openConnection();h.setUseCaches(false);h.setConnectTimeout(15000);h.setReadTimeout(30000);h.setInstanceFollowRedirects(false);h.setRequestProperty("User-Agent","MouVLC/2.0 (Android; https://github.com/KoalaSan/MouVLC)");
  File tmp=new File(target+".part"),regional=new File(target+".regional");
  try{
   if(h.getResponseCode()!=200)throw new IOException("HTTP "+h.getResponseCode());
   try(InputStream in=h.getInputStream();FileOutputStream out=new FileOutputStream(tmp)){
    byte[] buf=new byte[32768];int n,total=0;while((n=in.read(buf))!=-1){if((total+=n)>40000000)throw new IOException();out.write(buf,0,n);}
   }
   File parsed=tmp;if(p==2){filterRenfe(tmp,regional);parsed=regional;}
   Network next=new Network(parsed);Files.move(parsed.toPath(),target.toPath(),StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);return next;
  }finally{h.disconnect();tmp.delete();regional.delete();}
 }
}

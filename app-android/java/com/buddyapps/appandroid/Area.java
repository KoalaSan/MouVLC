package com.buddyapps.appandroid;
import java.io.*;
import java.util.*;
import java.util.zip.*;
import java.net.*;
import java.nio.file.*;
import static com.buddyapps.appandroid.Roads.Place;

/** A single user-selected local road network. No raster tiles are prefetched. */
final class Area {
 static final int MAGIC=0x4d565a32;
 static final int MAX_FILE=36*1024*1024;
 static final String SERVICE="https://overpass.private.coffee/api/interpreter?data=";
 final double lat,lon,south,west,north,east;
 final String name;
 final int side;
 long created;
 String sourceDate="";
 int nodes,ways,places;
 Area(String title,double y,double x,int km){
  if(km!=1&&km!=2&&km!=4)throw new IllegalArgumentException("size");
  name=title.trim().isEmpty()?"Zona":title.trim().substring(0,Math.min(96,title.trim().length()));
  lat=y;lon=x;side=km;
  double dy=km/222.39,dx=dy/Math.cos(Math.toRadians(y));
  if(!(Math.abs(y)+dy<=85 && Math.abs(x)+dx<180))throw new IllegalArgumentException("bounds");
  south=y-dy;west=x-dx;north=y+dy;east=x+dx;
 }
 boolean contains(double y,double x){return south<=y&&y<=north&&west<=x&&x<=east;}
 boolean contains(Place p){return p!=null&&contains(p.lat,p.lon);}
 String id(){return String.format(Locale.ROOT,"%.5f_%.5f_%d.mvz",lat,lon,side);}
 String size(){return side+" × "+side+" km";}
 String query(){
  String box=String.format(Locale.ROOT,"(%.6f,%.6f,%.6f,%.6f)",south,west,north,east);
  return "[out:xml][timeout:35][maxsize:100663296];way[\"highway\"]"+box+"->.w;(.w;node(w.w);rel(bw.w)[\"type\"=\"restriction\"];"
    +"node[\"name\"][\"amenity\"]"+box+";node[\"addr:housenumber\"]"+box+";node[\"name\"][\"shop\"]"+box
    +";node[\"name\"][\"tourism\"]"+box+";node[\"name\"][\"place\"]"+box+";node[\"public_transport\"=\"platform\"][\"name\"]"+box+";);out body qt;";
 }
 interface Progress {void update(String status);}
 static void check()throws InterruptedIOException{if(Thread.currentThread().isInterrupted())throw new InterruptedIOException();}
 static long lastDownload,downloadBlockedUntil;
 static synchronized boolean allowDownload(){long now=System.currentTimeMillis();if(now<downloadBlockedUntil||now-lastDownload<30000)return false;lastDownload=now;return true;}
 static synchronized void throttle(String header){downloadBlockedUntil=RouteServicePolicy.retryUntil(System.currentTimeMillis(),header);}
 static class Download {
  volatile HttpURLConnection connection;
  volatile boolean cancelled;
  void cancel(){cancelled=true;HttpURLConnection h=connection;if(h!=null)h.disconnect();}
  Area fetch(File dir,Area area,Progress progress)throws Exception{
   if(!dir.isDirectory()&&!dir.mkdirs())throw new IOException("No hay carpeta disponible");
   if(dir.getUsableSpace()<70*1024*1024L)throw new IOException("Se necesitan 70 MB libres para importar");
   File raw=File.createTempFile("source",".tmp",dir);
   try{
    check();if(cancelled)throw new InterruptedIOException();
    if(!allowDownload())throw new IOException("Espera antes de descargar otra zona.");
    progress.update("Consultando calles de OpenStreetMap…");
    HttpURLConnection h=(HttpURLConnection)new URL(SERVICE+URLEncoder.encode(area.query(),"UTF-8")).openConnection();
    connection=h;h.setUseCaches(false);h.setConnectTimeout(12000);h.setReadTimeout(55000);
    h.setRequestProperty("User-Agent","MouVLC/2.0 (Android; https://github.com/KoalaSan/MouVLC)");
    h.setRequestProperty("Accept-Encoding","gzip");
    try{
     int code=h.getResponseCode();if(code==429||code==503)throttle(h.getHeaderField("Retry-After"));
     if(code!=200)throw new IOException("Servicio de mapas ocupado (HTTP "+code+"). Prueba más tarde.");
     try(InputStream in="gzip".equalsIgnoreCase(h.getContentEncoding())?new GZIPInputStream(h.getInputStream()):h.getInputStream();FileOutputStream out=new FileOutputStream(raw)){
      byte[] buf=new byte[32768];int n,bytes=0,notified=0;
      while((n=in.read(buf))!=-1){
       check();if(cancelled)throw new InterruptedIOException();
       if((bytes+=n)>MAX_FILE)throw new IOException("Demasiados datos. Elige una zona menor.");
       out.write(buf,0,n);
       if(bytes-notified>524288){notified=bytes;progress.update(String.format(Locale.getDefault(),"Recibidos %.1f MB sin comprimir",bytes/1048576.0));}
      }
     }
    }finally{connection=null;h.disconnect();}
    check();progress.update("Preparando calles, sentidos y lugares…");
    area.install(raw,dir,progress);return area;
   }finally{raw.delete();}
  }
 }
 void install(File raw,File dir,Progress progress)throws Exception{
  if(raw.length()==0||raw.length()>MAX_FILE)throw new IOException("Tamaño no válido");
  File staged=File.createTempFile("map",".tmp",dir);
  try{
   compile(raw,staged);check();progress.update("Validando el mapa…");
   Roads graph=load(staged);
   if(graph.x.length!=nodes||graph.names.length!=ways||graph.to.length<2)throw new IOException("Red incompleta");
   check();
   Files.move(staged.toPath(),new File(dir,id()).toPath(),StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);
  }finally{staged.delete();}
 }
 private void compile(File raw,File staged)throws Exception{
  AreaBuilder b=AreaBuilder.parse(raw,this);
  nodes=b.points.size();ways=b.streets.size();places=b.places.size();created=System.currentTimeMillis();
  try(FileOutputStream file=new FileOutputStream(staged);DataOutputStream out=new DataOutputStream(new BufferedOutputStream(file))){
   out.writeInt(MAGIC);out.writeUTF(name);out.writeDouble(lat);out.writeDouble(lon);out.writeInt(side);out.writeLong(created);
   out.writeUTF(sourceDate);out.writeInt(nodes);out.writeInt(ways);out.writeInt(places);
   ZipOutputStream zip=new ZipOutputStream(out);zip.putNextEntry(new ZipEntry("network.bin"));
   DataOutputStream data=new DataOutputStream(new BufferedOutputStream(zip));
   b.write(data);data.flush();zip.closeEntry();zip.finish();zip.close();
  }
 }
 static Area header(DataInputStream d)throws IOException{
  if(d.readInt()!=MAGIC)throw new IOException("Formato incorrecto");
  Area a=new Area(d.readUTF(),d.readDouble(),d.readDouble(),d.readInt());
  a.created=d.readLong();a.sourceDate=d.readUTF();a.nodes=d.readInt();a.ways=d.readInt();a.places=d.readInt();
  return a;
 }
 static List<Area> list(File dir){
  List<Area> found=new ArrayList<>();File[] files=dir.listFiles();
  if(files!=null)for(File f:files)if(f.getName().endsWith(".mvz")){
   try(DataInputStream d=new DataInputStream(new FileInputStream(f))){
    Area a=header(d);if(a.id().equals(f.getName()))found.add(a);
   }catch(IOException|RuntimeException bad){/* keep the original file for a fresh import */}
  }
  found.sort((a,b)->Long.compare(b.created,a.created));return found;
 }
 static Roads load(File file)throws IOException{
  try(DataInputStream d=new DataInputStream(new BufferedInputStream(new FileInputStream(file)))){
   Area a=header(d);
   try(ZipInputStream zip=new ZipInputStream(d)){
    ZipEntry e=zip.getNextEntry();if(e==null||!"network.bin".equals(e.getName()))throw new IOException("Datos ausentes");
    Roads roads=new Roads(zip,a);
    if(roads.x.length!=a.nodes||roads.names.length!=a.ways||roads.places.length!=a.places)throw new IOException("Mapa dañado");
    return roads;
   }
  }
 }
}

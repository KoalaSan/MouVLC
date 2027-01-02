package com.buddyapps.appandroid;
import java.io.*;
import java.nio.file.*;
import java.util.*;

/** Timetable source catalogue. Download permission is a separate, explicit allowlist. */
final class Catalog {
 static final class Feed {
  final String name,url,credit,license;
  final double lat,lon,span;
  final boolean renfe;
  Feed(String name,String url,double lat,double lon,double span,String credit,String license,boolean renfe){
   this.name=name;this.url=url;this.lat=lat;this.lon=lon;this.span=span;this.credit=credit;this.license=license;this.renfe=renfe;
  }
  boolean downloadable(){return Network.permittedUrl(url);}
  public String toString(){return name;}
 }
 static final Feed[] FEEDS={
  new Feed("Cercanías Renfe · España","https://ssl.renfe.com/ftransit/Fichero_CER_FOMENTO/fomento_transit.zip",39.47,-0.38,0.0,"Open Data Renfe","CC BY 4.0",true),
  new Feed("EMT València","https://opendata.vlci.valencia.es/dataset/ab058cf8-ad3e-4d9c-ac89-0c6367ecf351/resource/c81b69e6-c082-44dc-acc6-66fc417b4e66/download/google_transit.zip",39.47,-0.38,0.30,"Ajuntament de València · EMT","CC BY 4.0",false),
  new Feed("EMT Málaga","https://datosabiertos.malaga.eu/recursos/transporte/EMT/lineasYHorarios/google_transit.zip",36.72,-4.42,0.28,"Ajuntament de Málaga · EMT","CC BY-SA 4.0",false),
  new Feed("AMB Barcelona","https://www.ambmobilitat.cat/OpenData/google_transit.zip",41.38,2.17,0.45,"Àrea Metropolitana de Barcelona","Descarga pendiente · requiere solicitud",false),
  new Feed("CRTM Madrid · Autobuses urbanos","https://www.arcgis.com/sharing/rest/content/items/357e63c2904f43aeb5d8a267a64346d8/data",40.42,-3.70,0.65,"Powered by CRTM: https://www.crtm.es/","Licencia CRTM · actualidad continua pendiente",false),
  new Feed("Metro Bilbao","https://ctb-gtfs.s3.eu-south-2.amazonaws.com/metrobilbao.zip",43.26,-2.93,0.20,"Consorcio de Transportes de Bizkaia","CC BY 4.0 · condiciones CTB",false),
  new Feed("Metro Sevilla","https://metro-sevilla.es/google-transit/google_transit.zip",37.39,-5.99,0.18,"Metro de Sevilla","Descarga pendiente de condiciones",false),
  new Feed("Buses Compostela","https://buses-compostela.github.io/gtfs.zip",42.88,-8.54,0.18,"Concello de Santiago de Compostela, STELA · fuente no oficial Buses Compostela","CC BY-SA 4.0",false),
  new Feed("GV · Interbus Comunitat Valenciana","https://gvinterbus.gva.es/estatico/gtfs.zip",39.47,-0.38,0.90,"Generalitat Valenciana","Descarga pendiente de condiciones",false)
 };

 /** Download, clip to a bounding box and validate before replacing any installed timetable. */
 interface Status{void say(String message);}
 static Network install(Feed feed,double lat,double lon,double halfLat,File target,Status status)throws Exception{
  if(!feed.downloadable())throw new IOException(Network.IMPORT_NOTICE);
  File dir=target.getParentFile();if(dir!=null&&!dir.exists()&&!dir.mkdirs())throw new IOException("No se pudo crear la carpeta");
  File raw=new File(dir,"catalog.raw"),clipped=new File(dir,"catalog.clip");
  try{
   if(status!=null)status.say("Descargando "+feed.name+"…");
   String sourceModified=Network.fetchTo(feed.url,raw);
   if(Network.BILBAO.equals(feed.url)&&sourceModified.trim().isEmpty())throw new IOException("El proveedor no facilitó fecha de actualización. Se conserva la copia anterior.");
   double span=halfLat>0?halfLat:feed.span;
   double south=lat-span,north=lat+span;
   double cos=Math.max(.25,Math.cos(Math.toRadians(lat)));
   double west=lon-span/cos,east=lon+span/cos;
   if(status!=null)status.say("Recortando y validando la zona…");
   Network.filterRegion(raw,clipped,south,north,west,east,400000000L);
   Network ready=new Network(clipped);
   if(ready.stops.isEmpty()||ready.trips.isEmpty())throw new IOException("Sin servicios en la zona");
   Files.move(clipped.toPath(),target.toPath(),StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);
   ready.sourceModified=sourceModified;
   return ready;
  }finally{raw.delete();clipped.delete();}
 }
 /** Identifier for a stored Renfe timetable, encoding its exact coverage. */
 static String regionId(double south,double north,double west,double east){
  return String.format(Locale.ROOT,"renfe_%.2f_%.2f_%.2f_%.2f",south,north,west,east);
 }
 static File[] renfeFeeds(File dir){
  File[] all=dir==null?null:dir.listFiles((d,n)->n.startsWith("renfe_")&&n.endsWith(".zip"));
  return all==null?new File[0]:all;
 }
 static boolean covers(String id,double lat,double lon){
  String[] v=id.replace(".zip","").split("_");
  if(v.length!=5)return false;
  try{return lat>=Double.parseDouble(v[1])&&lat<=Double.parseDouble(v[2])&&lon>=Double.parseDouble(v[3])&&lon<=Double.parseDouble(v[4]);}
  catch(Exception bad){return false;}
 }
 static Network matchingRenfe(File dir,double lat,double lon,double lat2,double lon2,Map<String,Network> cache){
  for(File f:renfeFeeds(dir))if(covers(f.getName(),lat,lon)&&covers(f.getName(),lat2,lon2)){
   Network cached=cache.get(f.getName());if(cached!=null)return cached;
   try{Network n=new Network(f);cache.put(f.getName(),n);return n;}catch(Exception ignored){}
  }
  return null;
 }
}

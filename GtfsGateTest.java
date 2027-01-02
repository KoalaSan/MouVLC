package com.buddyapps.appandroid;
import java.io.*;
import java.util.zip.*;
import java.nio.file.*;
class GtfsGateTest{
 static byte[] fixture()throws Exception{
  ByteArrayOutputStream bytes=new ByteArrayOutputStream();
  try(ZipOutputStream zip=new ZipOutputStream(bytes)){
   String[][] entries={
    {"calendar.txt","service_id,monday,tuesday,wednesday,thursday,friday,saturday,sunday,start_date,end_date\na,1,1,1,1,1,1,1,20270101,20271231\n"},
    {"stops.txt","stop_id,stop_name,stop_lat,stop_lon\na,QA Inicio,39.4,-0.4\nb,QA Fin,39.5,-0.3\n"},
    {"routes.txt","route_id,route_short_name,route_color\nr,QA,123456\n"},
    {"trips.txt","route_id,service_id,trip_id,trip_headsign\nr,a,t,QA Fin\n"},
    {"stop_times.txt","trip_id,arrival_time,departure_time,stop_id,stop_sequence\nt,10:00:00,10:00:00,a,1\nt,10:10:00,10:10:00,b,2\n"}};
   for(String[] pair:entries){zip.putNextEntry(new ZipEntry(pair[0]));zip.write(pair[1].getBytes("UTF-8"));zip.closeEntry();}
  }return bytes.toByteArray();
 }
 public static void main(String[] args)throws Exception{
  File directory=Files.createTempDirectory("gtfs-fixture").toFile(),target=new File(directory,"local.zip");
  try{
   assert !Network.permittedUrl(Network.CRTM);
   assert !Network.permittedProvider(0)&&!Network.permittedProvider(1)&&Network.permittedProvider(2)&&!Network.permittedProvider(3);
   int allowed=0;for(Catalog.Feed feed:Catalog.FEEDS)if(feed.downloadable())allowed++;assert allowed==5;
   byte[] original=fixture();Network local=Network.importLocal(new ByteArrayInputStream(original),target);assert local.stops.size()==2;
   try{Network.importLocal(new ByteArrayInputStream("bad".getBytes("UTF-8")),target);throw new AssertionError("invalid accepted");}catch(IOException expected){}
   assert java.util.Arrays.equals(original,Files.readAllBytes(target.toPath()));
   try{Network.fetch(target,0);throw new AssertionError("blocked source accepted");}catch(IOException expected){assert expected.getMessage().contains("no habilitada");}
   try{Catalog.install(Catalog.FEEDS[3],39.4,-.4,.2,target,null);throw new AssertionError("blocked catalog accepted");}catch(IOException expected){assert expected.getMessage().contains("no habilitada");}
   assert java.util.Arrays.equals(original,Files.readAllBytes(target.toPath()));
   System.out.println("PASS GTFS provider allowlist, local import and existing copy preserved; no network");
  }finally{target.delete();directory.delete();}
 }
}

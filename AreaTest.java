package com.buddyapps.appandroid;
import java.io.*;
import java.util.*;
import java.nio.file.*;
import static com.buddyapps.appandroid.Roads.*;

public class AreaTest {
 public static void main(String[] args)throws Exception{
  Towns t=new Towns(new FileInputStream("app-android/assets/towns.dat"));
  for(String q:new String[]{"Madrid","Bilbao","Málaga","Burjassot","Las Palmas de Gran Canaria","London","Lisboa","Tokyo","A Coruña","València","Zaragoza","Vigo"}){
   List<Place> hits=t.search(q,4);
   System.out.println(q+" "+(hits.isEmpty()?"missing":hits.get(0)));
  }
  File dir=Files.createTempDirectory("mou-tests").toFile();
  Area area=new Area("Madrid",40.416,-3.70,2);
  File raw=new File("build/regions/madrid.osm");
  area.install(raw,dir,System.out::println);
  File file=new File(dir,area.id());
  Roads roads=Area.load(file);
  assert Area.list(dir).size()==1;
  assert roads.inRegion(new Place(area.lat,area.lon,""));
  assert !roads.inRegion(new Place(43,-3,""));
  System.out.println("Madrid "+roads.x.length+" nodes "+roads.names.length+" roads "+roads.places.length+" POI "+roads.rules.size()+" turn nodes "+file.length()+" bytes");
  for(int mode:new int[]{CAR,MOTO,BIKE,WALK}){
   Place a=new Place(40.41665,-3.7038,"Sol"),b=new Place(40.419,-3.6942,"Cibeles");
   Route r=roads.route(a,b,mode,0,false);assert r!=null:mode;
   System.out.println(mode+" "+r.summary());
  }
  byte[] before=Files.readAllBytes(file.toPath());
  File partial=new File(dir,"test.tmp");
  for(String bad:new String[]{"<osm><node","<osm><remark>Timed out</remark></osm>","<osm></osm>","<!DOCTYPE test><osm/>"}){
   Files.write(partial.toPath(),bad.getBytes("UTF-8"));
   try{area.install(partial,dir,s->{});throw new AssertionError("invalid accepted");}catch(Exception ok){}
   assert Arrays.equals(before,Files.readAllBytes(file.toPath()));
  }
  Files.write(partial.toPath(),Arrays.copyOf(before,before.length/2));
  try{Area.load(partial);throw new AssertionError("truncation");}catch(Exception ok){}
  Files.delete(partial.toPath());Files.delete(file.toPath());Files.delete(dir.toPath());
  System.out.println("Recovery OK");
 }
}

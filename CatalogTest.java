package com.buddyapps.appandroid;
import java.io.*;
import java.nio.file.*;
import java.time.*;
import java.util.*;

class CatalogTest {
 public static void main(String[] a)throws Exception{
  File dir=new File("/tmp/opencode/mou/catalog");dir.mkdirs();
  Catalog.Feed renfe=Catalog.FEEDS[0];
  File madrid=new File(dir,"renfe_madrid.zip");
  Network n=Catalog.install(renfe,40.42,-3.70,0.25,madrid,null);
  System.out.println("Renfe Madrid: "+n.stops.size()+" paradas, "+n.trips.size()+" viajes");
  Network.Stop sol=null,atocha=null;
  for(Network.Stop s:n.stops.values()){
   if(s.name.toLowerCase().contains("madrid puerta de atocha")||s.name.toLowerCase().contains("madrid atocha"))atocha=s;
   if(s.name.toLowerCase().contains("sol"))sol=s;
  }
  System.out.println("Atocha="+(atocha==null?"none":atocha.name)+" Sol="+(sol==null?"none":sol.name));
  if(atocha!=null&&sol!=null){
   List<Network.Ride> rides=n.find(sol,atocha,ZonedDateTime.now(Network.TZ),false);
   System.out.println("Sol->Atocha hoy: "+rides.size()+" salidas"+(rides.isEmpty()?"":" primera "+Network.clock(rides.get(0).start)));
  }
  Catalog.Feed malaga=Catalog.FEEDS[2];
  File m=new File(dir,"emt_malaga.zip");
  Network emt=Catalog.install(malaga,36.72,-4.42,0.28,m,null);
  System.out.println("EMT Málaga: "+emt.stops.size()+" paradas, "+emt.trips.size()+" viajes, "+emt.byLine.size()+" líneas");
  assert n.stops.size()>30&&emt.stops.size()>100;
  File renfeDir=new File(dir,"stored");renfeDir.mkdirs();
  File stored=new File(renfeDir,Catalog.regionId(40.17,40.67,-3.95,-3.45)+".zip");
  if(!stored.exists())Files.copy(madrid.toPath(),stored.toPath());
  Map<String,Network> cache=new HashMap<>();
  Network found=Catalog.matchingRenfe(renfeDir,40.42,-3.70,40.45,-3.69,cache);
  assert found!=null;
  assert Catalog.matchingRenfe(renfeDir,36.72,-4.42,36.73,-4.43,cache)==null;
  System.out.println("Regiones Renfe OK");
 }
}

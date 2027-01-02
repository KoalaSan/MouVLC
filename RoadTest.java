package com.buddyapps.appandroid;
import java.io.*;
import static com.buddyapps.appandroid.Roads.*;
class RoadTest{
 public static void main(String[] args)throws Exception{
 Roads roads=new Roads(new FileInputStream("app-android/assets/valencia.bin"));
 assert streetOnly("Bétera, 11").equals("Bétera");
 assert streetOnly("Bétera 11B").equals("Bétera");
 assert !roads.search(streetOnly("Bétera 11"),39.47,-.38).isEmpty();
 assert approximateStreet("Calle Bétera 11 Burjassot").equals("Calle Bétera");
 assert approximateStreet("C. Bétera, 11, Burjassot").equals("C Bétera");
 assert !roads.search(approximateStreet("Bétera 11 Burjassot"),39.47,-.38).isEmpty();
 assert roads.portals("Calle Bétera 11 Burjassot",39.47,-.38).isEmpty();
 // Pure synthetic index exercises parser only, never uses third-party house numbers.
 roads.loadDoors(new ByteArrayInputStream("Burjassot\tCalle EjemploQA\t11:39467200:-377400\n".getBytes(java.nio.charset.StandardCharsets.UTF_8)));
 for(String q:new String[]{"calle EjemploQA 11 Burjassot","calle EjemploQA 11 burjas","C. EjemploQA, 11, Burjassot","Carrer de EjemploQA 11 Burjasot"}){
  java.util.List<Place> hits=roads.portals(q,39.47,-.38);
  assert hits.size()==1 && hits.get(0).name.contains("11 · Burjassot");
 }
 assert roads.portals("Calle EjemploQA 9999 Burjassot",39.47,-.38).isEmpty();
 assert !matchesAddress("Calle Triana 11 Las Palmas",10,"Las Palmas de Gran Canaria");
 assert !matchesAddress("Gran Via 11 Bilbao",11,"Avià");
 assert matchesAddress("Alcalá 11 Madrid",11,"Madrid");
 assert !roads.inRegion(new Place(40.4176,-3.701,"Madrid"));
 System.out.println("Portales OK");
 boolean[] indexed=new boolean[roads.y.length];int indexedCount=0;
 for(int cell=0;cell<roads.nodeCells.length;cell++)for(int node:roads.nodeCells[cell]){
  assert node>=0&&node<roads.y.length&&!indexed[node];indexed[node]=true;indexedCount++;
  assert cell==(roads.y[node]-roads.gridMinY)/Roads.GRID_STEP*roads.gridWidth+(roads.x[node]-roads.gridMinX)/Roads.GRID_STEP;
 }
 assert indexedCount==roads.y.length;System.out.println("offline map spatial index "+indexedCount+" nodes");
 Place a=new Place(39.4672,-.3774,"Nord"),b=new Place(39.4581,-.3539,"Arts");
 for(int mode:new int[]{1,2,4,8}){
 Route r=roads.route(a,b,mode,0,false);assert r!=null;Tracker t=new Tracker();
 System.out.println(mode+" "+r.summary()+" "+r.last());
 for(int i=0;i<=r.last();i++)assert t.update(r,r.lat[i],r.lon[i],5,10000L*(i+1));
 assert r.dist[r.last()]-t.progress<10;assert !t.update(r,0,0,70,Long.MAX_VALUE);
 Route back=roads.route(b,a,mode,0,false);assert back!=null;if(mode<=2)assert r.dist[r.last()]!=back.dist[back.last()];
 }
 for(String q:new String[]{"farmacia","hospital","gasolinera","Mercat Central","aeroport"})System.out.println(q+" "+roads.search(q,a.lat,a.lon).size());
 }}

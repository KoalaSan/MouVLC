package com.buddyapps.appandroid;
import java.io.*;
import static com.buddyapps.appandroid.Roads.*;
class RoadTest{
 public static void main(String[] args)throws Exception{
 Roads roads=new Roads(new FileInputStream("app-android/assets/valencia.bin"));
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

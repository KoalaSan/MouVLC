package com.buddyapps.appandroid;
import java.io.*;
import static com.buddyapps.appandroid.Roads.*;
class Replay {
 public static void main(String[] args)throws Exception{
  Roads roads=new Roads(new FileInputStream("app-android/assets/valencia.bin"));
  Place a=new Place(39.4672,-.3774,"Nord"),b=new Place(39.4745,-.3585,"Destino 2 del kit");
  for(int mode:new int[]{CAR,MOTO,BIKE,WALK}){
   Route r=roads.route(a,b,mode,7,true);
   assert r!=null;Tracker t=new Tracker();
   for(int i=0;i<r.last();i++){
    long ms=100000L*(i+1);
    assert t.update(r,r.lat[i],r.lon[i],5,ms);
    int prior=t.index;assert !t.update(r,r.lat[i],r.lon[i],90,ms+100);assert prior==t.index;
    for(int k=1;k<=4;k++)assert !t.update(r,r.lat[i]+.01,r.lon[i],8,ms+k*1000);
    assert t.misses==4;assert t.update(r,r.lat[i],r.lon[i],8,ms+5000);assert t.misses==0;
   }
   assert roads.route(new Place(0,0,"Fuera de zona"),b,mode,0,false)==null;
   System.out.println(mode+" "+r.summary()+" "+r.last()+" intervalos");
  }
  int checked=0;
  for(java.util.Map.Entry<Integer,java.util.List<int[]>> e:roads.rules.entrySet())for(int[] r:e.getValue()){
   if(r[2]==0){assert !roads.legal(e.getKey(),r[0],r[1],CAR);checked++;}
  }
  System.out.println("Prohibiciones directas comprobadas: "+checked);
 }
}

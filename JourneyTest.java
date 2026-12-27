package com.buddyapps.appandroid;
import org.json.*;
import java.nio.file.*;
class JourneyTest{
 public static void main(String[] args)throws Exception{
  for(int mode:new int[]{1,16}){
   JSONArray a=new JSONObject(new String(Files.readAllBytes(Paths.get(mode==1?"build/full.json":"build/trans.json")),"UTF-8")).getJSONArray(mode==1?"routes":"itineraries");
   for(int i=0;i<a.length();i++){
    Journey j=new Journey(a.getJSONObject(i),mode);
    assert Math.abs(j.lat[0]-39.47)<.02&&Math.abs(j.lat[j.lat.length-1]-36.72)<.02;
    if(mode==1){assert j.guidance.dist[j.lat.length-1]>400000;Roads.Tracker t=new Roads.Tracker();assert t.maneuver(j.guidance)<j.lat.length-1;
     for(int k=0;k<j.lat.length;k++)assert t.update(j.guidance,j.lat[k],j.lon[k],5,1000L*(k+1));
     assert t.progress>j.guidance.dist[j.lat.length-1]-30;}
    else assert j.detail.length()>60;
    System.out.println(j.summary+" "+j.lat.length);
   }
  }
 }
}

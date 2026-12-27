package com.buddyapps.appandroid;
import org.json.*;
import java.util.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import static com.buddyapps.appandroid.Roads.*;

class Journey {
 double[] lat,lon;
 String duration,summary,detail="",lines="",times="";
 Route guidance;
 int changes,walk;long seconds;boolean rail;
 static String span(long secs){
  long min=Math.max(1,(secs+30)/60);
  return (min>=60?min/60+" h ":"")+min%60+" min";
 }
 static ZoneId zone(double lat,double lon){return ZoneId.of(lat>=27&&lat<30&&lon< -13?"Atlantic/Canary":"Europe/Madrid");}
 ZoneId local=ZoneId.of("Europe/Madrid");
 String time(String text){
  return Instant.parse(text).atZone(local).format(DateTimeFormatter.ofPattern("dd/MM HH:mm"));
 }
 static int read(String s,int[] pos){
  int value=0,shift=0,n;
  do{if(shift>30||pos[0]>=s.length())throw new IllegalArgumentException();
   n=s.charAt(pos[0]++)-63;value|=(n&31)<<shift;shift+=5;
  }while(n>=32);
  return (value&1)==0?value>>1:~(value>>1);
 }
 Journey(JSONObject json,int mode)throws JSONException{
  if(mode==16){
   JSONObject origin=json.getJSONArray("legs").getJSONObject(0).getJSONObject("from");
   local=zone(origin.optDouble("lat"),origin.optDouble("lon"));
  }
  seconds=json.getLong("duration");duration=span(seconds);
  if(mode==16){
   times=time(json.getString("startTime"))+" → "+time(json.getString("endTime"));
   ArrayList<double[]> coords=new ArrayList<>();
   JSONArray legs=json.getJSONArray("legs");int vehicles=0;
   StringBuilder info=new StringBuilder();
   for(int i=0;i<legs.length();i++){
    JSONObject l=legs.getJSONObject(i);
    if(l.optBoolean("cancelled"))throw new JSONException("cancelled");
    String type=l.getString("mode");boolean foot=type.equals("WALK");
    rail|=type.contains("RAIL")||type.equals("LONG_DISTANCE");
    String label=foot?"A pie · "+span(l.getLong("duration")):l.optString("routeShortName","");
    if(label.isEmpty())label=l.optString("displayName",type);
    if(foot)walk+=l.getInt("duration");else{
     if(!l.optBoolean("interlineWithPreviousLeg"))vehicles++;
     lines+=(lines.isEmpty()?"":"  →  ")+label;
    }
    String from=l.getJSONObject("from").getString("name"),to=l.getJSONObject("to").getString("name");
    info.append(time(l.getString("startTime"))).append("  ").append(label).append("\n")
     .append(from.equals("START")?"Origen":from).append(" → ").append(to.equals("END")?"Destino":to)
     .append("\n").append(time(l.getString("endTime"))).append(foot?" · Estimación":l.optBoolean("realTime")?" · Actualizado por operador":" · Programado").append("\n\n");
    JSONObject geo=l.getJSONObject("legGeometry");String s=geo.getString("points");int[] p={0};
    double scale=Math.pow(10,geo.optInt("precision",6));int y=0,x=0;
    while(p[0]<s.length()){
     y+=read(s,p);x+=read(s,p);if(coords.size()>100000)throw new JSONException("size");
     coords.add(new double[]{y/scale,x/scale});
    }
   }
   if(coords.size()<2||vehicles==0)throw new JSONException("No transit");
   lat=new double[coords.size()];lon=new double[lat.length];
   for(int i=0;i<lat.length;i++){lat[i]=coords.get(i)[0];lon[i]=coords.get(i)[1];}
   changes=Math.max(0,vehicles-1);summary=duration+" · "+(changes==0?"Directo":changes==1?"1 transbordo":changes+" transbordos");detail=info.toString();return;
  }
  JSONArray points=json.getJSONObject("geometry").getJSONArray("coordinates");int n=points.length();
  if(n<2||n>90000)throw new JSONException("size");
  Route r=guidance=new Route();r.mode=mode;r.seconds=json.getInt("duration");r.online=true;
  lat=r.lat=new double[n];lon=r.lon=new double[n];r.dist=new double[n];r.instructions=new String[n];r.limits=new int[n];
  for(int i=0;i<n;i++){
   JSONArray pair=points.getJSONArray(i);lon[i]=pair.getDouble(0);lat[i]=pair.getDouble(1);
   if(!(Math.abs(lat[i])<85&&Math.abs(lon[i])<=180))throw new JSONException("coordinates");
   if(i>0)r.dist[i]=r.dist[i-1]+Math.hypot((lat[i]-lat[i-1])*111195,(lon[i]-lon[i-1])*111195*Math.cos(Math.toRadians(lat[i])));
  }
  int cursor=0;
  JSONArray legs=json.getJSONArray("legs");
  for(int k=0;k<legs.length();k++){
   JSONArray steps=legs.getJSONObject(k).getJSONArray("steps");
   for(int j=0;j<steps.length();j++){
    JSONObject step=steps.getJSONObject(j),m=step.getJSONObject("maneuver");JSONArray loc=m.getJSONArray("location");
    double y=loc.getDouble(1),x=loc.getDouble(0);int idx=cursor;
    while(idx<n&&(Math.abs(y-lat[idx])>0.000002||Math.abs(x-lon[idx])>0.000002))idx++;
    if(idx==n)continue;cursor=idx;
    String mod=m.optString("modifier"),type=m.optString("type"),name=step.optString("name");
    String instruction=mod.contains("left")?"Gira a la izquierda":mod.contains("right")?"Gira a la derecha":mod.equals("uturn")?"Cambio de sentido":"Continúa";
    if(type.equals("roundabout")||type.equals("rotary"))instruction=m.has("exit")?"Rotonda, salida "+m.optInt("exit"):"Entra en la rotonda";
    if(type.equals("depart"))instruction="Sal";
    if(type.equals("arrive"))instruction="Llegada";
    r.instructions[idx]=instruction+(name.isEmpty()?"":" · "+name);
   }
  }
  r.instructions[n-1]="Llegada al destino";
  summary=duration+" · "+meters(json.getDouble("distance"));
 }
}

package com.buddyapps.appandroid;
import java.io.*;import java.time.*;import static com.buddyapps.appandroid.Network.*;
class Check{
 public static void main(String[] args)throws Exception{
 for(String name:args){
 if(name.equals("renfe")){
  File regional=new File("renfe-regional-check.zip");
  try{
   Network.filterRenfe(new File("renfe-check.zip"),regional);
   Network n=new Network(regional);
   assert n.stops.size()>10&&n.stops.size()<200;
   assert n.trips.size()>100&&n.trips.size()<20000;
   assert n.traces.size()>0&&n.traces.size()<100;
   Stop from=n.stops.get("65000"),to=n.stops.get("64100");
   java.util.List<Ride> rides=n.find(from,to,LocalDateTime.parse("2026-12-23T09:00").atZone(TZ),false);
   System.out.println("Renfe regional: "+n.stops.size()+" stops, "+n.trips.size()+" trips, "+rides.size()+" Valencia-Nord to Xàtiva options");
   assert !rides.isEmpty();
  }finally{regional.delete();}
  continue;
 }
 Network n=new Network(new File(name+".zip"));System.out.println(n.stops.size()+" "+n.trips.size());
 assert n.traces.size()==(name.equals("metro")?20:209);assert !n.byLine.isEmpty();for(Trace t:n.traces.values()){assert t.count>=4;for(int k=0;k<t.count;k++)assert t.xy[k]>0&&t.xy[k]<1;}
 ZonedDateTime d=LocalDateTime.parse("2026-12-23T09:00").atZone(TZ);
 if(name.equals("metro")){
 Stop a=n.stops.values().stream().filter(s->s.name.equals("Aeroport")).findFirst().get(),b=n.stops.values().stream().filter(s->s.name.equals("Xàtiva")).findFirst().get();
 Ride r=n.find(a,b,d,false).get(0);System.out.println(clock(r.start)+" "+clock(r.end));assert clock(r.start).equals("09:06")&&clock(r.end).equals("09:27");assert n.find(a,b,d,true).get(0).end<=d.toEpochSecond();
 for(String pair:new String[]{"17-71","44-71","71-96","67-96","30-91","180-70","42-71"}){String[] ids=pair.split("-");Stop u=n.stops.get(ids[0]),v=n.stops.get(ids[1]);java.util.List<Ride> direct=n.find(u,v,d,false),via=n.changes(u,v,d,6);System.out.println(u.name+" -> "+v.name+" "+(direct.isEmpty()?"—":clock(direct.get(0).start))+" cambio "+(via.isEmpty()?"—":clock(via.get(0).start)));for(Ride x:via)assert x.next.start-x.end>=360&&x.t.calls.get(x.j).stop==x.next.t.calls.get(x.next.i).stop;}
 assert n.find(a,b,d.plusYears(10),false).isEmpty();assert zero(LocalDate.parse("2026-03-29"))-zero(LocalDate.parse("2026-03-28"))==82800;
 try{new Network(new File("Check.java"));throw new AssertionError();}catch(IOException expected){}
 }else System.out.println(n.find(n.stops.get("3781"),null,d,false).size());
 assert sec("25:10:00")==90600;assert norm("XÀTIVA").equals("xativa");
 }}}

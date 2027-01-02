package com.buddyapps.appandroid;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
/** Small per-device courtesy limit. Not an exemption from aggregate service policy. */
final class RouteServicePolicy {
 static final long DAY=86_400_000L,MINUTE=60_000L;
 static final int TRANSIT_DAILY=60;
 static long window(long now,long start){return start<=0||now<start||now-start>=DAY?now:start;}
 static int tally(long now,long start,int count){return window(now,start)!=start?0:Math.max(0,count);}
 static boolean allowed(long now,long start,int count,long blockedUntil,boolean transit){
  return now>=blockedUntil&&(!transit||tally(now,start,count)<TRANSIT_DAILY);
 }
 static long retryUntil(long now,String value){
  long delay=MINUTE;
  if(value!=null)try{
   long seconds=Long.parseLong(value.trim());
   delay=seconds>Long.MAX_VALUE/1000L?Long.MAX_VALUE:Math.max(0,seconds)*1000L;
  }catch(Exception e){try{delay=ZonedDateTime.parse(value.trim(),DateTimeFormatter.RFC_1123_DATE_TIME).toInstant().toEpochMilli()-now;}catch(Exception ignored){}}
  delay=Math.max(MINUTE,delay);return delay>Long.MAX_VALUE-now?Long.MAX_VALUE:now+delay;
 }
 static String userAgent(String version){return "MouVLC/"+(version==null?"unknown":version)+" (Android; https://github.com/KoalaSan/MouVLC)";}
}

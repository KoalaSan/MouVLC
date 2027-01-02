package com.buddyapps.appandroid;
/** Pure policy for fresh GPS, truthful arrival state and offline-first itineraries. */
final class GpsPolicy {
 static boolean accepts(double lat,double lon,double accuracy,long age,long maxAge,double maxAccuracy){
  return Double.isFinite(lat)&&Double.isFinite(lon)&&Double.isFinite(accuracy)&&lat>=-90&&lat<=90&&lon>=-180&&lon<=180&&accuracy>=0&&accuracy<=maxAccuracy&&age>=-1000&&age<=maxAge;
 }
 static boolean arrived(double remaining,double accuracy){return Double.isFinite(remaining)&&Double.isFinite(accuracy)&&remaining<18&&accuracy>=0&&accuracy<22;}
 static boolean onlineTransit(boolean requested,boolean cached,boolean outsideGraph,boolean downloadedArea){return requested||!cached&&(outsideGraph||downloadedArea);}
 static long accessSeconds(long routedSeconds,double directMeters){return routedSeconds>=0?routedSeconds+60:Math.ceil(Math.max(0,directMeters))>=Long.MAX_VALUE-60?Long.MAX_VALUE:(long)Math.ceil(Math.max(0,directMeters))+60;}
}

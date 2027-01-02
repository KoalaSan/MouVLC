package com.buddyapps.appandroid;
public final class GpsPolicyTest{
 public static void main(String[] args){
  assert GpsPolicy.accepts(39.47,-.38,8,2,15000,1000);
  assert !GpsPolicy.accepts(39.47,-.38,8,15001,15000,1000);
  assert !GpsPolicy.accepts(39.47,-.38,8,-2000,15000,1000);
  assert !GpsPolicy.accepts(Double.NaN,0,8,0,15000,1000);
  assert !GpsPolicy.accepts(91,0,8,0,15000,1000);
  assert !GpsPolicy.accepts(39.47,-.38,Double.NaN,0,15000,1000);
  assert !GpsPolicy.accepts(39.47,-.38,50,0,6000,35);
  assert GpsPolicy.arrived(17,21);
  assert !GpsPolicy.arrived(18,21);
  assert !GpsPolicy.arrived(17,22);
  assert !GpsPolicy.onlineTransit(false,true,true,true);
  assert GpsPolicy.onlineTransit(true,true,false,false);
  assert GpsPolicy.onlineTransit(false,false,false,true);
  assert !GpsPolicy.onlineTransit(false,false,false,false);
  assert GpsPolicy.accessSeconds(-1,500)==560;
  assert GpsPolicy.accessSeconds(300,500)==360;
  System.out.println("GPS policy OK");
 }
}

package com.buddyapps.appandroid;
class RouteServicePolicyTest{
 public static void main(String[] args){
  long now=1700000000000L;
  assert RouteServicePolicy.allowed(now,now,59,0,true);
  assert !RouteServicePolicy.allowed(now,now,60,0,true);
  assert RouteServicePolicy.allowed(now,now-RouteServicePolicy.DAY,60,0,true);
  assert !RouteServicePolicy.allowed(now,now,0,now+1,false);
  assert RouteServicePolicy.retryUntil(now,"120")==now+120000L;
  assert RouteServicePolicy.retryUntil(now,"nonsense")==now+60000L;
  assert RouteServicePolicy.retryUntil(now,"0")==now+60000L;
  assert RouteServicePolicy.retryUntil(now,"99999999999999999")==Long.MAX_VALUE;
  assert RouteServicePolicy.userAgent("2.0.2").startsWith("MouVLC/2.0.2");
  System.out.println("PASS per-device courtesy cap, Retry-After, versioned UA");
 }
}

package com.buddyapps.appandroid;
public final class UpdatePolicyTest {
 static void check(boolean b){if(!b)throw new AssertionError();}
 static void reject(Runnable r){try{r.run();throw new AssertionError("Expected rejects");}catch(IllegalArgumentException expected){}}
 public static void main(String[] args){
  check(UpdatePolicy.allowed(UpdatePolicy.API,false));
  String tag="v2.0.1",apk="MouVLC-v2.0.1.apk",hash=new String(new char[64]).replace('\0','a');
  check(UpdatePolicy.allowed(UpdatePolicy.assetUrl(tag,apk),true));
  check(UpdatePolicy.allowed("https://release-assets.githubusercontent.com/github-production-release-asset-2e65be/test?key=1",true));
  for(String u:new String[]{"http://github.com/KoalaSan/MouVLC/releases/download/v2.0.1/MouVLC.apk","https://evil.example/","https://github.com.evil.example/KoalaSan/MouVLC/releases/download/v2.0.1/MouVLC.apk","https://github.com/other/MouVLC/releases/download/v2.0.1/MouVLC.apk","https://github.com/KoalaSan/MouVLC/releases/download/v2.0.1/../MouVLC.apk","https://github.com@evil.example/","https://github.com:443/KoalaSan/MouVLC/releases/download/v2.0.1/MouVLC.apk"})check(!UpdatePolicy.allowed(u,true));
  UpdatePolicy.metadata(UpdatePolicy.PACKAGE,28,"2.0.1",tag,apk,hash,27);
  reject(()->UpdatePolicy.metadata(UpdatePolicy.PACKAGE,27,"2.0.1",tag,apk,hash,27));
  reject(()->UpdatePolicy.metadata("com.buddyapps.appandroid",28,"2.0.1",tag,apk,hash,27));
  reject(()->UpdatePolicy.metadata(UpdatePolicy.PACKAGE,28,"2.0.1-beta",tag,apk,hash,27));
  reject(()->UpdatePolicy.metadata(UpdatePolicy.PACKAGE,28,"2.0.1",tag,"../MouVLC.apk",hash,27));
  reject(()->UpdatePolicy.metadata(UpdatePolicy.PACKAGE,28,"2.0.1",tag,apk,"bogus",27));
  check(UpdatePolicy.sameSigners(new byte[][]{{1},{2}},new byte[][]{{2},{1}}));
  check(!UpdatePolicy.sameSigners(new byte[][]{{1}},new byte[][]{{2}}));
  check(!UpdatePolicy.sameSigners(new byte[][]{{1},{1}},new byte[][]{{1},{2}}));
  check(!UpdatePolicy.sameSigners(null,new byte[][]{{1}}));
  check(UpdatePolicy.shouldCheck(false,100000,0));check(!UpdatePolicy.shouldCheck(false,100000,99999));check(UpdatePolicy.shouldCheck(true,100000,99999));
  check(!UpdatePolicy.shouldPrompt(false,100000,29,29,99999));check(UpdatePolicy.shouldPrompt(true,100000,29,29,99999));check(UpdatePolicy.shouldPrompt(false,100000,30,29,99999));check(UpdatePolicy.shouldPrompt(false,21600100,29,29,100));
  check(UpdatePolicy.percent(50,100)==50&&UpdatePolicy.percent(101,100)==100&&UpdatePolicy.percent(-2,100)==0&&UpdatePolicy.percent(1,0)==0);
  System.out.println("UpdatePolicy: all checks OK");
 }
}

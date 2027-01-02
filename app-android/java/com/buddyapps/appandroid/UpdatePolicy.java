package com.buddyapps.appandroid;

import java.net.URI;
import java.security.MessageDigest;

import java.util.Locale;
import java.util.regex.Pattern;

/** Pure Java trust policy, independently testable without Android. */
final class UpdatePolicy {
 static final String REPO="KoalaSan/MouVLC", PACKAGE="es.koalasan.mouvlc";
 static final String API="https://api.github.com/repos/"+REPO+"/releases/latest";
 static final long MAX_APK=256L*1024*1024;
 static final Pattern VERSION=Pattern.compile("[0-9]+(?:\\.[0-9]+){1,3}");
 static final Pattern HASH=Pattern.compile("[0-9a-f]{64}");
 static final Pattern ASSET=Pattern.compile("[A-Za-z0-9][A-Za-z0-9._-]{0,100}\\.apk");
 static void require(boolean valid,String message){if(!valid)throw new IllegalArgumentException(message);}
 static String assetUrl(String tag,String name){
  require(tag.startsWith("v")&&VERSION.matcher(tag.substring(1)).matches(),"Etiqueta no estable");
  require("update.json".equals(name)||ASSET.matcher(name).matches(),"Nombre de archivo no permitido");
  return "https://github.com/"+REPO+"/releases/download/"+tag+"/"+name;
 }
 static boolean allowed(String url,boolean asset){
  try{
   URI u=new URI(url);
   if(!"https".equals(u.getScheme())||u.getUserInfo()!=null||u.getPort()!=-1||u.getFragment()!=null)return false;
   String h=u.getHost();
   if("api.github.com".equals(h))return !asset&&API.equals(url);
   if(!asset)return false;
   if("github.com".equals(h))return u.getRawQuery()==null&&u.getRawPath().matches("/KoalaSan/MouVLC/releases/download/v[0-9]+(?:\\.[0-9]+){1,3}/(?:update\\.json|[A-Za-z0-9][A-Za-z0-9._-]{0,100}\\.apk)");
   return "release-assets.githubusercontent.com".equals(h)||"objects.githubusercontent.com".equals(h);
  }catch(Exception e){return false;}
 }
 static void metadata(String pkg,long code,String version,String tag,String apk,String sha,long installed){
  require(PACKAGE.equals(pkg),"Paquete incorrecto");
  require(code>installed&&code<=Integer.MAX_VALUE,"Versión no superior");
  require(VERSION.matcher(version).matches()&&("v"+version).equals(tag),"Versión no estable");
  require(ASSET.matcher(apk).matches()&&HASH.matcher(sha).matches(),"Metadatos no válidos");
 }
 static boolean sameSigners(byte[][] installed,byte[][] incoming){
  if(installed==null||incoming==null||installed.length==0||installed.length!=incoming.length)return false;
  boolean[] used=new boolean[incoming.length];
  for(byte[] cert:installed){
   if(cert==null||cert.length==0)return false;
   boolean found=false;
   for(int i=0;i<incoming.length;i++)if(!used[i]&&incoming[i]!=null&&MessageDigest.isEqual(cert,incoming[i])){used[i]=true;found=true;break;}
   if(!found)return false;
  }
  return true;
 }
 static String hex(byte[] value){
  StringBuilder out=new StringBuilder();for(byte b:value)out.append(String.format(Locale.ROOT,"%02x",b&255));return out.toString();
 }
 static boolean shouldCheck(boolean manual,long now,long last){return manual||last<=0||now<last||now-last>=90000L;}
 static boolean shouldPrompt(boolean manual,long now,long version,long dismissed,long time){return manual||version!=dismissed||time<=0||now<time||now-time>=21600000L;}
 static int percent(long bytes,long total){return total<=0?0:(int)(Math.min(Math.max(0L,bytes),total)*100.0/total);}
 private UpdatePolicy(){}
}

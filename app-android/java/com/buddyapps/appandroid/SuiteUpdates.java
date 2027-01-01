package com.buddyapps.appandroid;

import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.widget.Toast;
import org.json.*;
import java.io.*;
import java.net.*;
import java.security.MessageDigest;
import java.util.concurrent.*;
import javax.net.ssl.HttpsURLConnection;

/** GitHub stable channel. Automatic checks are silent, installs always explicit. */
final class SuiteUpdates {
 private static final long DAY=24*60*60*1000L;
 private static final ExecutorService WORK=Executors.newSingleThreadExecutor();
 private static boolean busy;
 private final MainActivity a;
 private final Context app;
 private final SharedPreferences prefs;
 private final long installed;
 private final String current;
 private static final class Release {
  final String tag,version,apk,sha;final long code,bytes;
  Release(String tag,String version,String apk,String sha,long code,long bytes){this.tag=tag;this.version=version;this.apk=apk;this.sha=sha;this.code=code;this.bytes=bytes;}
 }
 SuiteUpdates(MainActivity a){
  this.a=a;app=a.getApplicationContext();prefs=app.getSharedPreferences("suite-updates",0);
  long code=-1;String version="";
  try{PackageInfo p=app.getPackageManager().getPackageInfo(app.getPackageName(),0);code=version(p);version=p.versionName;}catch(Exception ignored){}
  installed=code;current=version;
 }
 private static long version(PackageInfo p){return Build.VERSION.SDK_INT>=28?p.getLongVersionCode():p.versionCode;}
 private boolean ready(){return !a.isFinishing()&&!a.isDestroyed()&&a.resumed&&!Guide.active;}
 private boolean channel(){return UpdatePolicy.PACKAGE.equals(app.getPackageName())&&installed>0;}
 String label(){String available=prefs.getString("available","");return available.isEmpty()?"Actualizaciones de la app":"Actualización disponible · "+available;}
 void automatic(){
  if(!ready()||!channel()||!prefs.getBoolean("automatic",true)||busy)return;
  long now=System.currentTimeMillis(),last=prefs.getLong("attempt",0);
  if(last<=now&&now-last<DAY)return;
  check(false);
 }
 void show(){
  if(!ready()){toast("Finaliza la navegación antes de actualizar.");return;}
  if(!channel()){new AlertDialog.Builder(a).setTitle("Actualizaciones de MouVLC").setMessage("Versión de prueba independiente. El canal estable se ofrece en la versión firmada de producción.").setPositiveButton("Cerrar",null).show();return;}
  boolean auto=prefs.getBoolean("automatic",true);
  new AlertDialog.Builder(a).setTitle("Actualizaciones de MouVLC")
   .setMessage("Versión instalada: "+current+"\nCanal estable: KoalaSan/MouVLC\n"+label()+"\n\nLa descarga y la instalación requieren tu autorización.")
   .setPositiveButton("Buscar actualización",(d,i)->check(true))
   .setNeutralButton(auto?"Desactivar búsqueda automática":"Activar búsqueda automática",(d,i)->{prefs.edit().putBoolean("automatic",!auto).apply();show();})
   .setNegativeButton("Cerrar",null).show();
 }
 private void check(boolean manual){
  if(!ready()||!channel())return;
  if(busy){if(manual)toast("Hay una comprobación en curso.");return;}
  busy=true;prefs.edit().putLong("attempt",System.currentTimeMillis()).apply();
  if(manual)toast("Buscando versiones estables…");
  WORK.execute(()->{
   Release found=null;String error=null;
   try{found=latest();}catch(Exception e){error="No se pudo verificar la actualización. Comprueba Internet e inténtalo más tarde.";}
   Release result=found;String failure=error;
   if(failure==null)prefs.edit().putString("available",result==null?"":result.version).apply();
   a.runOnUiThread(()->{
    busy=false;
    // Automatic checks never display dialogs, notifications, or start downloads.
    if(!manual||!ready())return;
    if(failure!=null)toast(failure);
    else if(result==null)toast("MouVLC está al día.");
    else new AlertDialog.Builder(a).setTitle("MouVLC "+result.version)
     .setMessage("Descargar "+((result.bytes+1048575)/1048576)+" MB desde GitHub. Se verifican el archivo y la firma de la aplicación antes de abrir el instalador de Android.")
     .setPositiveButton("Descargar",(d,i)->download(result)).setNegativeButton("Ahora no",null).show();
   });
  });
 }
 private Release latest()throws Exception{
  byte[] bytes=read(UpdatePolicy.API,false,1024*1024,true);if(bytes==null)return null;
  JSONObject release=new JSONObject(new String(bytes,java.nio.charset.StandardCharsets.UTF_8));
  if(release.optBoolean("draft",true)||release.optBoolean("prerelease",true))throw new IOException("Non-stable");
  String tag=release.getString("tag_name");
  JSONArray assets=release.getJSONArray("assets");
  JSONObject meta=asset(assets,"update.json",tag,65536);
  JSONObject m=new JSONObject(new String(read(meta.getString("browser_download_url"),true,65536,false),java.nio.charset.StandardCharsets.UTF_8));
  long code=m.getLong("versionCode");
  if(!UpdatePolicy.PACKAGE.equals(m.getString("packageName")))throw new IOException("Package");
  if(code<=installed)return null;
  String v=m.getString("versionName"),apk=m.getString("apkName"),sha=m.getString("sha256");
  UpdatePolicy.metadata(m.getString("packageName"),code,v,tag,apk,sha,installed);
  JSONObject file=asset(assets,apk,tag,UpdatePolicy.MAX_APK);
  return new Release(tag,v,apk,sha,code,file.getLong("size"));
 }
 private static JSONObject asset(JSONArray list,String name,String tag,long max)throws Exception{
  JSONObject match=null;
  for(int i=0;i<list.length();i++){JSONObject j=list.getJSONObject(i);if(name.equals(j.getString("name"))){if(match!=null)throw new IOException("Duplicate asset");match=j;}}
  if(match==null||!"uploaded".equals(match.getString("state"))||match.getLong("size")<=0||match.getLong("size")>max||
     !UpdatePolicy.assetUrl(tag,name).equals(match.getString("browser_download_url")))throw new IOException("Invalid asset");
  return match;
 }
 private static HttpsURLConnection connect(String initial,boolean asset,boolean notFound)throws Exception{
  String next=initial;
  for(int n=0;n<6;n++){
   if(!UpdatePolicy.allowed(next,asset))throw new IOException("Invalid URL");
   HttpsURLConnection c=(HttpsURLConnection)new URL(next).openConnection();
   c.setConnectTimeout(12000);c.setReadTimeout(20000);c.setInstanceFollowRedirects(false);
   c.setRequestProperty("User-Agent","MouVLC-Updater");c.setRequestProperty("Accept-Encoding","identity");
   if(!asset)c.setRequestProperty("Accept","application/vnd.github+json");
   int status=c.getResponseCode();
   if(status==200)return c;
   if(status==404&&notFound){c.disconnect();return null;}
   String redirect=c.getHeaderField("Location");c.disconnect();
   if(!asset||!(status==301||status==302||status==303||status==307||status==308)||redirect==null)throw new IOException("HTTP "+status);
   next=new URL(new URL(next),redirect).toString();
  }
  throw new IOException("Redirect limit");
 }
 private static byte[] read(String url,boolean asset,int max,boolean notFound)throws Exception{
  HttpsURLConnection c=connect(url,asset,notFound);if(c==null)return null;
  try(InputStream in=c.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream()){
   byte[] buf=new byte[8192];int count,n=0;while((count=in.read(buf))!=-1){n+=count;if(n>max)throw new IOException("Too large");out.write(buf,0,count);}return out.toByteArray();
  }finally{c.disconnect();}
 }
 private void download(Release r){
  if(!ready()||busy)return;
  if(!app.getPackageManager().canRequestPackageInstalls()){
   new AlertDialog.Builder(a).setTitle("Permiso de instalación")
    .setMessage("Android necesita que autorices a MouVLC a instalar sus propias actualizaciones. Tras activarlo, vuelve a buscar la actualización.")
    .setPositiveButton("Abrir permiso",(d,i)->{if(ready())try{a.startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,Uri.parse("package:"+app.getPackageName())));}catch(Exception e){toast("No se pudo abrir el permiso.");}})
    .setNegativeButton("Cancelar",null).show();return;
  }
  busy=true;toast("Descargando y verificando…");
  WORK.execute(()->{
   File target=UpdateFileProvider.file(app),temp=new File(target.getParentFile(),"download.part");boolean ok=false;
   try{
    if(!target.getParentFile().isDirectory()&&!target.getParentFile().mkdirs())throw new IOException("Cache");
    if(target.exists()&&!target.delete())throw new IOException("Cache");
    MessageDigest digest=MessageDigest.getInstance("SHA-256");long n=0;
    HttpsURLConnection c=connect(UpdatePolicy.assetUrl(r.tag,r.apk),true,false);
    try(InputStream in=c.getInputStream();FileOutputStream out=new FileOutputStream(temp)){
     byte[] buf=new byte[32768];int count;
     while((count=in.read(buf))!=-1){n+=count;if(n>r.bytes||n>UpdatePolicy.MAX_APK)throw new IOException("Size");digest.update(buf,0,count);out.write(buf,0,count);}
     out.getFD().sync();
    }finally{c.disconnect();}
    if(n!=r.bytes||!r.sha.equals(UpdatePolicy.hex(digest.digest())))throw new IOException("Digest");
    verify(temp,r);if(!temp.renameTo(target))throw new IOException("Cache move");ok=true;
   }catch(Exception ignored){}finally{temp.delete();}
   boolean good=ok;a.runOnUiThread(()->{
    busy=false;if(!good){if(ready())toast("El archivo no supera la verificación. No se instalará.");return;}
    if(!ready()){target.delete();return;}
    new AlertDialog.Builder(a).setTitle("Actualización verificada").setMessage("La firma, el paquete, la versión y el SHA-256 coinciden. Android te pedirá confirmar la instalación.")
     .setPositiveButton("Instalar",(d,i)->install(target,r)).setNegativeButton("Ahora no",(d,i)->target.delete()).show();
   });
  });
 }
 @SuppressWarnings("deprecation") private void verify(File f,Release r)throws Exception{
  PackageManager pm=app.getPackageManager();int flags=Build.VERSION.SDK_INT>=28?PackageManager.GET_SIGNING_CERTIFICATES:PackageManager.GET_SIGNATURES;
  PackageInfo old=pm.getPackageInfo(app.getPackageName(),flags),incoming=pm.getPackageArchiveInfo(f.getAbsolutePath(),flags);
  if(incoming==null||!app.getPackageName().equals(incoming.packageName)||version(incoming)!=r.code||version(incoming)<=version(old)||!r.version.equals(incoming.versionName)||!UpdatePolicy.sameSigners(signers(old),signers(incoming)))throw new SecurityException("APK identity");
 }
 @SuppressWarnings("deprecation") private static byte[][] signers(PackageInfo p){
  Signature[] s=Build.VERSION.SDK_INT>=28?(p.signingInfo==null?null:p.signingInfo.getApkContentsSigners()):p.signatures;
  if(s==null)return null;byte[][] out=new byte[s.length][];for(int i=0;i<s.length;i++)out[i]=s[i].toByteArray();return out;
 }
 private void install(File f,Release r){
  if(!ready()||busy||!app.getPackageManager().canRequestPackageInstalls()){f.delete();toast("Instalación aplazada. Finaliza la navegación y comprueba el permiso.");return;}
  busy=true;WORK.execute(()->{
   boolean verified=false;
   try{MessageDigest d=MessageDigest.getInstance("SHA-256");long n=0;try(InputStream in=new FileInputStream(f)){byte[] b=new byte[32768];int k;while((k=in.read(b))!=-1){n+=k;if(n>r.bytes)throw new IOException("Size");d.update(b,0,k);}}if(n==r.bytes&&r.sha.equals(UpdatePolicy.hex(d.digest()))){verify(f,r);verified=true;}}catch(Exception ignored){}
   boolean valid=verified;a.runOnUiThread(()->{
    busy=false;
    if(!ready()||!valid){f.delete();if(ready())toast("Verificación fallida.");return;}
    try{
     Uri uri=UpdateFileProvider.uri(app);
     Intent install=new Intent(Intent.ACTION_VIEW).setDataAndType(uri,"application/vnd.android.package-archive").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
     install.setClipData(ClipData.newRawUri("MouVLC update",uri));
     a.startActivity(install);
    }catch(Exception e){f.delete();toast("Android no pudo abrir el instalador.");}
   });
  });
 }
 private void toast(String text){if(!a.isDestroyed()&&!a.isFinishing())Toast.makeText(a,text,Toast.LENGTH_LONG).show();}
}

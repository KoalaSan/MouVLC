package com.buddyapps.appandroid;

import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.widget.*;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import org.json.*;
import java.io.*;
import java.net.*;
import java.security.MessageDigest;
import java.util.concurrent.*;
import javax.net.ssl.HttpsURLConnection;

/** Stable GitHub channel with a real, foreground-only update panel; installation is always explicit. */
final class SuiteUpdates {
 private static final ExecutorService WORK=Executors.newSingleThreadExecutor();
 private static boolean busy;
 private final MainActivity a;
 private final Context app;
 private final SharedPreferences prefs;
 private final long installed;
 private final String current;
 private Dialog panel; private LinearLayout content; private Release offered; private TextView progressLabel; private ProgressBar progress;
 private boolean snoozeOnDismiss,downloadActive;
 private volatile boolean cancelRequested;private volatile HttpsURLConnection downloadConnection;
 private TextView speedLabel,heroState,sheetTitle;private long downloadStartedAt;

 private static final class Release {
  final String tag,version,apk,sha,notes;final long code,bytes;
  Release(String tag,String version,String apk,String sha,long code,long bytes,String notes){this.tag=tag;this.version=version;this.apk=apk;this.sha=sha;this.code=code;this.bytes=bytes;this.notes=notes;}
 }
 SuiteUpdates(MainActivity a){
  this.a=a;app=a.getApplicationContext();prefs=app.getSharedPreferences("suite-updates",0);
  long code=-1;String version="";
  try{PackageInfo p=app.getPackageManager().getPackageInfo(app.getPackageName(),0);code=version(p);version=p.versionName;}catch(Exception ignored){}
  installed=code;current=version;
  if(prefs.getLong("available_code",Long.MAX_VALUE)<=installed||current!=null&&current.equals(prefs.getString("available","")))prefs.edit().remove("available").remove("available_code").apply();
 }
 private static long version(PackageInfo p){return Build.VERSION.SDK_INT>=28?p.getLongVersionCode():p.versionCode;}
 private boolean ready(){return !a.isFinishing()&&!a.isDestroyed()&&a.resumed&&!Guide.active&&!a.onboardingActive&&!a.diagnosticOfferActive&&a.launchOverlay==null;}
 private boolean channel(){return UpdatePolicy.PACKAGE.equals(app.getPackageName())&&installed>0;}
 private String t(String es,String en,String ca){return SettingsPanel.tr(a,es,en,ca);}
 String label(){String available=prefs.getString("available","");return available.isEmpty()?t("Actualizaciones de la app","App updates","Actualitzacions de l'aplicació"):t("Actualización disponible · ","Update available · ","Actualització disponible · ")+available;}
 private int d(int n){return a.dp(n);}
 private TextView text(String value,int sp,boolean bold){
  TextView v=new TextView(a);v.setText(value);v.setTextColor(a.dark?0xffe7eee8:0xff19251f);v.setTextSize(sp);
  v.setTypeface(Typeface.create(bold?"sans-serif-medium":"sans-serif",Typeface.NORMAL));v.setPadding(0,d(4),0,d(4));return v;
 }
 private void snooze(Release r){if(r!=null)prefs.edit().putLong("dismissed_version",r.code).putLong("dismissed_at",System.currentTimeMillis()).apply();}
 private void cancelDownload(){if(downloadActive&&!cancelRequested){cancelRequested=true;HttpsURLConnection c=downloadConnection;if(c!=null)new Thread(c::disconnect,"MouVLC-update-cancel").start();}}
 void detach(){cancelDownload();snoozeOnDismiss=false;if(panel!=null){Dialog d=panel;panel=null;d.dismiss();}offered=null;progressLabel=null;progress=null;speedLabel=null;heroState=null;sheetTitle=null;}
 private void sheet(String title,Release r,boolean dismissSnoozes){
  detach();offered=r;snoozeOnDismiss=dismissSnoozes;
  Dialog dialog=new Dialog(a);panel=dialog;dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
  LinearLayout root=new LinearLayout(a);root.setOrientation(LinearLayout.VERTICAL);
  GradientDrawable bg=new GradientDrawable();bg.setColor(a.dark?0xff18231d:0xfff5f8f5);float corner=d(26);bg.setCornerRadii(new float[]{corner,corner,corner,corner,0,0,0,0});root.setBackground(bg);
  LinearLayout head=new LinearLayout(a);head.setOrientation(LinearLayout.VERTICAL);head.setPadding(d(20),d(12),d(20),d(4));
  View handle=new View(a);handle.setBackground(a.shape(a.dark?0xffb5c7be:0xff4a5b52,3));LinearLayout.LayoutParams hp=new LinearLayout.LayoutParams(d(38),d(4));hp.gravity=Gravity.CENTER;head.addView(handle,hp);
  TextView heading=text(title,23,true);sheetTitle=heading;heading.setPadding(0,d(12),0,d(8));head.addView(heading);root.addView(head,-1,-2);
  ScrollView scroll=new ScrollView(a);content=new LinearLayout(a);content.setOrientation(LinearLayout.VERTICAL);content.setPadding(d(20),0,d(20),d(20));scroll.addView(content,-1,-2);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
  dialog.setContentView(root);dialog.setOnDismissListener(x->{if(panel==dialog){if(snoozeOnDismiss)snooze(offered);cancelDownload();panel=null;offered=null;progressLabel=null;progress=null;speedLabel=null;}});
  Window w=dialog.getWindow();if(w!=null){w.setBackgroundDrawableResource(android.R.color.transparent);w.setGravity(Gravity.BOTTOM);w.setDimAmount(.35f);}
  dialog.show();if(w!=null)w.setLayout(Math.min(a.getResources().getDisplayMetrics().widthPixels,d(640)),Math.min(a.getResources().getDisplayMetrics().heightPixels*4/5,d(620)));
 }
 private void line(String value,int sp,boolean bold){content.addView(text(value,sp,bold),-1,-2);}
 private String timestamp(long millis){
  if(millis<=0)return t("Aún no comprobada","Not checked yet","Encara no comprovada");
  return java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.SHORT,java.text.DateFormat.SHORT,a.getResources().getConfiguration().getLocales().get(0)).format(new java.util.Date(millis));
 }
 private void hero(String state,Release r,String detail){
  LinearLayout box=new LinearLayout(a);box.setOrientation(LinearLayout.VERTICAL);box.setPadding(d(14),d(12),d(14),d(12));box.setBackground(a.shape(a.dark?0xff263c30:0xffe6f4ea,24));
  LinearLayout badge=new LinearLayout(a);badge.setGravity(Gravity.CENTER_VERTICAL);
  ImageView icon=new ImageView(a);icon.setImageResource(R.mipmap.mouvlc_nocturne);icon.setContentDescription("MouVLC");badge.addView(icon,d(58),d(58));
  LinearLayout labels=new LinearLayout(a);labels.setOrientation(LinearLayout.VERTICAL);labels.setPadding(d(12),0,0,0);
  TextView name=text("MouVLC",20,true);labels.addView(name);
  TextView status=text(state,14,true);heroState=status;status.setTextColor(a.dark?0xffe1c2ff:0xff6d458b);labels.addView(status);
  badge.addView(labels,new LinearLayout.LayoutParams(0,-2,1));box.addView(badge,-1,-2);
  TextView versions=text(r==null?current+" · "+installed:current+" → "+r.version,24,true);box.addView(versions);
  if(r!=null)box.addView(text(t("Compilación ","Build ","Compilació ")+r.code+" · "+r.bytes+" bytes",13,false));
  box.addView(text("KoalaSan/MouVLC · "+t("Canal estable de GitHub","Stable GitHub channel","Canal estable de GitHub"),13,false));
  if(detail!=null&&!detail.isEmpty())box.addView(text(detail,14,false));
  LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=d(9);content.addView(box,lp);
 }
 private String speed(long bytes,long millis){
  if(bytes<=0||millis<250)return t("Calculando velocidad…","Calculating speed…","Calculant velocitat…");
  double bps=bytes*1000.0/Math.max(1,millis);
  String amount=bps>=1048576?String.format(java.util.Locale.ROOT,"%.1f MiB/s",bps/1048576):bps>=1024?String.format(java.util.Locale.ROOT,"%.1f KiB/s",bps/1024):Math.round(bps)+" B/s";
  return t("Velocidad: ","Speed: ","Velocitat: ")+amount;
 }
 private void action(String value,boolean primary,Runnable work){
  Button b=new Button(a);b.setAllCaps(false);b.setText(value);b.setTextSize(15);b.setMinHeight(d(48));
  b.setBackground(a.shape(primary?(a.dark?0xffa4efc6:0xff236b4c):(a.dark?0xff345946:0xffe7efe8),22));b.setTextColor(primary?(a.dark?0xff123325:Color.WHITE):(a.dark?0xffe7eee8:0xff19251f));
  LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=d(9);content.addView(b,lp);b.setOnClickListener(v->work.run());
 }
 void automatic(){
  if(!ready()||!channel()||!prefs.getBoolean("automatic",true)||busy||panel!=null)return;
  long now=System.currentTimeMillis(),last=prefs.getLong("attempt",0);
  if(!UpdatePolicy.shouldCheck(false,now,last))return;
  check(false);
 }
 void show(){
  if(!ready()){toast(t("Finaliza la navegación antes de actualizar.","End guidance before updating.","Finalitza la guia abans d'actualitzar."));return;}
  sheet(t("Actualizaciones de MouVLC","MouVLC updates","Actualitzacions de MouVLC"),null,false);
  hero(t("Canal de actualizaciones","App updates","Canal d’actualitzacions"),null,"");
  line(t("Versión instalada: ","Installed version: ","Versió instal·lada: ")+current,17,true);
  if(!channel()){line(t("Versión de prueba independiente. El canal estable se ofrece en la versión firmada de producción.","Independent test build. The stable channel is available on the signed production app.","Versió de prova independent. El canal estable està disponible en la versió de producció signada."),15,false);action(t("Cerrar","Close","Tancar"),false,this::detach);return;}
  Switch sw=new Switch(a);sw.setText(t("Búsqueda automática","Automatic checks","Busca automàtica"));sw.setMinHeight(d(48));sw.setTextColor(a.dark?0xffe7eee8:0xff19251f);sw.setChecked(prefs.getBoolean("automatic",true));sw.setOnCheckedChangeListener((v,on)->prefs.edit().putBoolean("automatic",on).apply());content.addView(sw,-1,-2);
  line(t("Última comprobación: ","Last check: ","Última comprovació: ")+timestamp(prefs.getLong("attempt",0)),14,false);
  String state=prefs.getString("last_result","");if("error".equals(state))line(t("La última comprobación no se pudo verificar.","The last check could not be verified.","No s’ha pogut verificar l’última comprovació."),14,false);
  else if("current".equals(state))line(t("Último resultado: al día.","Last result: up to date.","Últim resultat: al dia."),14,false);
  line(label(),14,false);action(t("Buscar actualizaciones","Check for updates","Busca actualitzacions"),true,()->check(true));action(t("Cerrar","Close","Tancar"),false,this::detach);
 }
 private void check(boolean manual){
  if(!ready()||!channel())return;
  if(busy){if(manual)toast(t("Hay una comprobación en curso.","A check is already running.","Hi ha una comprovació en curs."));return;}
  busy=true;prefs.edit().putLong("attempt",System.currentTimeMillis()).apply();
  if(manual){sheet(t("Buscando actualizaciones","Checking for updates","Buscant actualitzacions"),null,false);hero(t("Comprobando GitHub","Checking GitHub","Comprovant GitHub"),null,"");ProgressBar spin=new ProgressBar(a);content.addView(spin,d(42),d(42));line(t("Consultando GitHub…","Checking GitHub…","Consultant GitHub…"),15,false);}
  final Dialog checking=manual?panel:null;
  WORK.execute(()->{
   Release found=null;String error=null;
   try{found=latest();}catch(Exception ex){error="verify";}
   Release result=found;String failure=error;
   a.runOnUiThread(()->{
    busy=false;
    if(failure==null){prefs.edit().putString("available",result==null?"":result.version).putLong("available_code",result==null?installed:result.code).putLong("last_success",System.currentTimeMillis()).putString("last_result",result==null?"current":"available").apply();}
    else prefs.edit().putString("last_result","error").apply();
    if(!ready()||(manual&&panel!=checking))return;
    if(failure!=null){if(manual){sheet(t("No se pudo comprobar","Check failed","No s'ha pogut comprovar"),null,false);hero(t("Sin verificación","Not verified","Sense verificació"),null,"");line(t("No se pudo verificar la actualización. Comprueba tu conexión.","The update could not be verified. Check your connection.","No s'ha pogut verificar l'actualització. Comprova la connexió."),15,false);action(t("Reintentar","Retry","Reintenta"),true,()->check(true));action(t("Cerrar","Close","Tancar"),false,this::detach);}}
    else if(result==null){if(manual){sheet(t("MouVLC está al día","MouVLC is up to date","MouVLC està al dia"),null,false);hero(t("Al día","Up to date","Al dia"),null,t("Versión verificada","Verified version","Versió verificada"));action(t("Cerrar","Close","Tancar"),false,this::detach);}}
    else if(UpdatePolicy.shouldPrompt(manual,System.currentTimeMillis(),result.code,prefs.getLong("dismissed_version",-1),prefs.getLong("dismissed_at",0)))offer(result);
   });
  });
 }
 private void offer(Release r){
  if(!ready())return;
  sheet(t("Nueva actualización","Update available","Nova actualització"),r,true);
  hero(t("Disponible","Available","Disponible"),r,t("Versión estable · GitHub","Stable release · GitHub","Versió estable · GitHub"));
  line(t("Novedades","What's new","Novetats"),17,true);
  line(r.notes.trim().isEmpty()?t("Sin notas de versión.","No release notes.","Sense notes de versió."):r.notes,15,false);
  action(t("Actualizar ahora","Update now","Actualitza ara"),true,()->download(r));
  action(t("Más tarde","Later","Més tard"),false,()->{snooze(r);detach();});
 }
 private void progress(Release r,long bytes,boolean verifying){
  if(panel==null||offered!=r||progressLabel==null||progress==null)return;
  progress.setProgress(UpdatePolicy.percent(bytes,r.bytes));
  if(heroState!=null)heroState.setText(verifying?t("Verificando","Verifying","Verificant"):t("Descargando","Downloading","Descarregant"));
  if(sheetTitle!=null)sheetTitle.setText(verifying?t("Verificando actualización","Verifying update","Verificant actualització"):t("Descargando actualización","Downloading update","Descarregant actualització"));
  progressLabel.setText(verifying?t("Verificando paquete y firma…","Verifying package and signature…","Verificant paquet i firma…"):UpdatePolicy.percent(bytes,r.bytes)+"% · "+bytes+" / "+r.bytes+" bytes");
  if(speedLabel!=null)speedLabel.setText(verifying?t("Comprobando SHA-256 y certificado","Checking SHA-256 and signing certificate","Comprovant SHA-256 i certificat"):speed(bytes,android.os.SystemClock.elapsedRealtime()-downloadStartedAt));
 }
 private void rejected(Release r){
  if(!ready())return;
  sheet(t("Actualización rechazada","Update rejected","Actualització rebutjada"),r,true);hero(t("No verificada","Not verified","No verificada"),r,"");
  line(t("No se pudo verificar la descarga. Tus datos y la aplicación instalada no han cambiado.","The download could not be verified. Your data and installed app are unchanged.","No s'ha pogut verificar la descàrrega. Les dades i l'aplicació instal·lada no han canviat."),15,false);
  action(t("Reintentar","Retry","Reintenta"),true,()->download(r));action(t("Más tarde","Later","Més tard"),false,()->{snooze(r);detach();});
 }
 private void verified(File f,Release r){
  if(!ready())return;
  sheet(t("Actualización verificada","Update verified","Actualització verificada"),r,true);
  hero(t("Lista para instalar","Ready to install","A punt per instal·lar"),r,"");
  line(t("La firma, el paquete, la versión y el SHA-256 coinciden. Android te pedirá confirmar la instalación.","Signature, package, version and SHA-256 match. Android will ask you to confirm installation.","La firma, el paquet, la versió i el SHA-256 coincidixen. Android et demanarà confirmar la instal·lació."),15,false);
  action(t("Instalar","Install","Instal·la"),true,()->install(f,r));action(t("Más tarde","Later","Més tard"),false,()->{snooze(r);detach();});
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
  String apiDigest=file.optString("digest","");if(!apiDigest.isEmpty()&&!"null".equals(apiDigest)&&!apiDigest.equals("sha256:"+sha))throw new IOException("Asset digest");
  String notes=release.optString("body","");if(notes.length()>3000)notes=notes.substring(0,3000);
  return new Release(tag,v,apk,sha,code,file.getLong("size"),notes);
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
 private void renderDownload(Release r){
  sheet(t("Descargando actualización","Downloading update","Descarregant actualització"),r,true);hero(t("Descargando","Downloading","Descarregant"),r,"");downloadStartedAt=android.os.SystemClock.elapsedRealtime();
  progress=new ProgressBar(a,null,android.R.attr.progressBarStyleHorizontal);progress.setMax(100);content.addView(progress,-1,d(12));
  progressLabel=text("0% · 0 / "+r.bytes+" bytes",15,false);content.addView(progressLabel,-1,-2);
  speedLabel=text(t("Calculando velocidad…","Calculating speed…","Calculant velocitat…"),14,false);content.addView(speedLabel,-1,-2);
  action(t("Cancelar descarga","Cancel download","Cancel·la descàrrega"),false,()->{snooze(r);detach();});
 }
 private void download(Release r){
  if(!ready()||busy)return;
  busy=true;renderDownload(r);cancelRequested=false;downloadActive=true;
  Dialog downloading=panel;
  WORK.execute(()->{
   File target=UpdateFileProvider.file(app),temp=new File(target.getParentFile(),"download.part");boolean ok=false;
   try{
    if(!target.getParentFile().isDirectory()&&!target.getParentFile().mkdirs())throw new IOException("Cache");
    if(target.exists()&&!target.delete())throw new IOException("Cache");
    MessageDigest digest=MessageDigest.getInstance("SHA-256");long n=0,last=0;
    if(cancelRequested)throw new InterruptedIOException("Cancelled");
    HttpsURLConnection c=connect(UpdatePolicy.assetUrl(r.tag,r.apk),true,false);downloadConnection=c;
    try(InputStream in=c.getInputStream();FileOutputStream out=new FileOutputStream(temp)){
     byte[] buf=new byte[32768];int count;
     while((count=in.read(buf))!=-1){if(cancelRequested)throw new InterruptedIOException("Cancelled");n+=count;if(n>r.bytes||n>UpdatePolicy.MAX_APK)throw new IOException("Size");digest.update(buf,0,count);out.write(buf,0,count);long now=android.os.SystemClock.elapsedRealtime();if(now-last>=150||n==r.bytes){long bytes=n;a.runOnUiThread(()->progress(r,bytes,false));last=now;}}
     out.getFD().sync();
    }finally{downloadConnection=null;c.disconnect();}
    if(cancelRequested)throw new InterruptedIOException("Cancelled");
    a.runOnUiThread(()->progress(r,r.bytes,true));
    if(n!=r.bytes||!r.sha.equals(UpdatePolicy.hex(digest.digest())))throw new IOException("Digest");
    verify(temp,r);if(cancelRequested)throw new InterruptedIOException("Cancelled");if(!temp.renameTo(target))throw new IOException("Cache move");ok=true;
   }catch(Exception ignored){}finally{temp.delete();}
   boolean good=ok;a.runOnUiThread(()->{
    busy=false;downloadActive=false;if(cancelRequested||!ready()||panel!=downloading){target.delete();return;}
    if(!good)rejected(r);else verified(target,r);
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
  if(!ready()||busy)return;
  if(!app.getPackageManager().canRequestPackageInstalls()){
   new AlertDialog.Builder(a).setTitle(t("Permiso de instalación","Install permission","Permís d\u0027instal·lació")).setMessage(t("Android necesita que autorices la instalación. Después vuelve a Buscar actualizaciones.","Android needs you to allow installation. Then return to Check for updates.","Android necessita que autoritzes la instal·lació. Després torna a Busca actualitzacions.")).setPositiveButton(t("Abrir permiso","Open permission settings","Obri permís"),(d,i)->{if(ready())try{a.startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,Uri.parse("package:"+app.getPackageName())));}catch(Exception ex){toast(t("No se pudo abrir el permiso.","Could not open permission settings.","No s\u0027ha pogut obrir el permís."));}}).setNegativeButton(t("Cancelar","Cancel","Cancel·la"),null).show();return;
  }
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
     detach();a.startActivity(install);
    }catch(Exception e){f.delete();toast("Android no pudo abrir el instalador.");}
   });
  });
 }
 private void toast(String text){if(!a.isDestroyed()&&!a.isFinishing())Toast.makeText(a,text,Toast.LENGTH_LONG).show();}
}

package com.buddyapps.appandroid;

import android.app.*;
import android.content.*;
import android.os.Build;
import android.net.Uri;
import android.widget.*;
import org.json.*;
import java.util.concurrent.atomic.AtomicBoolean;

/** Bounded local summaries, without throwable messages, stacks, coordinates, routes or identifiers. */
final class CrashLog {
 private static final String STORE="mouvlc-diagnostics",KEY="recent";
 private static final int LIMIT=8;
 private static final AtomicBoolean HANDLING=new AtomicBoolean();
 private CrashLog(){}
 static void install(Context context){
  Context app=context.getApplicationContext();Thread.UncaughtExceptionHandler previous=Thread.getDefaultUncaughtExceptionHandler();
  if(previous==null)return;
  Thread.setDefaultUncaughtExceptionHandler((thread,error)->{
   if(HANDLING.compareAndSet(false,true)){
    try{record(app,error);}catch(Throwable ignored){}
   }
   previous.uncaughtException(thread,error);
  });
 }
 static String category(Throwable e){
  if(e instanceof OutOfMemoryError)return "memory";
  if(e instanceof SecurityException)return "security";
  if(e instanceof NullPointerException)return "null";
  if(e instanceof IllegalStateException)return "state";
  if(e instanceof IllegalArgumentException)return "argument";
  return "other";
 }
 static void record(Context c,Throwable e)throws JSONException{
  SharedPreferences p=c.getSharedPreferences(STORE,0);JSONArray old=history(c),next=new JSONArray();
  JSONObject item=new JSONObject().put("day",System.currentTimeMillis()/86400000L).put("category",category(e)).put("version",SettingsPanel.build(c)).put("api",Build.VERSION.SDK_INT);
  next.put(item);for(int i=0;i<Math.min(LIMIT-1,old.length());i++)next.put(old.getJSONObject(i));
  p.edit().putString(KEY,next.toString()).putBoolean("pending",true).commit();
 }
 static JSONArray history(Context c){try{return new JSONArray(c.getSharedPreferences(STORE,0).getString(KEY,"[]"));}catch(Exception e){return new JSONArray();}}
 private static String t(Context c,String es,String en,String ca){return SettingsPanel.tr(c,es,en,ca);}
 static String report(Context c){
  StringBuilder s=new StringBuilder("MouVLC ").append(SettingsPanel.build(c)).append("\nAndroid API ").append(Build.VERSION.SDK_INT).append("\n");
  JSONArray list=history(c);s.append(t(c,"Fallos Java locales: ","Local Java crashes: ","Errors Java locals: ")).append(list.length()).append("\n");
  for(int i=0;i<Math.min(LIMIT,list.length());i++){JSONObject j=list.optJSONObject(i);if(j==null)continue;String kind=j.optString("category");if(!java.util.Arrays.asList("memory","security","null","state","argument","other").contains(kind))continue;
   long day=j.optLong("day",-1),today=System.currentTimeMillis()/86400000L;int api=j.optInt("api",-1);String ver=j.optString("version","?");
   if(day<0||day>today+1||api<1||api>200||!ver.matches("[0-9]+(?:\\.[0-9]+){1,3}(?:-dev)? \\([0-9]+\\)"))continue;
   s.append(java.time.LocalDate.ofEpochDay(day)).append(" UTC · ").append(kind).append(" · ").append(ver).append(" · API ").append(api).append("\n");
  }
  return s.toString();
 }
 static boolean offerPending(MainActivity a){
  SharedPreferences p=a.getSharedPreferences(STORE,0);
  if(!a.resumed||a.isFinishing()||Guide.active||!p.getBoolean("pending",false)||history(a).length()==0)return false;
  a.diagnosticOfferActive=true;
  AlertDialog d=new AlertDialog.Builder(a).setTitle(t(a,"MouVLC se recuperó de un fallo","MouVLC recovered from a crash","MouVLC s'ha recuperat d'un error"))
   .setMessage(t(a,"Se guardó un resumen técnico local. Puedes revisarlo; no se ha enviado nada.","A local technical summary was saved. You can review it; nothing was sent.","S'ha guardat un resum tècnic local. Pots revisar-lo; no s'ha enviat res."))
   .setPositiveButton(t(a,"Ver diagnóstico","View diagnostics","Veure diagnòstic"),(x,i)->show(a))
   .setNegativeButton(t(a,"Más tarde","Later","Més tard"),null).create();
  d.setOnDismissListener(x->{p.edit().putBoolean("pending",false).apply();a.diagnosticOfferActive=false;});
  d.show();return true;
 }
 static void show(MainActivity a){
  String body=report(a),title=t(a,"Diagnóstico local","Local diagnostics","Diagnòstic local");
  new AlertDialog.Builder(a).setTitle(title).setMessage(body+"\n"+t(a,"No contiene ubicaciones, rutas, favoritos, búsquedas, mensajes de error, trazas ni identificadores. No se envía automáticamente.","No locations, routes, favorites, searches, error messages, stacks or identifiers. Nothing is sent automatically.","No inclou ubicacions, rutes, favorits, busques, missatges d'error, traces ni identificadors. No s'envia automàticament."))
   .setNeutralButton(t(a,"Borrar historial","Clear history","Esborra historial"),(d,i)->new AlertDialog.Builder(a).setTitle(t(a,"¿Borrar diagnóstico local?","Clear local diagnostics?","Esborra el diagnòstic local?")).setMessage(t(a,"No afecta tus rutas ni preferencias.","Does not affect your routes or settings.","No afecta les rutes ni preferències.")).setNegativeButton(t(a,"Cancelar","Cancel","Cancel·lar"),null).setPositiveButton(t(a,"Borrar","Clear","Esborra"),(x,j)->{a.getSharedPreferences(STORE,0).edit().remove(KEY).remove("pending").apply();show(a);}).show())
   .setNegativeButton(t(a,"Cerrar","Close","Tancar"),null).setPositiveButton(t(a,"Preparar reporte","Prepare report","Prepara informe"),(d,i)->preview(a,body)).show();
 }
 private static void preview(MainActivity a,String body){
  TextView text=new TextView(a);text.setText(body);text.setTextIsSelectable(true);text.setPadding(a.dp(24),a.dp(12),a.dp(24),a.dp(12));
  new AlertDialog.Builder(a).setTitle(t(a,"Revisa tu reporte","Review your report","Revisa l'informe")).setMessage(t(a,"Puedes copiarlo. Si eliges GitHub, el informe será público únicamente si tú lo publicas allí. No añadas direcciones ni ubicaciones.","You can copy it. If you choose GitHub, the report is public only if you submit it there. Do not add addresses or locations.","Pots copiar-lo. Si tries GitHub, l'informe serà públic només si el publiques allí. No afegisques adreces ni ubicacions."))
   .setView(text).setNeutralButton(t(a,"Copiar","Copy","Copia"),(d,i)->{android.content.ClipboardManager cm=(android.content.ClipboardManager)a.getSystemService(Context.CLIPBOARD_SERVICE);cm.setPrimaryClip(ClipData.newPlainText("MouVLC diagnostic",body));Toast.makeText(a,t(a,"Copiado","Copied","Copiat"),Toast.LENGTH_SHORT).show();})
   .setNegativeButton(t(a,"Cancelar","Cancel","Cancel·lar"),null)
   .setPositiveButton(t(a,"Abrir GitHub","Open GitHub","Obri GitHub"),(d,i)->a.open("https://github.com/KoalaSan/MouVLC/issues/new?title="+Uri.encode("MouVLC technical report")+"&body="+Uri.encode(body))).show();
 }
}

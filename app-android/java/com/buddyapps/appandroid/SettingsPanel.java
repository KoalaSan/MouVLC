package com.buddyapps.appandroid;

import android.app.*;
import android.content.*;
import android.content.pm.PackageInfo;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.view.*;
import android.widget.*;
import java.util.Locale;

/** Shared-suite settings in native Views, without changing map rendering or route storage. */
final class SettingsPanel {
 private final MainActivity a;
 private final int ink, muted, surface, card, accent, tint, purple;
 private Dialog dialog; private LinearLayout content; private boolean routeChanged;
 SettingsPanel(MainActivity activity) {
  a=activity;
  ink=a.dark?0xffe7eee8:0xff19251f; muted=a.dark?0xffb5c7be:0xff4a5b52;
  surface=a.dark?(a.prefs.getInt("theme",0)==3?Color.BLACK:0xff101813):0xfff5f8f5;
  card=a.dark?0xff202d26:0xffe7efe8; accent=a.dark?0xffa4efc6:0xff236b4c;
  tint=a.dark?0xff345946:0xffb1eccd; purple=a.dark?0xffe1c2ff:0xff6d458b;
 }
 static String tr(Context c,String es,String en,String ca){
  String language=c.getResources().getConfiguration().getLocales().get(0).getLanguage();
  return "en".equals(language)?en:"ca".equals(language)?ca:es;
 }
 private String t(String es,String en,String ca){return tr(a,es,en,ca);}
 static String build(Context c){
  try{PackageInfo p=c.getPackageManager().getPackageInfo(c.getPackageName(),0);
   long code=Build.VERSION.SDK_INT>=28?p.getLongVersionCode():p.versionCode;
   return p.versionName+" ("+code+")";
  }catch(Exception e){return "—";}
 }
 private int d(int n){return a.dp(n);}
 private TextView text(String value,int sp,int color,boolean bold){
  TextView v=new TextView(a);v.setText(value);v.setTextColor(color);v.setTextSize(sp);
  v.setTypeface(Typeface.create(bold?"sans-serif-medium":"sans-serif",Typeface.NORMAL));return v;
 }
 private LinearLayout column(){LinearLayout c=new LinearLayout(a);c.setOrientation(LinearLayout.VERTICAL);return c;}
 private LinearLayout line(){LinearLayout c=new LinearLayout(a);c.setGravity(Gravity.CENTER_VERTICAL);return c;}
 private void screen(String title,String subtitle){
  dialog=new Dialog(a,a.dark?android.R.style.Theme_Material_NoActionBar:android.R.style.Theme_Material_Light_NoActionBar);
  dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
  LinearLayout root=column(); root.setBackgroundColor(surface);
  root.setOnApplyWindowInsetsListener((v,i)->{v.setPadding(i.getSystemWindowInsetLeft(),i.getSystemWindowInsetTop(),i.getSystemWindowInsetRight(),i.getSystemWindowInsetBottom());return i;});
  LinearLayout head=line();head.setPadding(d(8),d(4),d(16),d(10));head.setBackground(a.shape(card,22));
  TextView back=text("‹",32,accent,true);back.setGravity(Gravity.CENTER);back.setContentDescription(t("Volver","Back","Arrere"));back.setOnClickListener(v->dialog.dismiss());head.addView(back,d(52),d(56));
  LinearLayout labels=column();TextView h=text(title,25,ink,true);labels.addView(h);labels.addView(text(subtitle,13,muted,false));head.addView(labels,new LinearLayout.LayoutParams(0,-2,1));
  root.addView(head,-1,-2);ScrollView sc=new ScrollView(a);sc.setFillViewport(true);content=column();content.setPadding(d(16),d(8),d(16),d(24));sc.addView(content,-1,-2);root.addView(sc,new LinearLayout.LayoutParams(-1,0,1));
  dialog.setContentView(root);dialog.show();Window w=dialog.getWindow();if(w!=null){w.setBackgroundDrawableResource(android.R.color.transparent);w.setLayout(-1,-1);w.setStatusBarColor(surface);w.setNavigationBarColor(surface);w.getDecorView().setSystemUiVisibility(a.dark?0:View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);}root.requestApplyInsets();
 }
 private void group(String title){TextView v=text(title,14,accent,true);v.setPadding(d(8),d(16),d(4),d(6));content.addView(v);}
 private void note(String value){TextView v=text(value,14,muted,false);v.setPadding(d(12),d(10),d(12),d(8));content.addView(v,-1,-2);}
 private void identity(){
  LinearLayout row=line();row.setPadding(d(12),d(10),d(12),d(10));ImageView icon=new ImageView(a);icon.setImageDrawable(a.getApplicationInfo().loadIcon(a.getPackageManager()));row.addView(icon,d(58),d(58));LinearLayout labels=column();labels.setPadding(d(12),0,0,0);labels.addView(text("MouVLC",22,ink,true));labels.addView(text(t("Versión ","Version ","Versió ")+build(a),14,muted,false));row.addView(labels,new LinearLayout.LayoutParams(0,-2,1));content.addView(row,-1,-2);
 }
 private LinearLayout row(int icon,String title,String desc){
  LinearLayout row=line();row.setMinimumHeight(d(64));row.setPadding(d(12),d(8),d(10),d(8));row.setBackground(a.shape(card,18));
  ImageView im=new ImageView(a);Drawable drawable=a.getDrawable(icon).mutate();drawable.setTint(a.dark?0xffe0ffe9:0xff153e2c);im.setImageDrawable(drawable);im.setPadding(d(10),d(10),d(10),d(10));im.setBackground(a.shape(tint,18));row.addView(im,d(40),d(40));
  LinearLayout labels=column();labels.setPadding(d(12),0,d(8),0);labels.addView(text(title,16,ink,true));if(desc!=null&&!desc.isEmpty())labels.addView(text(desc,13,muted,false));row.addView(labels,new LinearLayout.LayoutParams(0,-2,1));
  LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=d(4);content.addView(row,lp);return row;
 }
 private void nav(int icon,String title,String desc,Runnable action){
  LinearLayout row=row(icon,title,desc);TextView arrow=text("›",24,purple,true);arrow.setGravity(Gravity.CENTER);row.addView(arrow,d(30),d(48));row.setOnClickListener(v->action.run());row.setFocusable(true);
 }
 private void flag(String key,String title,String desc,boolean initial,boolean route){
  LinearLayout row=row(R.drawable.nav_check,title,desc);Switch sw=new Switch(a);sw.setContentDescription(title);sw.setChecked(a.prefs.getBoolean(key,initial));sw.setMinHeight(d(48));sw.setOnCheckedChangeListener((v,on)->{a.prefs.edit().putBoolean(key,on).apply();if(route)routeChanged=true;});row.addView(sw,-2,-2);row.setOnClickListener(v->sw.setChecked(!sw.isChecked()));
 }
 void show(){
  if(Guide.active){a.explore.settings();return;}
  screen(t("Ajustes","Settings","Configuració"),t("Personaliza MouVLC y tus viajes","Personalize MouVLC and your journeys","Personalitza MouVLC i els teus viatges"));
  identity();
  group(t("Actualizaciones y novedades","Updates and what's new","Actualitzacions i novetats"));
  nav(R.drawable.mv_reloj,t("Buscar actualizaciones","Check for updates","Busca actualitzacions"),a.updates.label(),()->a.updates.show());
  nav(R.drawable.mv_inicio,t("Qué hay de nuevo","What's new","Què hi ha de nou"),build(a),()->new SettingsPanel(a).changes());
  group(t("Apariencia","Appearance","Aparença"));
  String[] themes={t("Automático","System","Automàtic"),t("Claro","Light","Clar"),t("Oscuro","Dark","Fosc"),"AMOLED"};
  nav(R.drawable.mv_luna,t("Tema","Theme","Tema"),themes[Math.max(0,Math.min(3,a.prefs.getInt("theme",0)))],()->new AlertDialog.Builder(a).setTitle(t("Tema","Theme","Tema")).setSingleChoiceItems(themes,Math.max(0,Math.min(3,a.prefs.getInt("theme",0))),(x,i)->{x.dismiss();a.prefs.edit().putInt("theme",i).apply();dialog.dismiss();a.render();new SettingsPanel(a).show();}).setNegativeButton(t("Cancelar","Cancel","Cancel·lar"),null).show());
  nav(R.drawable.mv_mas,t("Idioma","Language","Idioma"),a.prefs.getString("language","es"),()->new AlertDialog.Builder(a).setItems(new String[]{"Español","Valencià","English"},(x,i)->{a.prefs.edit().putString("language",new String[]{"es","ca","en"}[i]).apply();dialog.dismiss();a.recreate();}).show());
  group(t("Avisos y sonido","Alerts and sound","Avisos i so"));
  String[] keys={"voice","vibrate","turn","arrival","speed","tone","silent"};
  String[] titles={t("Voz","Voice","Veu"),t("Vibración","Vibration","Vibració"),t("Avisos de giro","Turn alerts","Avisos de gir"),t("Aviso de llegada","Arrival alert","Avís d'arribada"),t("Exceso de velocidad · +5 km/h","Speed alert · +5 km/h","Excés de velocitat · +5 km/h"),t("Sonido breve","Short tone","So breu"),t("Silencio total","Mute all","Silenci total")};
  for(int i=0;i<keys.length;i++)flag(keys[i],titles[i],null,i<5,false);
  LinearLayout vol=row(R.drawable.nav_bell,t("Volumen de voz y sonido","Voice and sound volume","Volum de veu i so"),null);SeekBar seek=new SeekBar(a);seek.setContentDescription(t("Volumen","Volume","Volum"));seek.setMax(100);seek.setProgress(a.prefs.getInt("volume",75));vol.addView(seek,d(120),d(48));
  seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar s,int p,boolean user){if(user)a.prefs.edit().putInt("volume",p).apply();}public void onStartTrackingTouch(SeekBar s){}public void onStopTrackingTouch(SeekBar s){}});
  group(t("Preferencias de ruta","Route preferences","Preferències de ruta"));
  flag("short",t("Ruta más corta","Shortest route","Ruta més curta"),null,false,true);
  flag("toll",t("Evitar peajes","Avoid tolls","Evitar peatges"),null,false,true);
  flag("highway",t("Evitar vías rápidas","Avoid highways","Evitar vies ràpides"),null,false,true);
  flag("stairs",t("Evitar escaleras","Avoid stairs","Evitar escales"),null,false,true);
  group(t("Mapas y transporte","Maps and transport","Mapes i transport"));
  nav(R.drawable.mv_mapa,t("Mapas sin conexión","Offline maps","Mapes sense connexió"),null,()->{dialog.dismiss();a.explore.zones.open();});
  nav(R.drawable.mv_metro,t("Horarios oficiales sin conexión","Offline official schedules","Horaris oficials sense connexió"),null,()->{dialog.dismiss();a.explore.zones.timetables();});
  nav(R.drawable.mv_bici,"Valenbisi",t("Disponibilidad","Availability","Disponibilitat"),()->{dialog.dismiss();Bikes.show(a);});

  group(t("Diagnóstico y privacidad","Diagnostics and privacy","Diagnòstic i privacitat"));
  nav(R.drawable.nav_bell,t("Diagnóstico local","Local diagnostics","Diagnòstic local"),t("Historial y reporte voluntario sin ubicaciones","History and optional report without locations","Historial i informe voluntari sense ubicacions"),()->CrashLog.show(a));
  nav(R.drawable.mv_mas,t("Privacidad","Privacy","Privacitat"),t("Permisos, mapas y consultas externas","Permissions, maps and external requests","Permisos, mapes i consultes externes"),()->privacy(a));
  group(t("Acerca de","About","Quant a"));
  nav(R.drawable.mv_logo,t("Acerca de MouVLC","About MouVLC","Quant a MouVLC"),build(a),()->new SettingsPanel(a).about());
  nav(R.drawable.mv_inicio,t("Guía de inicio","Getting started","Guia d'inici"),null,()->{dialog.dismiss();onboarding(a,false);});
  dialog.setOnDismissListener(x->{if(routeChanged&&!Guide.active&&a.explore.route!=null)a.explore.plan();});
 }
 void changes(){
  screen(t("Qué hay de nuevo","What's new","Què hi ha de nou"),t("Historial local de mejoras","Local release history","Historial local de millores"));identity();
  group("2.0.5");
  note(t("• Ajustes, actualizaciones y novedades accesibles directamente desde el mapa.\n• Versión instalada e historial de cambios disponible sin conexión.\n• Comprobación manual disponible incluso después de pulsar «Más tarde».","• Settings, updates and release notes are directly accessible from the map.\n• Installed version and change history are available offline.\n• Manual checking remains available after selecting Later.","• Configuració, actualitzacions i novetats accessibles directament des del mapa.\n• Versió instal·lada i historial de canvis disponible sense connexió.\n• Comprovació manual disponible després de prémer «Més tard»."));
  group("2.0.4");
  note(t("• Centrar el mapa no sobrescribe el origen elegido. Se descartan posiciones GPS antiguas o imprecisas.\n• Horarios descargados prioritarios y margen estimado para llegar a la parada; consulta online voluntaria.\n• Llegada visible aun sin sonido y recuperación de errores de recálculo.","• Centering the map preserves the chosen origin; stale or inaccurate GPS fixes are rejected.\n• Downloaded schedules take priority, with an estimated boarding margin when access routing is unavailable; online lookup is optional.\n• Arrival remains visible when audio is disabled, and recalculation errors recover.","• Centrar el mapa no substitueix l’origen triat; es descarten posicions GPS antigues o imprecises.\n• Horaris descarregats prioritaris i marge estimat per a arribar a la parada; consulta en línia voluntària.\n• Arribada visible sense so i recuperació d’errors de recàlcul."));
  group("2.0.3");
  note(t("• Inicio Nocturne y bienvenida opcional por pasos.\n• Actualizador GitHub con notas, progreso real, velocidad, cancelar, reintentar e instalación verificada.","• Nocturne launch and optional guided welcome.\n• GitHub updater with release notes, real progress, speed, cancel, retry and verified installation.","• Inici Nocturne i benvinguda opcional per passos.\n• Actualitzador GitHub amb notes, progrés real, velocitat, cancel·lar, reintentar i instal·lació verificada."));
  group("2.0.2");
  note(t("• Ajustes, identidad del proyecto, diagnóstico local y atribuciones; código propio Apache 2.0, datos con sus licencias.","• Settings, project identity, local diagnostics and attributions; own source Apache 2.0, data retains its licenses.","• Configuració, identitat, diagnòstic local i atribucions; codi propi Apache 2.0, dades amb les seues llicències."));
  nav(R.drawable.mv_reloj,t("Buscar actualizaciones","Check for updates","Busca actualitzacions"),a.updates.label(),()->a.updates.show());
 }
 void about(){
  screen(t("Acerca de MouVLC","About MouVLC","Quant a MouVLC"),t("Versión, licencias y créditos","Version, licenses and credits","Versió, llicències i crèdits"));identity();
  group(t("Responsable del proyecto","Project maintainer","Responsable del projecte"));
  nav(R.drawable.mv_logo,"Nicolás Rivas","@KoalaSan",()->a.open("https://github.com/KoalaSan"));
  group(t("Aplicación y canal","Application and channel","Aplicació i canal"));
  nav(R.drawable.mv_inicio,t("Qué hay de nuevo","What's new","Què hi ha de nou"),build(a),()->new SettingsPanel(a).changes());
  nav(R.drawable.mv_reloj,t("Canal estable de GitHub","Stable GitHub channel","Canal estable de GitHub"),"KoalaSan/MouVLC",()->a.updates.show());
  note(t("Aplicación independiente. Horarios programados, rutas estimadas sin tráfico en directo. La señalización real tiene prioridad.","Independent app. Scheduled times and estimated routes without live traffic. Follow real road signs.","Aplicació independent. Horaris programats i rutes estimades sense trànsit en directe. Respecta els senyals reals."));
  note(t("Código propio Apache 2.0. MouVLC es gratuito y no comercial, sin anuncios ni compras. Los datos y componentes ajenos conservan sus licencias.","Own source code: Apache 2.0. MouVLC is free and non-commercial, with no ads or purchases. Third-party data and components retain their licenses.","Codi propi Apache 2.0. MouVLC és gratuït i no comercial, sense anuncis ni compres. Les dades i components de tercers conserven les seues llicències."));
  nav(R.drawable.mv_mas,"Apache License 2.0",t("Código propio","Own source code","Codi propi"),()->a.open("https://www.apache.org/licenses/LICENSE-2.0"));
  group(t("Licencias y atribuciones","Licenses and attribution","Llicències i atribucions"));
  nav(R.drawable.mv_mapa,"© OpenStreetMap contributors","ODbL 1.0 · Geofabrik",()->a.open("https://www.openstreetmap.org/copyright"));
  nav(R.drawable.mv_mapa,t("Corregir mapa OSM","Fix OSM map","Corregir mapa OSM"),"OpenStreetMap contributors",()->a.open("https://www.openstreetmap.org/fixthemap"));
  nav(R.drawable.mv_mapa,"© IGN · CartoCiudad y PNOA",t("Condiciones de reutilización","Data reuse terms","Condicions de reutilització"),()->a.open("https://www.ign.es/resources/licencia/Condiciones_licenciaUso_IGN.pdf"));
  nav(R.drawable.mv_metro,"© Renfe · Open Data Renfe","CC BY 4.0",()->a.open("https://data.renfe.com/dataset/horarios-cercanias"));
  nav(R.drawable.mv_mapa,"© GeoNames contributors","CC BY 4.0 · GeoNames",()->a.open("https://www.geonames.org/"));
  nav(R.drawable.mv_bici,"CityBikes · Valenbisi/JCDecaux",t("Datos de bicicletas","Bike data","Dades de bicicleta"),()->a.open("https://citybik.es/"));
  nav(R.drawable.mv_metro,"Transitous · MOTIS",t("Fuentes de transporte","Transport sources","Fonts de transport"),()->a.open("https://transitous.org/sources/"));
  note("© IGN: CartoCiudad y PNOA · Catastro: índice histórico excluido · GTFS: FGV, MetroBus, EMT, AMB, CRTM, CTB, Metro Sevilla, Buses Compostela, GV Interbus. Overpass Private.coffee · FOSSGIS/OSRM · Transitous MOTIS (uso no comercial; fuentes y condiciones separadas) · Wikimedia Commons (autor y licencia por archivo). Gradle wrapper Apache-2.0; referencia MapLibre MIT, no integrada en el APK.");
  nav(R.drawable.mv_mas,t("Avisos de terceros","Third-party notices","Avisos de tercers"),"THIRD_PARTY_NOTICES.md",()->a.open("https://github.com/KoalaSan/MouVLC/blob/main/THIRD_PARTY_NOTICES.md"));
 }
 static void privacy(MainActivity a){
  new AlertDialog.Builder(a).setTitle(tr(a,"Privacidad","Privacy","Privacitat")).setMessage(tr(a,
   "Sin cuenta, anuncios ni analítica. La guía GPS utiliza tu ubicación hasta que la finalizas. Las teselas visibles revelan la zona y la IP a su proveedor; consultas online de rutas y lugares requieren consentimiento cuando corresponde. Los favoritos, historial y ubicaciones no se incluyen en el diagnóstico ni en las actualizaciones.",
   "No account, ads or analytics. GPS guidance uses location until you end it. Visible tiles disclose the area and IP to their provider; online route and place requests ask for consent where applicable. Diagnostics and updates never include favorites, history or locations.",
   "Sense compte, anuncis ni analítica. La guia GPS usa la ubicació fins que la finalitzes. Les tessel·les visibles revelen la zona i la IP al proveïdor; les consultes en línia demanen consentiment quan correspon. El diagnòstic i les actualitzacions no inclouen favorits, historial ni ubicacions."))
   .setPositiveButton(tr(a,"Entendido","OK","Entés"),null).show();
 }
 static void onboarding(MainActivity a,boolean first){WelcomeFlow.show(a,first);}
}

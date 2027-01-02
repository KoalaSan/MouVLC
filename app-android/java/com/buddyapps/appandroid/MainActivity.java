package com.buddyapps.appandroid;
import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.net.Uri;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import java.util.*;
import java.io.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import static com.buddyapps.appandroid.Network.*;

public class MainActivity extends Activity {
 Explore explore; SuiteUpdates updates; boolean resumed,onboardingActive,diagnosticOfferActive,destroying; View launchOverlay; Dialog welcomeDialog;
 protected void onResume(){super.onResume();resumed=true;getWindow().getDecorView().post(this::firstLaunchOrChecks);}
 void firstLaunchOrChecks(){if(destroying||launchOverlay!=null||!resumed||isFinishing()||isDestroyed()||Guide.active||onboardingActive||diagnosticOfferActive)return;
  if(!prefs.getBoolean("suite-onboarding-complete",false)){
   boolean fresh=false;try{android.content.pm.PackageInfo info=getPackageManager().getPackageInfo(getPackageName(),0);fresh=info.firstInstallTime==info.lastUpdateTime;}catch(Exception ignored){}
   if(fresh){onboardingActive=true;SettingsPanel.onboarding(this,true);return;}
   prefs.edit().putBoolean("suite-onboarding-complete",true).apply();
  }
  if(CrashLog.offerPending(this))return;
  if(updates!=null)updates.automatic();
 }
 void finishOnboarding(){prefs.edit().putBoolean("suite-onboarding-complete",true).apply();onboardingActive=false;getWindow().getDecorView().post(this::firstLaunchOrChecks);}
 protected void onPause(){resumed=false;if(updates!=null)updates.detach();super.onPause();}
 protected void onDestroy(){destroying=true;if(welcomeDialog!=null)welcomeDialog.dismiss();LaunchSplash.dismiss(this);if(explore!=null)explore.close();super.onDestroy();}
 public void onRequestPermissionsResult(int code,String[] perms,int[] results){super.onRequestPermissionsResult(code,perms,results);if(code==51)explore.permission();}
 public void onConfigurationChanged(android.content.res.Configuration c){super.onConfigurationChanged(c);if(tab==5)render();}
 SharedPreferences prefs; Network net;Stop from,to;int p,tab,ink,bg,card,blue;boolean busy,before,dark,change;int margin=6;String error="";int appliedTheme=-1;
 ZonedDateTime time;LinearLayout body;Ride detail;int limit=12;
 int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
 LinearLayout box(boolean horizontal){LinearLayout l=new LinearLayout(this);l.setOrientation(horizontal?LinearLayout.HORIZONTAL:LinearLayout.VERTICAL);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
 GradientDrawable shape(int color,int radius){GradientDrawable g=new GradientDrawable();g.setColor(color);g.setCornerRadius(dp(radius));return g;}
 void add(LinearLayout parent,View v){boolean h=parent.getOrientation()==LinearLayout.HORIZONTAL;LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(h?0:-1,-2,h?1:0);lp.setMargins(dp(2),dp(4),dp(2),dp(4));parent.addView(v,lp);}
 TextView label(LinearLayout parent,String text,int size,boolean bold){
  TextView v=new TextView(this);v.setText(text);v.setTextColor(ink);v.setTextSize(size);v.setTypeface(Typeface.create(bold?"sans-serif-medium":"sans-serif",Typeface.NORMAL));v.setFontFeatureSettings("tnum");v.setGravity(Gravity.CENTER_VERTICAL);v.setPadding(dp(6),dp(5),dp(6),dp(5));add(parent,v);return v;
 }
 TextView button(LinearLayout parent,String s,int icon,Runnable action){
  TextView t=label(parent,s,15,true);t.setGravity(Gravity.CENTER);t.setMinHeight(dp(50));t.setBackground(shape(card,15));t.setOnClickListener(v->action.run());
  if(icon!=0){Drawable d=getDrawable(icon).mutate();d.setTint(ink);t.setCompoundDrawablesWithIntrinsicBounds(d,null,null,null);t.setCompoundDrawablePadding(dp(12));t.setGravity(Gravity.CENTER_VERTICAL);t.setPadding(dp(14),dp(10),dp(12),dp(10));}return t;
 }
 void primary(TextView v){v.setBackground(shape(0xff103450,18));v.setTextColor(Color.WHITE);}
 LinearLayout row(){LinearLayout r=box(true);add(body,r);return r;}
 File file(){return new File(getFilesDir(),"feed"+p+".zip");}
 String key(String s){return p+"."+s;}
 Stop pin;
 protected void attachBaseContext(Context base){
  android.content.res.Configuration cfg=new android.content.res.Configuration(base.getResources().getConfiguration());
  SharedPreferences p=base.getSharedPreferences("local",0);
  String language=p.getString("language","es");
  Locale locale="ca".equals(language)?new Locale("ca","ES"):"en".equals(language)?Locale.UK:new Locale("es","ES");
  cfg.setLocale(locale);super.attachBaseContext(base.createConfigurationContext(cfg));
 }
 protected void onCreate(Bundle b){super.onCreate(b);prefs=getSharedPreferences("local",0);p=Math.max(0,Math.min(3,prefs.getInt("provider",0)));explore=new Explore(this);updates=new SuiteUpdates(this);tab=5;render();LaunchSplash.show(this);
  if(android.os.Build.VERSION.SDK_INT>=33)getOnBackInvokedDispatcher().registerOnBackInvokedCallback(android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT,()->{if(!consumeBack()&&!moveTaskToBack(false))finish();});}
 final java.lang.ref.SoftReference<Network>[] cache=new java.lang.ref.SoftReference[4];
  String[] names(){return new String[]{Network.names[0],Network.names[1],Network.names[2],prefs.getString("customName","Red descargada")};}
 void load(boolean refresh){
  if(busy)return;busy=true;error="";render();File f=file();int provider=p;
  Network cached=refresh||cache[p]==null?null:cache[p].get();
  new Thread(()->{
   try{if(!Network.permittedProvider(provider)&&!f.exists())throw new IOException(Network.IMPORT_NOTICE);
     Network n=cached!=null?cached:Network.permittedProvider(provider)&&(refresh||!f.exists())?fetch(f,provider):new Network(f);
    runOnUiThread(()->{if(isDestroyed())return;detail=null;cache[provider]=new java.lang.ref.SoftReference<>(n);net=n;from=n.stops.get(prefs.getString(key("from"),""));to=n.stops.get(prefs.getString(key("to"),""));
     pin=null;if(from==null&&p==0)for(Stop s:n.stops.values()){if(s.name.equals("Aeroport"))from=s;if(s.name.equals("Xàtiva"))to=s;}
     busy=false;render();});
   }catch(Exception e){runOnUiThread(()->{busy=false;error=e instanceof IOException&&e.getMessage()!=null&&!e.getMessage().startsWith("HTTP")?e.getMessage():"No se pudo cargar la red. Comprueba la conexión."+(net!=null?" Se conserva la copia anterior.":"");render();});}
  }).start();
 }
 void chooseGtfs(int provider,String credit){
  if(busy||Guide.active)return;
  new AlertDialog.Builder(this).setTitle("Importar horario GTFS").setMessage("Elige sólo un ZIP obtenido legalmente de su proveedor. Se valida en este dispositivo; no se envía. La copia instalada sólo se sustituye si el archivo es válido.").setNegativeButton("Cancelar",null).setPositiveButton("Elegir ZIP",(d,i)->{
   if(provider==3)prefs.edit().putString("pendingImportCredit",credit).apply();
   Intent doc=new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*").addCategory(Intent.CATEGORY_OPENABLE);
   try{startActivityForResult(doc,710+provider);}catch(ActivityNotFoundException bad){Toast.makeText(this,"No hay selector de archivos",Toast.LENGTH_SHORT).show();}
  }).show();
 }
 @Override protected void onActivityResult(int request,int result,Intent data){
  super.onActivityResult(request,result,data);
  if(request<710||request>713||result!=RESULT_OK||data==null||data.getData()==null||busy||Guide.active)return;
  final int provider=request-710;final Uri uri=data.getData();final String label=provider==3?prefs.getString("pendingImportCredit","Red GTFS importada"):Network.names[provider];
  busy=true;error="";render();
  new Thread(()->{
   try(InputStream in=getContentResolver().openInputStream(uri)){
    if(in==null)throw new IOException();
    Network next=Network.importLocal(in,new File(getFilesDir(),"feed"+provider+".zip"));
    runOnUiThread(()->{if(isDestroyed())return;busy=false;p=provider;cache[p]=new java.lang.ref.SoftReference<>(next);net=next;from=to=pin=null;detail=null;before=change=false;tab=0;
     SharedPreferences.Editor edit=prefs.edit().putInt("provider",p);if(p==3)edit.putString("customName",label).putString("customCredit",label+" · ZIP importado por el usuario").remove("customSourceDate");edit.remove(key("from")).remove(key("to")).apply();render();});
   }catch(Exception invalid){runOnUiThread(()->{if(isDestroyed())return;busy=false;error="ZIP GTFS no válido o no compatible. Tu copia anterior se conserva.";render();Toast.makeText(this,error,Toast.LENGTH_LONG).show();});}
  },"GTFS-local-import").start();
 }
 void save(){if(to==null){before=false;change=false;}pin=null;prefs.edit().putString(key("from"),from==null?"":from.id).putString(key("to"),to==null?"":to.id).apply();limit=12;render();}
 void go(int i){if(i==0){before=false;change=false;time=null;}tab=i;detail=null;limit=12;render();}
 private boolean consumeBack(){if(LaunchSplash.dismiss(this))return true;if(detail!=null){go(tab);return true;}if(tab!=5){go(5);return true;}return explore.back();}
 // Android 13+ uses the native predictive-back dispatcher above, preserving this fallback for API 26–32.
 @android.annotation.SuppressLint("GestureBackNavigation")
 public void onBackPressed(){if(!consumeBack())super.onBackPressed();}
 void render(){
  if(isDestroyed())return;
  int theme=prefs.getInt("theme",0);dark=theme>=2||theme==0&&(getResources().getConfiguration().uiMode&48)==32;
  int platformTheme=dark?android.R.style.Theme_Material_NoActionBar:android.R.style.Theme_Material_Light_NoActionBar;
  if(appliedTheme!=platformTheme){appliedTheme=platformTheme;setTheme(platformTheme);}
  ink=dark?0xffecf6ff:0xff103450;bg=theme==3?Color.BLACK:dark?0xff0c1722:0xfff3f6f9;card=dark?0xff192c3c:Color.WHITE;blue=dark?0xff8ad2ff:0xff0063a5;
  if(tab==5){explore.show();return;}
  LinearLayout root=box(false);root.setBackgroundColor(bg);root.setOnApplyWindowInsetsListener((v,i)->{v.setPadding(i.getSystemWindowInsetLeft(),i.getSystemWindowInsetTop(),i.getSystemWindowInsetRight(),i.getSystemWindowInsetBottom());return i;});
  getWindow().getDecorView().setSystemUiVisibility(dark?0:View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
  ScrollView sc=new ScrollView(this);root.addView(sc,new LinearLayout.LayoutParams(-1,0,1));body=box(false);body.setGravity(Gravity.TOP);body.setPadding(dp(16),dp(5),dp(16),dp(12));sc.addView(body);
  LinearLayout header=row();TextView logo=label(header," MouVLC",20,true);Drawable mark=getDrawable(R.drawable.mv_logo);mark.setBounds(0,0,dp(34),dp(34));logo.setCompoundDrawables(mark,null,null,null);logo.setTextSize(23);logo.setBackground(shape(0xff103450,14));logo.setTextColor(Color.WHITE);logo.setText(" Mapa");logo.setOnClickListener(v->go(5));
  button(header,names()[p]+" ▾",0,()->{if(!busy)new AlertDialog.Builder(this).setItems(names(),(d,i)->{if(p!=i){p=i;prefs.edit().putInt("provider",p).apply();pin=from=to=null;before=change=false;net=null;tab=0;detail=null;load(false);}}).show();});
  if(tab==0&&detail==null){ImageView art=new ImageView(this);art.setImageResource(R.drawable.valencia);art.setScaleType(ImageView.ScaleType.CENTER_CROP);art.setBackground(shape(card,22));art.setClipToOutline(true);add(body,art);art.getLayoutParams().height=dp(getResources().getConfiguration().screenHeightDp<720?88:120);}
  if(p==3){String credit=prefs.getString("customCredit","Red importada o descargada anteriormente");
   if(names()[3].contains("CRTM")||credit.contains("CRTM")){TextView source=label(body,"Powered by CRTM · copia local histórica, no garantiza actualidad",12,false);source.setOnClickListener(v->open("https://www.crtm.es/"));}
   label(body,credit+" · Fecha fuente: "+prefs.getString("customSourceDate","no facilitada")+" · copia local",12,false);}
  if(!error.isEmpty()){label(body,error,15,false);if(Network.permittedProvider(p))button(body,getString(R.string.mv_retry),0,()->load(true));else button(body,"Importar ZIP GTFS autorizado",R.drawable.mv_tarjeta,()->chooseGtfs(p,names()[p]));}
  if(busy){add(body,new ProgressBar(this));label(body,"Preparando horarios de "+names()[p]+"…",16,false);}
  else if(tab==4)more();
  else if(net!=null&&detail!=null)journey();
  else if(net!=null){
   if(tab==3)favorites();else if(tab==1)map();else if(tab==0)home();else search();
  }
  LinearLayout nav=box(true);nav.setBackgroundColor(card);root.addView(nav,-1,-2);
  int[] icons={R.drawable.mv_inicio,R.drawable.mv_mapa,R.drawable.mv_viajar,R.drawable.mv_favoritos,R.drawable.mv_mas},titles={R.string.mv_home,R.string.mv_map,R.string.mv_travel,R.string.mv_favorites,R.string.mv_more};
  for(int i=0;i<5;i++){int j=i;TextView v=button(nav,getString(titles[i]),0,()->go(j));v.setTextSize(12);v.setPadding(0,dp(8),0,dp(8));Drawable icon=getDrawable(icons[i]).mutate();icon.setTint(i==tab?0xff103450:ink);v.setCompoundDrawablesWithIntrinsicBounds(null,icon,null,null);if(i==tab){v.setTextColor(0xff103450);v.setBackground(shape(0xffffba85,24));}}
  setContentView(root);root.requestApplyInsets();
 }
 void pick(boolean origin){
  LinearLayout l=box(false);EditText e=new EditText(this);e.setHint("Nombre o código");e.setSingleLine();l.addView(e,-1,dp(56));ListView list=new ListView(this);l.addView(list,-1,dp(350));
  AlertDialog dlg=new AlertDialog.Builder(this).setTitle(tab==1?"Buscar parada":origin?"Origen":"Destino").setView(l).create();
  Runnable filter=()->{String q=norm(e.getText().toString());ArrayList<Stop> items=new ArrayList<>();for(Stop s:net.stops.values())if(s.key.contains(q))items.add(s);items.sort(Comparator.comparing(s->s.key));list.setAdapter(new ArrayAdapter<Stop>(this,android.R.layout.simple_list_item_1,items));};
  e.addTextChangedListener(new android.text.TextWatcher(){public void beforeTextChanged(CharSequence s,int a,int b,int c){}public void onTextChanged(CharSequence s,int a,int b,int c){}public void afterTextChanged(android.text.Editable s){filter.run();}});
  list.setOnItemClickListener((v,x,i,id)->{Stop s=(Stop)list.getItemAtPosition(i);if(tab==1){pin=s;dlg.dismiss();render();return;}if(origin)from=s;else to=s;dlg.dismiss();save();});filter.run();dlg.show();
 }
 ZonedDateTime now(){return time==null?ZonedDateTime.now(TZ):time;}
 void home(){
  button(body,from==null?"¿Desde dónde sales?":from.name+(to==null?"":"  →  "+to.name),R.drawable.mv_buscar,()->{if(from==null)pick(true);else go(2);});
  LinearLayout shortcuts=row();
  button(shortcuts,"Viajar",R.drawable.mv_viajar,()->go(2));
  button(shortcuts,"Valenbisi",R.drawable.mv_bici,()->Bikes.show(this));
  if(from==null){
   label(body,"Encuentra tu parada",23,true);
   label(body,"Busca por nombre o código entre "+net.stops.size()+" paradas de "+names()[p]+". También puedes elegirla en el mapa.",16,false);
   primary(button(body,"Elegir en el mapa",0,()->go(1)));
   for(Stop s:net.stops.values())if(prefs.getBoolean(key("fav"+s.id),false))button(body,s.name,R.drawable.mv_favoritos,()->{from=s;save();});
   return;
  }
  LinearLayout title=row();TextView h=label(title,"Salidas",23,true);
  button(title,"Ahora  ·  "+clock(ZonedDateTime.now(TZ).toEpochSecond()),R.drawable.mv_reloj,()->go(0));
  label(body,"Horario programado  ·  "+(to==null?"Todos los destinos":"Directos"),14,true).setTextColor(blue);
  List<Ride> results=net.find(from,to,ZonedDateTime.now(TZ),false);
  if(results.isEmpty()){label(body,"Sin salidas directas en las próximas 24 h.",16,false);button(body,"Consultar otras opciones",0,()->go(2));}
  for(int i=0;i<Math.min(5,results.size());i++)option(results.get(i));
  if(!results.isEmpty())button(body,"Ver todos los horarios",0,()->go(2));
  stamp();
 }
 void search(){
  if(tab==2)label(body,getString(R.string.mv_where),27,true);
  button(body,"Desde   ·   "+(from==null?"Elegir parada":from.name),R.drawable.mv_metro,()->pick(true));
  button(body,"Hasta   ·   "+(to==null?"Todas las salidas":to.name),R.drawable.mv_ubicacion,()->pick(false));
  LinearLayout r=row();if(to!=null){button(r,"⇅ Cambiar",0,()->{Stop s=from;from=to;to=s;save();});button(r,"Sin destino",0,()->{to=null;save();});}
  if(from!=null)star(r,from);
  ZonedDateTime d=now();r=row();
  button(r,d.format(DateTimeFormatter.ofPattern("dd MMM yyyy",new Locale("es","ES"))),0,()->new DatePickerDialog(this,(x,y,m,k)->{time=LocalDate.of(y,m+1,k).atTime(d.toLocalTime().withSecond(0).withNano(0)).atZone(TZ);render();},d.getYear(),d.getMonthValue()-1,d.getDayOfMonth()).show());
  button(r,(before?"Llegar ":"Salir ")+clock(d.toEpochSecond()),0,()->new TimePickerDialog(this,(v,h,m)->{time=d.toLocalDate().atTime(h,m).atZone(TZ);render();},d.getHour(),d.getMinute(),true).show());
  r=row();button(r,"Ahora",0,()->{time=null;before=false;render();});if(to!=null)button(r,before?"Salir a…":"Llegar antes",0,()->{before=!before;render();});
  if(from==null){label(body,"Elige un origen para consultar los horarios.",16,false);button(body,"Buscar en el mapa",R.drawable.mv_mapa,()->go(1));return;}
  boolean via=change&&!before&&to!=null;
  if(!before&&to!=null){
   LinearLayout modes=row();
   button(modes,via?"Ver directos":"1 transbordo",0,()->{change=!change;limit=12;render();});
   if(via)button(modes,"Margen "+margin+" min",0,()->new AlertDialog.Builder(this).setItems(new String[]{"4 min","6 min","10 min","15 min"},(x,i)->{margin=new int[]{4,6,10,15}[i];render();}).show());
  }
  label(body,before?"Últimas opciones":getString(R.string.mv_next),21,true);
  label(body,"◷ "+getString(R.string.mv_scheduled)+(via?" · Cambio en la misma parada · Comprueba el enlace":" · Directos · Madrid"),14,true).setTextColor(blue);
  List<Ride> rides=via?net.changes(from,to,d,margin):net.find(from,to,d,before);
  if(rides.isEmpty())label(body,"Sin servicios en este intervalo. Revisa la fecha o actualiza la red en Más.",16,false);
  int k=0;for(Ride a:rides){if(k++>=limit)break;option(a);}
  if(rides.size()>limit){button(body,"Ver más ("+(rides.size()-limit)+")",0,()->{limit+=30;render();});if(!before&&!via){label(body,"Último en las próximas 24 h",17,true);option(rides.get(rides.size()-1));}}
  stamp();
 }
 void option(Ride a){
  String date=Instant.ofEpochSecond(a.start).atZone(TZ).toLocalDate().equals(now().toLocalDate())?"":" · "+Instant.ofEpochSecond(a.start).atZone(TZ).format(DateTimeFormatter.ofPattern("dd/MM"));
  long arrival=a.next==null?a.end:a.next.end;
  String transfer=a.next==null?"":" · L"+a.next.t.line+" en "+a.t.calls.get(a.j).stop.name;
  TextView v=button(body,clock(a.start)+"  →  "+clock(arrival)+"   ·   "+((arrival-a.start)/60)+" min"+date+"\n"+a.t.head+transfer,0,()->{detail=a;render();});
  v.setGravity(Gravity.CENTER_VERTICAL);v.setPadding(dp(12),dp(12),dp(8),dp(12));v.setTextSize(18);
  android.text.SpannableString rich=new android.text.SpannableString(v.getText());int split=rich.toString().indexOf('\n');
  rich.setSpan(new android.text.style.RelativeSizeSpan(.83f),split,rich.length(),33);
  rich.setSpan(new android.text.style.ForegroundColorSpan(dark?0xffb5ccde:0xff45647a),split,rich.length(),33);
  v.setText(rich);
  int c=blue;try{c=Color.parseColor("#"+a.t.color);}catch(Exception ignored){}
  Bitmap b=Bitmap.createBitmap(dp(54),dp(38),Bitmap.Config.ARGB_8888);Canvas cv=new Canvas(b);Paint pen=new Paint(1);pen.setColor(c);cv.drawRoundRect(0,0,b.getWidth(),b.getHeight(),dp(12),dp(12),pen);pen.setTextSize(dp(15));pen.setTextAlign(Paint.Align.CENTER);pen.setFakeBoldText(true);pen.setColor(Color.luminance(c)>.35?Color.BLACK:Color.WHITE);cv.drawText(a.t.line,dp(27),dp(24),pen);
  v.setCompoundDrawablesWithIntrinsicBounds(new BitmapDrawable(getResources(),b),null,null,null);v.setCompoundDrawablePadding(dp(12));v.setContentDescription("Línea "+a.t.line+" "+v.getText());
 }
 void journey(){
  Ride a=detail;button(body,"Volver",R.drawable.mv_volver,()->go(tab));leg(a);
  if(a.next!=null){label(body,"Cambio · "+((a.next.start-a.end)/60)+" min de margen",18,true);leg(a.next);a=a.next;}
  Stop end=a.t.calls.get(a.j).stop;star(body,end);button(body,"Mapa de destino",R.drawable.mv_mapa,()->{pin=end;go(1);});
 }
 void leg(Ride a){
  label(body,"L"+a.t.line+" · "+a.t.head,24,true);label(body,getString(R.string.mv_scheduled)+" · "+(a.j-a.i)+" paradas",16,true).setTextColor(blue);
  for(int i=a.i;i<=a.j;i++){Call c=a.t.calls.get(i);label(body,clock(a.base+(i==a.i?c.d:c.a))+"   ●   "+c.stop.name,16,i==a.i||i==a.j);}

 }
 void star(LinearLayout l,Stop s){String k=key("fav"+s.id);boolean on=prefs.getBoolean(k,false);button(l,(on?"★ Quitar":"☆ Guardar"),0,()->{prefs.edit().putBoolean(k,!on).apply();render();}).setContentDescription((on?"Quitar ":"Guardar ")+s.name);}
 void favorites(){
  label(body,getString(R.string.mv_favorites),26,true);int n=0;
  for(Stop s:net.stops.values())if(prefs.getBoolean(key("fav"+s.id),false)){n++;label(body,s.toString(),18,true);LinearLayout l=row();button(l,"Desde",0,()->{from=s;tab=2;save();});button(l,"Hasta",0,()->{to=s;tab=2;save();});star(l,s);}
  if(n==0){label(body,"Guarda una parada de "+names()[p]+" desde el buscador.",16,false);button(body,"Buscar parada",R.drawable.mv_buscar,()->go(2));}
 }
 void open(String url){try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(url)));}catch(Exception e){Toast.makeText(this,"No hay navegador disponible",Toast.LENGTH_SHORT).show();}}
 void locate(Stop s){open("https://www.openstreetmap.org/?mlat="+s.lat+"&mlon="+s.lon+"#map=17/"+s.lat+"/"+s.lon);}
 void map(){
  LinearLayout bar=row();
  LinearLayout panel=box(false);
  if(pin==null)pin=from;
  Plot plot=new Plot(this,pin,s->{pin=s;station(panel);});
  button(bar,"Buscar",R.drawable.mv_buscar,()->pick(true));
  TextView filter=button(bar,"Todas las líneas ▾",0,()->{});
  filter.setOnClickListener(v->{
   List<String> all=new ArrayList<>(net.byLine.keySet());all.sort(Comparator.comparingInt(String::length).thenComparing(String::compareTo));all.add(0,"Todas las líneas");
   new AlertDialog.Builder(this).setTitle("Filtrar por línea").setItems(all.toArray(new String[0]),(d,i)->{
    String l=i==0?"":all.get(i);plot.filter(l);filter.setText((i==0?all.get(0):"Línea "+l)+" ▾");
    if(pin!=null&&!plot.stops.contains(pin)){plot.selected=pin=null;station(panel);}
   }).show();
  });
  FrameLayout frame=new FrameLayout(this);frame.setBackground(shape(card,22));frame.setClipToOutline(true);
  add(body,frame);frame.getLayoutParams().height=dp(Math.max(310,Math.min(610,getResources().getConfiguration().screenHeightDp-405)));
  frame.addView(plot,-1,-1);
  LinearLayout controls=box(false);
  for(int dir:new int[]{1,-1}){TextView z=button(controls,dir==1?"+":"−",0,()->plot.change(plot.zoom+dir,plot.getWidth()/2,plot.getHeight()/2));z.setTextSize(23);z.setContentDescription(dir==1?"Ampliar":"Reducir");}
  FrameLayout.LayoutParams cp=new FrameLayout.LayoutParams(dp(54),-2,Gravity.TOP|Gravity.END);cp.setMargins(0,dp(8),dp(8),0);frame.addView(controls,cp);
  TextView credit=new TextView(this);credit.setText(" © OpenStreetMap contributors ");credit.setTextColor(0xff103450);credit.setTextSize(12);credit.setBackgroundColor(0xefffffff);credit.setOnClickListener(v->open("https://www.openstreetmap.org/copyright"));frame.addView(credit,new FrameLayout.LayoutParams(-2,-2,Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL));
  add(body,panel);station(panel);
  // Size the visible map against the actual insets, font scale and station controls.
  View viewport=(View)body.getParent();
  Runnable fit=()->{
   if(!frame.isAttachedToWindow()||viewport.getHeight()==0)return;
   int actions=panel.getChildCount()>=4?panel.getChildAt(2).getBottom():dp(145);
   int room=viewport.getHeight()-frame.getTop()-actions-dp(22);
   int height=Math.max(dp(215),Math.min(dp(660),room));
   if(frame.getLayoutParams().height!=height){frame.getLayoutParams().height=height;frame.requestLayout();}
  };
  panel.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->frame.post(fit));
  viewport.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->frame.post(fit));
 }
 void station(LinearLayout panel){
  panel.removeAllViews();Stop s=pin;
  if(s==null){label(panel,"Toca una parada para ver sus líneas y salidas.",16,true);return;}
  label(panel,s.name,21,true);
  List<String> lines=new ArrayList<>();net.byLine.forEach((k,v)->{if(v.contains(s))lines.add(k);});
  label(panel,"Parada "+s.id+(s.zone.isEmpty()?"":"  ·  Zona "+s.zone)+"  ·  Líneas "+String.join(", ",lines),14,false).setTextColor(blue);
  LinearLayout r=box(true);add(panel,r);
  primary(button(r,"Salidas",0,()->{from=s;to=null;goToSearch();}));
  button(r,"Ir aquí",0,()->{to=s;if(from==to)from=null;goToSearch();});
  star(r,s);
  button(panel,"Abrir en OpenStreetMap ↗",0,()->locate(s));
 }
 void goToSearch(){tab=2;before=change=false;time=null;save();}
 void stamp(){if(file().exists())label(body,"Copia local · "+Instant.ofEpochMilli(file().lastModified()).atZone(TZ).format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")),14,false);}
 void more(){
  label(body,"Datos y preferencias",24,true);stamp();if(net!=null)label(body,net.stops.size()+" paradas · "+net.lines.size()+" variantes",16,false);
  if(!busy){if(Network.permittedProvider(p))button(body,"Actualizar "+names()[p],R.drawable.mv_reloj,()->load(true));else{button(body,"Abrir copia local",R.drawable.mv_reloj,()->load(false));button(body,"Importar ZIP GTFS autorizado",R.drawable.mv_tarjeta,()->chooseGtfs(p,names()[p]));}}
  button(body,SettingsPanel.tr(this,"Ajustes","Settings","Configuració"),R.drawable.mv_mas,()->explore.settings());
  button(body,"Valenbisi · disponibilidad",R.drawable.mv_bici,()->Bikes.show(this));
  label(body,"Operadores y tarifas ↗",19,true);
  String[] links={"https://www.metrovalencia.es/","https://www.emtvalencia.es/","https://www.renfe.com/es/es/cercanias/cercanias-valencia","https://atmv.gva.es/"};
  int i=0;for(String s:new String[]{"Metrovalencia","EMT València","Renfe Cercanías","ATMV · SUMA"}){String u=links[i++];button(body,s,0,()->open(u));}
  label(body,"MouVLC "+SettingsPanel.build(this)+" · Independiente\nHorarios GTFS de FGV y MetroBus. Sin seguimiento. Favoritos y rutas recientes en este dispositivo. Las consultas externas utilizan Internet.",14,false);
 }
}

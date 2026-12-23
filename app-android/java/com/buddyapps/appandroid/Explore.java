package com.buddyapps.appandroid;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.*;
import android.view.*;
import android.widget.*;
import android.location.*;
import android.os.*;
import android.net.Uri;
import java.util.*;
import java.util.concurrent.*;
import static com.buddyapps.appandroid.Roads.*;
import static com.buddyapps.appandroid.Network.*;

class Explore {
 final MainActivity a;final SharedPreferences prefs;
 final ExecutorService worker=Executors.newSingleThreadExecutor();
 Future<?> calculation;Place start,end;Route route;int mode=1,token;boolean expanded,follow=true,locating,wasActive;
 String message="Preparando la red local…";
 Street map;FrameLayout root;LinearLayout panel,top;TextView prompt,guide,metrics;
 final String[] modes={"Coche","Moto","Bici","A pie","Transporte"};
 final int[] icons={R.drawable.nav_car,R.drawable.nav_arrow,R.drawable.nav_bike,R.drawable.nav_foot,R.drawable.nav_bus};
 final Runnable callback=()->sync();
 int dp(int x){return a.dp(x);}
 boolean yes(String k){return prefs.getBoolean(k,false);}
 int avoid(){return (yes("toll")?1:0)+(yes("highway")?2:0)+(yes("stairs")?4:0);}
 Explore(MainActivity activity){
  a=activity;prefs=a.prefs;Guide.listener=callback;
  if(Guide.active){route=Guide.route;end=Guide.end;mode=route.mode;wasActive=true;}
  if(Guide.roads==null)worker.execute(()->{
   try{Guide.roads=new Roads(a.getAssets().open("valencia.bin"));a.runOnUiThread(()->{message="";if(end!=null&&start!=null&&!Guide.active)plan();else refresh();});}
   catch(Exception e){a.runOnUiThread(()->{message="No se pudo leer el mapa local";refresh();});}
  });else message="";
 }
 void close(){if(Guide.listener==callback)Guide.listener=null;worker.shutdownNow();cancelGPS();}
 class Street extends Plot {
  Street(){super(Explore.this.a,null,s->{});stops=Collections.emptyList();zoom=14;}
  void hold(float x,float y){
   if(Guide.active)return;
   double lon=(cx+(x-getWidth()/2)/world())*360-180,lat=Math.toDegrees(Math.atan(Math.sinh(Math.PI*(1-2*(cy+(y-getHeight()/2)/world())))));
   choose(new Place(lat,lon,String.format(Locale.ROOT,"%.5f, %.5f",lat,lon)));
  }
  public boolean onTouchEvent(MotionEvent e){if(e.getAction()==MotionEvent.ACTION_MOVE)follow=false;return super.onTouchEvent(e);}
  void point(Canvas c,double lat,double lon,int color){
   float px=x(mx(lon)),py=y(my(lat));pen.setColor(Color.WHITE);c.drawCircle(px,py,10*u,pen);pen.setColor(color);c.drawCircle(px,py,7*u,pen);
  }
  protected void onDraw(Canvas c){
   c.drawColor(host.dark?0xff243443:0xffe6edf2);streets(c);
   Route r=Explore.this.route;
   if(r!=null){
    Path p=new Path();for(int i=0;i<r.lat.length;i++){float xx=x(mx(r.lon[i])),yy=y(my(r.lat[i]));if(i==0)p.moveTo(xx,yy);else p.lineTo(xx,yy);}
    pen.setStyle(Paint.Style.STROKE);pen.setStrokeWidth(9*u);pen.setColor(Color.WHITE);c.drawPath(p,pen);
    pen.setStrokeWidth(5*u);pen.setColor(r.mode==4?0xff008664:0xff1263d5);if(r.mode==8)pen.setPathEffect(new DashPathEffect(new float[]{6*u,8*u},0));c.drawPath(p,pen);pen.setPathEffect(null);pen.setStyle(Paint.Style.FILL);
   }
   if(start!=null)point(c,start.lat,start.lon,0xff086ada);if(end!=null)point(c,end.lat,end.lon,0xffec522a);
   if(Guide.fix!=null)point(c,Guide.fix.getLatitude(),Guide.fix.getLongitude(),0xff00886a);
  }
  void center(double lat,double lon,double z){cx=mx(lon);cy=my(lat);zoom=z;invalidate();}
  void fit(){
   if(route==null){Place p=end!=null?end:start;if(p!=null)center(p.lat,p.lon,15);return;}
   double l=1,t=1,b=0,r=0;for(int i=0;i<route.lat.length;i++){double x=mx(route.lon[i]),y=my(route.lat[i]);l=Math.min(l,x);r=Math.max(r,x);t=Math.min(t,y);b=Math.max(b,y);}
   int width=getWidth(),height=getHeight();if(width<1||height<1)return;
   int inset=top.getHeight(),bottom=panel.getHeight()+dp(24);
   if(land()){bottom=0;width-=panel.getWidth();}
   zoom=Math.min(17,Math.max(9,Math.log(Math.min(width*.72/Math.max(1e-8,r-l),Math.max(dp(80),height-inset-bottom)*.76/Math.max(1e-8,b-t))/(256*u))/Math.log(2)));
   cx=(l+r)/2+(getWidth()-width)/2/world();cy=(t+b)/2+(bottom-inset)/2/world();invalidate();
  }
 }
 boolean land(){return a.getResources().getConfiguration().orientation==2;}
 void floatView(View v,int w,int h,int g,int x,int y){
  FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(w,h,g);lp.setMargins(dp(x),dp(y),dp(x),dp(y));root.addView(v,lp);v.setElevation(dp(4));
 }
 TextView btn(LinearLayout l,String text,int icon,Runnable action){TextView v=a.button(l,text,icon,action);v.setTextSize(14);v.setMinHeight(dp(46));return v;}
 void show(){
  Guide.listener=callback;
  root=new FrameLayout(a);root.setBackgroundColor(a.bg);root.setOnApplyWindowInsetsListener((v,i)->{v.setPadding(i.getSystemWindowInsetLeft(),i.getSystemWindowInsetTop(),i.getSystemWindowInsetRight(),i.getSystemWindowInsetBottom());return i;});
  map=new Street();root.addView(map,-1,-1);top=a.box(false);panel=a.box(false);panel.setBackground(a.shape(a.card,24));panel.setPadding(dp(12),0,dp(12),dp(10));
  floatView(top,land()?dp(330):-1,-2,Gravity.TOP|Gravity.START,10,8);
  floatView(panel,land()?dp(305):-1,-2,Gravity.BOTTOM|Gravity.END,8,6);
  LinearLayout controls=a.box(false);
  for(int dir:new int[]{1,-1,0}){TextView z=btn(controls,dir==1?"+":dir<0?"−":"◎",0,()->{if(dir==0){follow=true;if(Guide.active)sync();else gps();}else map.change(map.zoom+dir,map.getWidth()/2,map.getHeight()/2);});z.setTextSize(23);z.setContentDescription(dir==0?"Mi ubicación":dir>0?"Ampliar":"Reducir");}
  floatView(controls,dp(52),-2,Gravity.CENTER_VERTICAL|Gravity.END,9,0);
  TextView credit=new TextView(a);credit.setText(" © OpenStreetMap contributors ");credit.setTextSize(11);credit.setTextColor(0xff103450);credit.setBackgroundColor(0xeeffffff);credit.setOnClickListener(v->a.open("https://www.openstreetmap.org/copyright"));
  floatView(credit,-2,-2,Gravity.BOTTOM|Gravity.START,10,0);
  panel.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->credit.setTranslationY(land()?-dp(5):-v.getHeight()-dp(9)));
  a.setContentView(root);root.requestApplyInsets();refresh();map.post(()->{if(Guide.active)sync();else map.fit();});
 }
 void refresh(){
  if(a.tab!=5||panel==null||a.isDestroyed())return;top.removeAllViews();panel.removeAllViews();
  if(Guide.active){
   guide=a.label(top,Guide.status,20,true);guide.setBackground(a.shape(0xff006354,20));guide.setTextColor(Color.WHITE);guide.setPadding(dp(16),dp(16),dp(16),dp(16));
   metrics=a.label(panel,"GPS",16,true);LinearLayout l=a.box(true);a.add(panel,l);
   btn(l,"Avisos",0,this::settings);btn(l,"Finalizar",0,()->a.stopService(new Intent(a,Guide.class))).setTextColor(0xffe64a32);
   sync();return;
  }
  prompt=btn(top,end==null?"¿Adónde vas?":end.name,R.drawable.nav_search,()->search(false,""));prompt.setSingleLine();prompt.setTextSize(18);prompt.setElevation(dp(3));
  LinearLayout choices=a.box(true);a.add(top,choices);choices.setBackground(a.shape(a.card,22));
  for(int i=0;i<5;i++){int j=i;TextView v=btn(choices,modes[i],0,()->{if(j==4){a.tab=0;if(a.net==null&&!a.busy)a.load(false);else a.go(0);}else{mode=1<<j;plan();}});
   boolean selected=(1<<j)==mode;android.graphics.drawable.Drawable icon=a.getDrawable(icons[i]).mutate();icon.setTint(selected?Color.WHITE:a.ink);v.setCompoundDrawablesWithIntrinsicBounds(null,icon,null,null);v.setPadding(0,dp(4),0,dp(4));v.setTextSize(11);if(j==4)v.setText("Bus / metro");if(selected)primary(v);
  }
  TextView handle=a.label(panel,expanded?"⌄":"━",14,true);handle.setGravity(Gravity.CENTER);handle.setPadding(0,0,0,0);handle.setOnClickListener(v->{expanded=!expanded;refresh();});
  panel.setOnTouchListener(new View.OnTouchListener(){float y;public boolean onTouch(View v,MotionEvent e){if(e.getAction()==0)y=e.getRawY();if(e.getAction()==1&&Math.abs(y-e.getRawY())>dp(25)){expanded=y>e.getRawY();refresh();}return true;}});
  handle.setOnTouchListener(panelTouch());
  if(route!=null){TextView v=a.label(panel,route.summary()+"  ·  Estimación",18,true);v.setTextColor(a.dark?0xff64e2b4:0xff00654c);v.setOnClickListener(w->steps());}
  else a.label(panel,message.isEmpty()?(end==null?"Explora València":"Elige el origen"):message,18,true);
  if(start!=null||end!=null){
   LinearLayout l=a.box(true);a.add(panel,l);TextView v=btn(l,start==null?"Elegir origen":start.name,0,()->search(true,""));v.setSingleLine();
   if(end!=null&&start!=null)btn(l,"⇅ Invertir",0,()->{Place p=start;start=end;end=p;plan();});
   btn(l,"Limpiar",0,()->{start=end=null;plan();});
  }else if(!land())a.label(panel,"Busca un lugar o mantén pulsado el mapa.",14,false);
  if(expanded&&!land()){
   LinearLayout l=a.box(true);a.add(panel,l);btn(l,"Casa",0,()->saved("Casa"));btn(l,"Trabajo",0,()->saved("Trabajo"));btn(l,"Coche",0,()->saved("Coche"));
   if(end!=null){l=a.box(true);a.add(panel,l);btn(l,"Guardar",0,()->save(end));btn(l,"Compartir",0,()->share(end));}
  }
  LinearLayout actions=a.box(true);a.add(panel,actions);btn(actions,"Más",0,this::menu);
  if(route!=null)btn(actions,"Pasos",0,this::steps);else btn(actions,"Avisos",0,this::settings);
  TextView action=btn(actions,route!=null?"Iniciar":end==null?"Buscar":start==null?"Usar GPS":"Calcular",0,()->{if(route!=null)begin();else if(end==null)search(false,"");else if(start==null)gps();else plan();});primary(action);
  map.invalidate();
 }
 View.OnTouchListener panelTouch(){return new View.OnTouchListener(){float y;public boolean onTouch(View v,MotionEvent e){if(e.getAction()==0)y=e.getRawY();if(e.getAction()==1){float dy=y-e.getRawY();expanded=Math.abs(dy)<dp(15)?!expanded:dy>0;refresh();}return true;}};}
 void primary(TextView t){t.setTextColor(Color.WHITE);t.setBackground(a.shape(0xff095fc8,22));}
 void toast(String s){Toast.makeText(a,s,Toast.LENGTH_LONG).show();}
 void sync(){
  if(a.isDestroyed()||a.tab!=5)return;
  if(!Guide.active){if(wasActive){wasActive=false;route=null;start=null;message="Guía finalizada";a.getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);refresh();}return;}
  if(!wasActive||guide==null){wasActive=true;refresh();return;}
  a.getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);route=Guide.route;guide.setText(Guide.status);
  Location l=Guide.fix;String info="Esperando GPS";
  if(l!=null&&route!=null){
   if(follow)map.center(l.getLatitude(),l.getLongitude(),16);
   int limit=route.limits[Guide.track.index];double remaining=route.dist[route.last()]-Guide.track.progress;
   info=meters(remaining)+" restantes · ±"+Math.round(l.getAccuracy())+" m"+(l.hasSpeed()?" · "+Math.round(l.getSpeed()*3.6)+" km/h":"")+(limit>0?" · Límite OSM "+limit:"");
  }
  metrics.setText(info);map.invalidate();
 }
 boolean back(){if(Guide.active){a.moveTaskToBack(true);return true;}if(expanded){expanded=false;refresh();return true;}if(end!=null){end=null;plan();return true;}return false;}
 void plan(){
  int id=++token;if(calculation!=null)calculation.cancel(true);route=null;message="";expanded=false;
  if(start==null||end==null||Guide.roads==null){refresh();map.fit();return;}
  Place s=start,d=end;int m=mode,skip=avoid();boolean shortWay=yes("short");message="Calculando…";refresh();
  calculation=worker.submit(()->{Route r=Guide.roads.route(s,d,m,skip,shortWay);a.runOnUiThread(()->{
   if(a.isDestroyed()||token!=id)return;route=r;message=r==null?"Sin ruta local · Revisa los puntos":"";refresh();map.post(()->map.fit());});});
 }
 void choose(Place p){new AlertDialog.Builder(a).setTitle(p.name).setItems(new String[]{"Ir aquí","Salir de aquí","Guardar lugar","Compartir punto"},(d,i)->{if(i==2)save(p);else if(i==3)share(p);else{if(i==0)end=p;else start=p;plan();}}).show();}
 void search(boolean origin,String initial){
  if(Guide.roads==null){toast("Preparando el índice local");return;}
  LinearLayout l=a.box(false);EditText q=new EditText(a);q.setHint("Calle, lugar o coordenadas");q.setSingleLine();l.addView(q,-1,dp(55));ListView list=new ListView(a);l.addView(list,-1,dp(328));
  AlertDialog dialog=new AlertDialog.Builder(a).setTitle(origin?"Origen":"Destino").setView(l).setNegativeButton("Cerrar",null).create();
  Runnable filter=()->{
   String query=q.getText().toString().trim();List<Place> found=new ArrayList<>();
   if(query.isEmpty()){for(String key:prefs.getAll().keySet())if(key.startsWith("place."))found.add(read(key));}
   else{
    try{String[] xy=query.split(",");double y=Double.parseDouble(xy[0]),x=Double.parseDouble(xy[1]);if(Math.abs(y)<85&&Math.abs(x)<180)found.add(new Place(y,x,query));}catch(Exception ignored){}
    found.addAll(Guide.roads.search(query,Math.toDegrees(Math.atan(Math.sinh(Math.PI*(1-2*map.cy)))),map.cx*360-180));
   }
   q.setError(query.length()>2&&found.isEmpty()?"Sin coincidencias locales":null);
   list.setAdapter(new ArrayAdapter<Place>(a,android.R.layout.simple_list_item_1,found){
    public View getView(int i,View v,ViewGroup g){TextView text=(TextView)super.getView(i,v,g);Place p=getItem(i);text.setSingleLine(false);text.setText(p.name+String.format(Locale.ROOT,"\n%.5f, %.5f",p.lat,p.lon));return text;}
   });
  };
  q.addTextChangedListener(new android.text.TextWatcher(){public void beforeTextChanged(CharSequence s,int x,int y,int z){}public void onTextChanged(CharSequence s,int x,int y,int z){}public void afterTextChanged(android.text.Editable e){filter.run();}});
  list.setOnItemClickListener((v,w,i,id)->{Place p=(Place)list.getItemAtPosition(i);dialog.dismiss();if(origin)start=p;else end=p;plan();});q.setText(initial);dialog.show();
 }
 void save(Place p){String[] labels={"Casa","Trabajo","Coche",p.name};new AlertDialog.Builder(a).setTitle("Guardar en el dispositivo").setItems(labels,(d,i)->{prefs.edit().putString("place."+labels[i],p.lat+","+p.lon).apply();toast("Guardado · "+labels[i]);}).show();}
 Place read(String k){String[] s=prefs.getString(k,"").split(",");return new Place(Double.parseDouble(s[0]),Double.parseDouble(s[1]),k.substring(6));}
 void saved(String name){String k="place."+name;if(prefs.contains(k)){end=read(k);plan();}else toast("Mantén pulsado el mapa para guardar "+name);}
 void share(Place p){a.startActivity(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,p.name+" https://www.openstreetmap.org/?mlat="+p.lat+"&mlon="+p.lon),"Compartir punto"));}
 void menu(){
  String[] labels={"Preferencias y avisos","Lugares guardados","Gasolineras","Aparcamientos","Carga eléctrica","Farmacias","Hospitales","Restaurantes","Valenbisi","Tráfico DGT ↗","Tema","Datos y licencias","Transporte público"};
  new AlertDialog.Builder(a).setTitle("MouVLC").setItems(labels,(d,i)->{
   if(i==0)settings();else if(i<=7)search(false,new String[]{"","","gasolinera","aparcamiento","cargador","farmacia","hospital","restaurante"}[i]);
   else if(i==8)Bikes.show(a);else if(i==9)a.open("https://www.dgt.es/conoce-el-estado-del-trafico/informacion-e-incidencias-de-trafico/");
   else if(i==10)new AlertDialog.Builder(a).setItems(new String[]{"Automático","Claro","Oscuro","AMOLED"},(x,j)->{prefs.edit().putInt("theme",j).apply();showTheme();}).show();
   else if(i==11)new AlertDialog.Builder(a).setMessage("MouVLC 2.0 beta · Red local de València y alrededores, 22 dic 2026. © OpenStreetMap contributors · ODbL 1.0, extracto Geofabrik. Sin tráfico en el cálculo. La ubicación se procesa en el dispositivo. El mapa solicita teselas de la zona visible. La señalización real tiene prioridad.").setPositiveButton("Licencia",(x,j)->a.open("https://www.openstreetmap.org/copyright")).show();
   else a.go(4);
  }).show();
 }
 void showTheme(){a.render();}
 void settings(){
  String[] keys={"voice","vibrate","turn","arrival","speed","tone","silent","short","toll","highway","stairs"};
  String[] title={"Voz","Vibración","Avisos de giro","Aviso de llegada","Exceso de velocidad · +5 km/h","Sonido breve","Silencio total","Ruta más corta","Evitar peajes","Evitar vías rápidas","Evitar escaleras"};
  LinearLayout l=a.box(false);ScrollView sc=new ScrollView(a);sc.addView(l);
  for(int i=0;i<(Guide.active?7:keys.length);i++){String k=keys[i];CheckBox c=new CheckBox(a);c.setText(title[i]);c.setChecked(prefs.getBoolean(k,i<5));c.setOnCheckedChangeListener((v,on)->prefs.edit().putBoolean(k,on).apply());l.addView(c,-1,dp(46));}
  TextView titleView=new TextView(a);titleView.setText("   Volumen de voz y sonido");l.addView(titleView);SeekBar bar=new SeekBar(a);bar.setProgress(prefs.getInt("volume",75));l.addView(bar,-1,dp(46));
  new AlertDialog.Builder(a).setTitle("Avisos y ruta").setView(sc).setPositiveButton("Listo",null).setOnDismissListener(d->{prefs.edit().putInt("volume",bar.getProgress()).apply();if(!Guide.active&&route!=null)plan();}).show();
 }
 void steps(){
  if(route==null)return;List<String> items=new ArrayList<>();for(int i=0;i<route.lat.length;i++)if(route.instructions[i]!=null)items.add(meters(route.dist[i])+"  ·  "+route.instructions[i]);
  new AlertDialog.Builder(a).setTitle(route.summary()).setItems(items.toArray(new String[0]),null).setNegativeButton("Cerrar",null).show();
 }
 boolean navigation;LocationListener once;
 boolean precise(){return a.checkSelfPermission("android.permission.ACCESS_FINE_LOCATION")==PackageManager.PERMISSION_GRANTED;}
 void request(boolean nav){
  navigation=nav;ArrayList<String> permissions=new ArrayList<>();
  if(!precise()){permissions.add("android.permission.ACCESS_COARSE_LOCATION");permissions.add("android.permission.ACCESS_FINE_LOCATION");}
  if(nav&&Build.VERSION.SDK_INT>=33&&a.checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=0)permissions.add("android.permission.POST_NOTIFICATIONS");
  if(permissions.isEmpty())permission();else a.requestPermissions(permissions.toArray(new String[0]),51);
 }
 void begin(){new AlertDialog.Builder(a).setTitle("Guía GPS · Beta").setMessage("Ruta estimada sin tráfico. Puede faltar información de giros, accesos y límites. Comprueba los puntos en el mapa y respeta las señales. El GPS seguirá activo hasta finalizar la guía.").setPositiveButton("Iniciar",(d,i)->request(true)).setNegativeButton("Cancelar",null).show();}
 void gps(){request(false);}
 void cancelGPS(){if(once!=null){a.getSystemService(LocationManager.class).removeUpdates(once);once=null;}}
 void permission(){
  if(!precise()){toast("Sin ubicación precisa puedes elegir el origen manualmente.");return;}
  LocationManager manager=a.getSystemService(LocationManager.class);
  if(!manager.isProviderEnabled("gps")){toast("GPS desactivado");return;}
  cancelGPS();
  if(navigation&&route!=null){
   Guide.route=route;Guide.end=end;Guide.shortest=yes("short");Guide.avoid=avoid();follow=true;
   a.startForegroundService(new Intent(a,Guide.class));return;
  }
  toast("Buscando señal GPS…");
  once=new LocationListener(){public void onLocationChanged(Location l){if(once!=this||!l.hasAccuracy()||l.getAccuracy()>40)return;cancelGPS();start=new Place(l.getLatitude(),l.getLongitude(),"Mi ubicación");plan();}
   public void onStatusChanged(String s,int i,Bundle b){}public void onProviderEnabled(String s){}public void onProviderDisabled(String s){}};
  manager.requestLocationUpdates("gps",1000,0,once);
  LocationListener target=once;new Handler(Looper.getMainLooper()).postDelayed(()->{if(once==target){cancelGPS();toast("Sin posición precisa. Elige un origen manual.");}},30000);
 }
}

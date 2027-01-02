package com.buddyapps.appandroid;
import android.app.*;
import android.content.*;
import android.graphics.Color;
import android.view.*;
import android.widget.*;
import java.util.*;
import java.io.*;
import java.util.concurrent.*;
import static com.buddyapps.appandroid.Roads.Place;

/** Download and switch small routable extracts. All imports run off the UI thread. */
final class Zones {
 final Explore e;
 final MainActivity a;
 final File dir;
 final ExecutorService io=Executors.newSingleThreadExecutor();
 Area.Download task;
 Future<?> job;
 int generation;
 volatile boolean closed;
 static volatile Towns towns;
 Zones(Explore e){
  this.e=e;a=e.a;dir=new File(a.getFilesDir(),"areas");
  io.execute(()->{
   try{if(towns==null)towns=new Towns(a.getAssets().open("towns.dat"));}catch(Exception ignored){}
  });
 }
 void close(){
  closed=true;generation++;
  if(task!=null)task.cancel();
  io.shutdownNow();
 }
 String stored(){return e.prefs.getString("zone","");}
 void init(){
  if(Guide.roads!=null)return;
  String id=stored();
  e.worker.execute(()->{
   Roads graph=null;
   if(id.matches("[-0-9._]+[.]mvz"))try{graph=Area.load(new File(dir,id));}catch(Exception ignored){}
   if(graph==null)try{graph=base();}catch(Exception ignored){}
   Roads ready=graph;
   a.runOnUiThread(()->{
    if(closed||a.isDestroyed()||Guide.roads!=null)return;
    if(ready==null){e.message="Mapa no disponible · Abre Mapas";e.refresh();return;}
    Guide.roads=ready;
    if(!id.isEmpty()&&ready.area==null){
     e.prefs.edit().remove("zone").apply();e.toast("No se pudo abrir la zona. Se ha recuperado el mapa incluido.");
    }
    e.message="";
    if(e.map!=null&&ready.area!=null&&e.end==null&&!Guide.active)frame(ready.area);
    if(e.end!=null&&!Guide.active)e.plan();else e.refresh();
    if(e.map!=null)e.map.invalidate();
   });
  });
 }
 Roads base()throws IOException{
  // The licensed ODbL graph is independent of the historical Catastro index.
  // Do not load or bundle the latter pending redistribution review.
  return new Roads(a.getAssets().open("valencia.bin"));
 }
 void frame(Area zone){
  if(e.map==null)return;
  int width=e.map.getWidth(),height=e.map.getHeight();
  double scale=width<=0?15:Math.log(Math.max(100,Math.min(width,height)*.78)/(256*e.map.u*(zone.east-zone.west)/360))/Math.log(2);
  e.follow=false;e.map.center(zone.lat,zone.lon,Math.max(11,Math.min(17,scale)));
 }
 void layer(int layer){
  boolean offline=layer==2;
  e.prefs.edit().putBoolean("offlineLayer",offline).putBoolean("aerial",layer==1).apply();
  e.map.localOnly=offline;e.map.aerial=layer==1;e.map.failed.clear();
  if(e.layerLabel!=null)e.layerLabel.run();e.map.invalidate();
 }
 void layers(){
  String[] rows={"Calles · OpenStreetMap","Vista aérea · España · PNOA","Callejero sin conexión","Descargar o cambiar de zona","Horarios oficiales sin conexión"};
  new AlertDialog.Builder(a).setTitle("Mapa").setSingleChoiceItems(rows,e.map.localOnly?2:e.map.aerial?1:0,(d,i)->{
   d.dismiss();if(i==3)open();else if(i==4)timetables();else layer(i);
  }).setNegativeButton("Cerrar",null).show();
 }
 int dp(int n){return a.dp(n);}
 TextView button(LinearLayout l,String text,Runnable run){
  TextView t=e.btn(l,text,0,run);t.setBackground(a.shape(a.bg,20));t.setMinHeight(dp(48));return t;
 }
 Dialog sheet(String title,LinearLayout content){
  Dialog d=new Dialog(a);d.requestWindowFeature(Window.FEATURE_NO_TITLE);
  LinearLayout body=a.box(false);body.setPadding(dp(14),dp(10),dp(14),dp(14));body.setBackground(a.shape(a.card,24));
  LinearLayout head=a.box(true);a.add(body,head);a.label(head,title,21,true);
  TextView close=new TextView(a);close.setText("×");close.setTextSize(25);close.setTextColor(a.ink);close.setGravity(Gravity.CENTER);close.setContentDescription("Cerrar");close.setOnClickListener(v->d.dismiss());head.addView(close,dp(48),dp(48));
  ScrollView sc=new ScrollView(a);sc.addView(content);body.addView(sc,-1,-2);d.setContentView(body);
  Window w=d.getWindow();w.setBackgroundDrawableResource(android.R.color.transparent);w.setGravity(Gravity.BOTTOM);w.setDimAmount(.3f);
  d.show();w.setLayout(Math.min(a.getResources().getDisplayMetrics().widthPixels-dp(12),dp(520)),-2);return d;
 }
 void open(){
  if(Guide.active){e.toast("Finaliza la guía para cambiar de zona");return;}
  if(job!=null&&!job.isDone()){e.toast("Hay una descarga en curso");return;}
  LinearLayout list=a.box(false);Dialog dialog=sheet("Mapas sin conexión",list);
  if(e.end!=null){
   Place destination=e.end;
   TextView dest=button(list,"Descargar alrededor de "+destination.name,()->{dialog.dismiss();configure(destination);});
   e.primary(dest);
  }
  TextView center=button(list,"Descargar centro del mapa",()->{
   dialog.dismiss();double y=e.map.latitude(e.map.cy),x=e.map.cx*360-180;
   configure(new Place(y,x,String.format(Locale.ROOT,"%.4f, %.4f",y,x)));
  });
  if(e.end==null)e.primary(center);
  button(list,"Buscar población",()->{dialog.dismiss();findTown();});
  a.label(list,"Guarda calles, lugares y rutas locales. La cobertura depende de OpenStreetMap. Las fotos y los horarios se gestionan aparte.",14,false);
  a.label(list,"En este dispositivo",16,true);
  String active=stored();
  TextView baseButton=button(list,"València y alrededores · Incluido"+(active.isEmpty()?" · En uso":""),()->{dialog.dismiss();activate(null);});
  baseButton.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
  for(Area item:Area.list(dir)){
   File file=new File(dir,item.id());
   String size=android.text.format.Formatter.formatFileSize(a,file.length());
   String date=item.sourceDate.length()>=10?item.sourceDate.substring(0,10):android.text.format.DateFormat.getDateFormat(a).format(new Date(item.created));
   TextView row=button(list,item.name+(active.equals(item.id())?" · En uso":"")+"\n"+item.size()+"  ·  "+size+"  ·  "+date,()->{dialog.dismiss();detail(item);});
   row.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);row.setPadding(dp(12),dp(10),dp(12),dp(10));
  }
  a.label(list,"© OpenStreetMap contributors · ODbL 1.0\nOverpass de Private.coffee · Localidades © GeoNames, CC BY 4.0",12,false);
 }
 void findTown(){
  if(towns==null){e.toast("El índice de poblaciones aún no está disponible");return;}
  LinearLayout l=a.box(false);Dialog d=sheet("Elegir población",l);
  EditText q=new EditText(a);q.setHint("Ciudad o pueblo");q.setSingleLine();q.setTextColor(a.ink);q.setHintTextColor(a.dark?0xffbacbd9:0xff546575);l.addView(q,-1,dp(54));
  LinearLayout results=a.box(false);l.addView(results);
  a.label(l,"GeoNames · CC BY 4.0",12,false);
  Runnable update=()->{
   results.removeAllViews();String key=q.getText().toString().trim();
   if(key.length()<2){a.label(results,"Escribe al menos dos letras.",14,false);return;}
   List<Place> hits=towns.search(key,7);
   for(Place p:hits)button(results,p.name,()->{d.dismiss();configure(p);});
   if(hits.isEmpty())a.label(results,"Sin coincidencias. También puedes centrar el mapa sobre la zona.",14,false);
  };
  q.addTextChangedListener(new android.text.TextWatcher(){
   public void onTextChanged(CharSequence t,int a,int b,int c){}
   public void beforeTextChanged(CharSequence t,int a,int b,int c){}
   public void afterTextChanged(android.text.Editable t){q.removeCallbacks(update);q.postDelayed(update,130);}
  });
  update.run();q.requestFocus();
  d.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE|WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE);
 }
 void detail(Area zone){
  LinearLayout l=a.box(false);Dialog dialog=sheet("Zona guardada",l);
  a.label(l,zone.name,20,true);a.label(l,zone.size()+" · "+zone.ways+" vías · "+zone.places+" referencias de búsqueda",14,false);
  e.primary(button(l,"Usar sin conexión",()->{dialog.dismiss();activate(zone);}));
  button(l,"Actualizar",()->{dialog.dismiss();configure(zone);});
  button(l,"Eliminar de este dispositivo",()->{
   if(stored().equals(zone.id())){e.toast("Cambia a otra zona antes de eliminar esta");return;}
   new AlertDialog.Builder(a).setTitle("¿Eliminar "+zone.name+"?").setMessage("Se borrará el mapa de esta zona. Se conservarán tus lugares guardados.")
    .setNegativeButton("Cancelar",null).setPositiveButton("Eliminar",(v,i)->{
     boolean done=new File(dir,zone.id()).delete();e.toast(done?"Mapa eliminado":"No se pudo eliminar");dialog.dismiss();open();
    }).show();
  });
 }
 void configure(Area zone){configure(new Place(zone.lat,zone.lon,zone.name),zone.side);}
 void configure(Place center){configure(center,2);}
 void configure(Place center,int size){
  if(Math.abs(center.lat)>84.96||Math.abs(center.lon)>179.75){e.toast("El centro está fuera de la cobertura");return;}
  LinearLayout l=a.box(false);Dialog d=sheet("Guardar mapa",l);
  EditText name=new EditText(a);name.setSingleLine();name.setTextColor(a.ink);name.setText(center.name);name.setContentDescription("Nombre de la zona");l.addView(name,-1,dp(54));
  LinearLayout choices=a.box(true);l.addView(choices,-1,-2);
  int[] selected={size};
  TextView subtitle=a.label(l,"",14,false);
  Runnable update=()->{
   for(int i=0;i<choices.getChildCount();i++){
    TextView t=(TextView)choices.getChildAt(i);
    if((1<<i)==selected[0])e.primary(t);else{t.setBackground(a.shape(a.bg,20));t.setTextColor(a.ink);}
   }
   Area area=new Area(center.name,center.lat,center.lon,selected[0]);
   subtitle.setText(area.size()+" · "+String.format(Locale.ROOT,"%.4f, %.4f",center.lat,center.lon));
   e.map.preview=area;frame(area);
  };
  for(int side:new int[]{1,2,4})button(choices,side+" km",()->{selected[0]=side;update.run();});
  a.label(l,"Private.coffee recibirá los límites de la zona y tu IP. Hasta 36 MB sin comprimir. En centros urbanos densos prueba primero 1 km. Sin fotos aéreas ni tráfico.",13,false);
  e.primary(button(l,"Descargar y usar",()->{
   Area selectedArea=new Area(name.getText().toString(),center.lat,center.lon,selected[0]);d.dismiss();
   if(new File(dir,selectedArea.id()).exists())new AlertDialog.Builder(a).setTitle("¿Actualizar esta zona?").setMessage("La versión anterior se conserva hasta que la nueva pase la validación.").setNegativeButton("Cancelar",null).setPositiveButton("Actualizar",(v,i)->download(selectedArea)).show();
   else download(selectedArea);
  }));
  d.setOnDismissListener(x->{if(e.map!=null){e.map.preview=null;e.map.invalidate();}});
  update.run();
 }
 void download(Area target){
  if(Guide.active||job!=null&&!job.isDone())return;
  LinearLayout l=a.box(false);Dialog d=sheet("Descargando mapa",l);
  a.label(l,target.name+" · "+target.size(),16,true);
  ProgressBar bar=new ProgressBar(a,null,android.R.attr.progressBarStyleHorizontal);bar.setIndeterminate(true);l.addView(bar,-1,dp(12));
  TextView status=a.label(l,"Preparando…",14,false);
  Area.Download transfer=new Area.Download();task=transfer;int id=++generation;
  button(l,"Cancelar",d::dismiss);
  d.setOnDismissListener(v->{if(generation==id&&task==transfer){generation++;transfer.cancel();if(job!=null)job.cancel(true);}});
  job=io.submit(()->{
   try{
    transfer.fetch(dir,target,s->a.runOnUiThread(()->{if(!closed&&id==generation)status.setText(s);}));
    a.runOnUiThread(()->{if(closed||id!=generation)return;task=null;d.dismiss();activate(target);});
   }catch(Exception err){
    a.runOnUiThread(()->{
     if(closed||id!=generation)return;
     task=null;d.dismiss();
     String msg=err instanceof IOException&&err.getMessage()!=null&&!err.getMessage().contains("http")?err.getMessage():"No se pudo importar esta zona. Prueba con un área más pequeña o más tarde.";
     new AlertDialog.Builder(a).setTitle("Mapa no descargado").setMessage(msg+"\nTus mapas guardados se conservan.").setNegativeButton("Cerrar",null).setPositiveButton("Revisar zona",(v,i)->configure(target)).show();
    });
   }
  });
 }
 void activate(Area item){
  if(closed||Guide.active)return;
  int id=++generation;
  e.cancelGPS();e.autoLocationStarted=true;e.message="Abriendo mapa…";e.refresh();
  io.execute(()->{
   try{
    Roads next=item==null?base():Area.load(new File(dir,item.id()));
    a.runOnUiThread(()->{
     if(closed||a.isDestroyed()||Guide.active||generation!=id)return;
     Guide.roads=next;e.prefs.edit().putString("zone",item==null?"":item.id()).apply();
     layer(2);
     if(e.start!=null&&!next.inRegion(e.start))e.start=null;
     if(e.end!=null&&!next.inRegion(e.end))e.end=null;
     e.national=false;e.compared.clear();e.selectedPublicStop=null;
     if(e.mode==16&&item!=null)e.mode=Roads.WALK;
     e.plan();
     if(item!=null)frame(item);else e.map.center((next.gridMinY+next.gridHeight*Roads.GRID_STEP*.5)/1e7,(next.gridMinX+next.gridWidth*Roads.GRID_STEP*.5)/1e7,14);
     e.toast((item==null?"València":item.name)+" · Callejero sin conexión");
    });
   }catch(Exception error){a.runOnUiThread(()->{if(!closed&&generation==id){e.message="No se pudo abrir el mapa";e.refresh();e.toast(e.message);}});}
  });
 }

 /** Official GTFS timetables that can be saved for a chosen part of Spain. */
 void timetables(){
  if(Guide.active){e.toast("Finaliza la guía para descargar horarios");return;}
  LinearLayout l=a.box(false);Dialog d=sheet("Horarios sin conexión",l);
  a.label(l,"Fuentes con permiso de descarga confirmado; las demás conservan la opción de importar un ZIP autorizado. No se distribuyen los archivos completos.",13,false);
  button(l,"Importar ZIP GTFS autorizado",()->{d.dismiss();a.chooseGtfs(3,"Red GTFS importada");});
  for(Catalog.Feed feed:Catalog.FEEDS){
   TextView row=button(l,feed.name+"\n"+feed.credit+" · "+feed.license+(feed.downloadable()?" · Descargar":" · Solo importar"),()->{d.dismiss();if(feed.downloadable())timetableArea(feed);else a.chooseGtfs(3,feed.name);});
   row.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);row.setPadding(dp(12),dp(8),dp(12),dp(8));
   if(feed.renfe)e.primary(row);
  }
  a.label(l,"Tren · Horario programado de Renfe, sin posición en directo. Consulta la licencia de cada operador antes de redistribuir.",12,false);
 }
 void timetableArea(Catalog.Feed feed){
  if(!feed.downloadable()){a.chooseGtfs(3,feed.name);return;}
  if(e.end!=null){
   Place p=e.end;new AlertDialog.Builder(a).setTitle("Zona de horarios").setItems(
    new String[]{"Alrededor de "+p.name,"Centro del mapa","Buscar población"},(d,i)->{
     if(i==0)timetableCenter(feed,p);
     else if(i==1){double y=e.map.latitude(e.map.cy),x=e.map.cx*360-180;timetableCenter(feed,new Place(y,x,String.format(Locale.ROOT,"%.3f, %.3f",y,x)));}
     else timetableTown(feed);
    }).show();
  }else{
   double y=e.map.latitude(e.map.cy),x=e.map.cx*360-180;
   timetableCenter(feed,new Place(y,x,String.format(Locale.ROOT,"%.3f, %.3f",y,x)));
  }
 }
 void timetableTown(Catalog.Feed feed){
  if(towns==null){e.toast("El índice de poblaciones aún no está disponible");return;}
  LinearLayout l=a.box(false);Dialog d=sheet("Elegir población",l);
  EditText q=new EditText(a);q.setHint("Ciudad o pueblo");q.setSingleLine();q.setTextColor(a.ink);q.setHintTextColor(a.dark?0xffbacbd9:0xff546575);l.addView(q,-1,dp(54));
  LinearLayout results=a.box(false);l.addView(results);
  Runnable update=()->{
   results.removeAllViews();String key=q.getText().toString().trim();
   if(key.length()<2){a.label(results,"Escribe al menos dos letras.",14,false);return;}
   List<Place> hits=towns.search(key,7);
   for(Place p:hits)button(results,p.name,()->{d.dismiss();timetableCenter(feed,p);});
   if(hits.isEmpty())a.label(results,"Sin coincidencias.",14,false);
  };
  q.addTextChangedListener(new android.text.TextWatcher(){
   public void onTextChanged(CharSequence t,int x,int y,int z){}
   public void beforeTextChanged(CharSequence t,int x,int y,int z){}
   public void afterTextChanged(android.text.Editable t){q.removeCallbacks(update);q.postDelayed(update,130);}
  });
  update.run();q.requestFocus();
  d.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE|WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE);
 }
 void timetableCenter(Catalog.Feed feed,Place center){
  LinearLayout l=a.box(false);Dialog d=sheet("Guardar horarios",l);
  a.label(l,feed.name+" · "+center.name,16,true);
  LinearLayout choices=a.box(true);l.addView(choices);
  int[] selected={feed.renfe?1:0};
  String[] captions=feed.renfe?new String[]{"± 0,25° (~55 km)","± 0,5° (~110 km)","± 1° (~220 km)"}:new String[]{"Zona del operador","± 0,25° (~55 km)","± 0,5° (~110 km)"};
  TextView subtitle=a.label(l,"",13,false);
  TextView[] btns=new TextView[3];
  Runnable update=()->{
   for(int i=0;i<3;i++){if(i==selected[0])e.primary(btns[i]);else{btns[i].setBackground(a.shape(a.bg,20));btns[i].setTextColor(a.ink);}}
   double half=halfSpan(feed,selected[0]);
   double cos=Math.max(.25,Math.cos(Math.toRadians(center.lat)));
   subtitle.setText(String.format(Locale.ROOT,"%.3f–%.3f N · %.3f–%.3f O · hasta 45 MB",center.lat-half,center.lat+half,center.lon-half/cos,center.lon+half/cos));
  };
  for(int i=0;i<3;i++){int k=i;btns[k]=button(choices,captions[k],()->{selected[0]=k;update.run();});btns[k].setTextSize(12);}
  a.label(l,feed.credit+" · "+feed.license+"\nEl servidor recibe tu IP y los límites de descarga; no se envía tu ubicación GPS.",12,false);
  e.primary(button(l,"Descargar y usar",()->{
   double half=halfSpan(feed,selected[0]);d.dismiss();
   downloadTimetable(feed,center.lat,center.lon,half);
  }));
  update.run();
 }
 static double halfSpan(Catalog.Feed feed,int choice){
  if(!feed.renfe&&choice==0)return feed.span;
  return new double[]{.25,.5,1.0}[Math.min(2,choice)];
 }
 void downloadTimetable(Catalog.Feed feed,double lat,double lon,double half){
  if(!feed.downloadable()){a.chooseGtfs(3,feed.name);return;}
  if(job!=null&&!job.isDone()){e.toast("Hay una descarga en curso");return;}
  LinearLayout l=a.box(false);Dialog d=sheet("Descargando horarios",l);
  a.label(l,feed.name,16,true);
  ProgressBar bar=new ProgressBar(a,null,android.R.attr.progressBarStyleHorizontal);bar.setIndeterminate(true);l.addView(bar,-1,dp(12));
  TextView status=a.label(l,"Preparando…",14,false);int id=++generation;
  button(l,"Cancelar",d::dismiss);
  d.setOnDismissListener(v->{if(generation==id){generation++;if(job!=null)job.cancel(true);}});
  job=io.submit(()->{
   try{
    double cos=Math.max(.25,Math.cos(Math.toRadians(lat)));
    double south=lat-half,north=lat+half,west=lon-half/cos,east=lon+half/cos;
    File target=feed.renfe
     ?new File(new File(a.getFilesDir(),"renfe"),Catalog.regionId(south,north,west,east)+".zip")
     :new File(a.getFilesDir(),"feed3.zip");
    Catalog.Status say=s->a.runOnUiThread(()->{if(!closed&&id==generation)status.setText(s);});
    Network installed=Catalog.install(feed,lat,lon,half,target,say);
    a.runOnUiThread(()->{
     if(closed||id!=generation)return;
     task=null;d.dismiss();
     if(feed.renfe){
      e.renfeCache.clear();e.publicRide=null;e.publicRides=Collections.emptyList();e.publicQueried=false;
      if(a.p==2)e.plan();
      e.toast("Horarios de Renfe guardados para "+String.format(Locale.ROOT,"%.2f, %.2f",lat,lon));
     }else{
      a.p=3;a.cache[3]=null;a.net=null;
      a.prefs.edit().putInt("provider",3).putString("customName",feed.name).putString("customCredit",feed.credit+" · "+feed.license+" · subconjunto local").putString("customSourceDate",installed.sourceModified.isEmpty()?"no facilitada":installed.sourceModified).apply();
      e.start=null;e.end=null;e.publicRide=null;e.publicRides=Collections.emptyList();e.publicQueried=false;
      a.load(false);e.plan();
      e.toast("Red cargada · "+feed.name);
     }
    });
   }catch(Exception err){
    a.runOnUiThread(()->{
     if(closed||id!=generation)return;
     task=null;d.dismiss();
     new AlertDialog.Builder(a).setTitle("Horarios no descargados")
      .setMessage(err.getMessage()==null?"Comprueba la conexión o prueba una zona más pequeña.":err.getMessage()+"\nNo se ha modificado ninguna red instalada.")
      .setNegativeButton("Cerrar",null).show();
    });
   }
  });
 }
}

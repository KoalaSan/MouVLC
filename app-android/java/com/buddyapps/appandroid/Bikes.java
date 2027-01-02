package com.buddyapps.appandroid;
import android.app.*;
import android.widget.*;
import java.net.*;
import java.io.*;
import java.util.*;
import org.json.*;
class Bikes {
 static long lastRequest,blockedUntil;
 static synchronized boolean claim(){long now=System.currentTimeMillis();if(now<blockedUntil||now-lastRequest<60000)return false;lastRequest=now;return true;}
 static synchronized void throttle(String header){blockedUntil=RouteServicePolicy.retryUntil(System.currentTimeMillis(),header);}
 static void show(MainActivity a){
  TextView info=new TextView(a);info.setPadding(32,20,32,20);info.setText("Consultando CityBikes…");
  LinearLayout l=a.box(false);l.addView(info);
  AlertDialog dialog=new AlertDialog.Builder(a).setTitle("Valenbisi").setView(l).setNegativeButton("Cerrar",null).show();
  if(!claim()){info.setText("Espera un minuto para volver a consultar CityBikes.");return;}
  new Thread(()->{
   HttpURLConnection h=null;
   try{
    h=(HttpURLConnection)new URL("https://api.citybik.es/v2/networks/valenbisi").openConnection();h.setUseCaches(false);h.setConnectTimeout(12000);h.setReadTimeout(15000);
    h.setRequestProperty("User-Agent",RouteServicePolicy.userAgent(a.getPackageManager().getPackageInfo(a.getPackageName(),0).versionName));
    int code=h.getResponseCode();if(code==429||code==503)throttle(h.getHeaderField("Retry-After"));if(code!=200)throw new IOException();
    String data;try(InputStream in=h.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream()){byte[] bytes=new byte[8192];int n;while((n=in.read(bytes))!=-1){if(out.size()+n>3000000)throw new IOException();out.write(bytes,0,n);}data=out.toString("UTF-8");}
    JSONArray arr=new JSONObject(data).getJSONObject("network").getJSONArray("stations");ArrayList<String> items=new ArrayList<>();
    for(int i=0;i<arr.length();i++){
     JSONObject s=arr.getJSONObject(i),e=s.getJSONObject("extra");
     items.add(e.optString("address",s.getString("name"))+"\n"+s.getString("free_bikes")+" bicis · "+s.getString("empty_slots")+(s.optInt("empty_slots")==1?" hueco · ":" huecos · ")+e.optString("slots","—")+" plazas"+(e.optBoolean("renting")?"":" · Sin préstamo")+"\n"+e.optString("last_updated","Sin fecha").replace("T"," "));
    }
    Collections.sort(items);a.runOnUiThread(()->{
     if(!dialog.isShowing())return;info.setText("Valenbisi · réplica JCDecaux vía CityBikes\n"+items.size()+" estaciones · Datos en tiempo de consulta · Pueden estar desactualizados.");
     EditText q=new EditText(a);q.setHint("Buscar calle");l.addView(q);ListView list=new ListView(a);l.addView(list,-1,a.dp(340));
     ArrayAdapter<String> adapter=new ArrayAdapter<>(a,android.R.layout.simple_list_item_1,items);list.setAdapter(adapter);
     q.addTextChangedListener(new android.text.TextWatcher(){public void beforeTextChanged(CharSequence s,int x,int y,int z){}public void onTextChanged(CharSequence s,int x,int y,int z){adapter.getFilter().filter(s);}public void afterTextChanged(android.text.Editable s){}});
    });
   }catch(Exception e){a.runOnUiThread(()->info.setText("Sin datos de CityBikes. Vuelve a intentarlo más tarde."));}finally{if(h!=null)h.disconnect();}
  }).start();
 }
}

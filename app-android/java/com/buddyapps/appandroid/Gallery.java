package com.buddyapps.appandroid;
import android.app.*;
import android.graphics.*;
import android.widget.*;
import android.text.Html;
import org.json.*;
import java.util.*;
import java.net.*;
import java.io.*;

final class Gallery {
 static long blockedUntil;
 static byte[] read(String url)throws Exception{
  if(System.currentTimeMillis()<blockedUntil)throw new IOException("Wikimedia temporalmente limitado");
  URL u=new URL(url);
  if(!u.getProtocol().equals("https")||!u.getHost().endsWith(".wikimedia.org"))throw new IOException();
  HttpURLConnection h=(HttpURLConnection)u.openConnection();
  h.setRequestProperty("User-Agent","MouVLC/2.0 (Android; https://github.com/KoalaSan/MouVLC)");
  h.setConnectTimeout(7000);h.setReadTimeout(10000);h.setUseCaches(false);
  int code=h.getResponseCode();if(code==429||code==503)blockedUntil=RouteServicePolicy.retryUntil(System.currentTimeMillis(),h.getHeaderField("Retry-After"));
  if(code!=200){h.disconnect();throw new IOException();}
  try(InputStream in=h.getInputStream();ByteArrayOutputStream data=new ByteArrayOutputStream()){
   byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1){if(data.size()+n>2500000)throw new IOException();data.write(b,0,n);}
   return data.toByteArray();
  }finally{h.disconnect();}
 }
 static void open(MainActivity a,Roads.Place p){
  new AlertDialog.Builder(a).setTitle("Fotos de los alrededores")
   .setMessage("Wikimedia Commons recibirá las coordenadas del destino y tu IP. Las fotos cercanas pueden mostrar otros lugares.")
   .setNegativeButton("Cancelar",null).setPositiveButton("Ver fotos",(v,i)->load(a,p)).show();
 }
 static void load(MainActivity a,Roads.Place p){
  ScrollView scroll=new ScrollView(a);LinearLayout body=a.box(false);scroll.addView(body);body.setBackgroundColor(a.card);
  TextView info=a.label(body,"Buscando imágenes…",14,false);
  AlertDialog dialog=new AlertDialog.Builder(a).setTitle("Cerca de "+p.name).setView(scroll).setNegativeButton("Cerrar",null).show();
  new Thread(()->{
   boolean any=false;
   try{
    String api="https://commons.wikimedia.org/w/api.php?action=query&generator=geosearch&ggscoord="+p.lat+"%7C"+p.lon+"&ggsradius=1000&ggsnamespace=6&ggslimit=6&prop=imageinfo&iiprop=url%7Cextmetadata&iiurlwidth=500&format=json";
    JSONObject pages=new JSONObject(new String(read(api),"UTF-8")).getJSONObject("query").getJSONObject("pages");
    Iterator<String> keys=pages.keys();int count=0;
    while(keys.hasNext()&&count<3&&dialog.isShowing()){
     JSONObject page=pages.getJSONObject(keys.next());
     try{
      JSONObject pic=page.getJSONArray("imageinfo").getJSONObject(0),meta=pic.getJSONObject("extmetadata");
      String author=Html.fromHtml(meta.getJSONObject("Artist").getString("value"),0).toString().trim();
      String license=meta.getJSONObject("LicenseShortName").getString("value");
      String licenseUrl=meta.optJSONObject("LicenseUrl")==null?"":meta.getJSONObject("LicenseUrl").optString("value");
      boolean pd=license.equals("Public domain"),cc=license.startsWith("CC BY ")||license.startsWith("CC BY-SA ")||license.equals("CC0");
      if(author.isEmpty()||!pd&&!cc||cc&&!licenseUrl.matches("https?://creativecommons[.]org/.*"))continue;
      byte[] raw=read(pic.getString("thumburl"));BitmapFactory.Options opts=new BitmapFactory.Options();opts.inJustDecodeBounds=true;
      BitmapFactory.decodeByteArray(raw,0,raw.length,opts);if(opts.outHeight>1800||opts.outWidth>900)continue;
      Bitmap bitmap=BitmapFactory.decodeByteArray(raw,0,raw.length);if(bitmap==null)continue;
      String credit=page.getString("title").replace("File:","")+"\n"+author+" · "+license+" · miniatura · Commons ↗";
      String link="https://commons.wikimedia.org/?curid="+page.getLong("pageid");
      any=true;count++;
      a.runOnUiThread(()->{
       if(a.isDestroyed()||!dialog.isShowing())return;
       info.setText("En un radio de 1 km · Toca para ver la fuente");
       ImageView image=new ImageView(a);image.setImageBitmap(bitmap);image.setAdjustViewBounds(true);image.setContentDescription(credit);
       body.addView(image,-1,-2);image.setOnClickListener(v->a.open(link));a.label(body,credit,13,false).setOnClickListener(v->a.open(link));
       if(cc)a.label(body,licenseUrl,12,false).setOnClickListener(v->a.open(licenseUrl));
      });
     }catch(Exception ignored){}
    }
   }catch(Exception ignored){}
   if(!any)a.runOnUiThread(()->info.setText("No se pudieron cargar fotos cercanas. Comprueba la conexión o prueba otro destino."));
  },"Wikimedia").start();
 }
}

package com.buddyapps.appandroid;
import android.app.Dialog;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.*;
import android.widget.*;

/** Original, optional three-step setup. Never requests a permission or sends data. */
final class WelcomeFlow {
 private final MainActivity a;private final boolean first;
 private final Dialog dialog;private final LinearLayout root,body,footer;
 private final TextView stepText,back;private final ScrollView scroll;private int drawnStep=-1;
 private final int ink,muted,surface,card,accent,accentInk,purple;
 private int step,theme;private boolean offline,voice;
 WelcomeFlow(MainActivity a,boolean first){
  this.a=a;this.first=first;
  theme=a.prefs.getInt("theme",0);offline=a.prefs.getBoolean("offlineLayer",false);voice=a.prefs.getBoolean("voice",true);
  ink=a.dark?0xffe7eee8:0xff19251f;muted=a.dark?0xffb5c7be:0xff4a5b52;
  surface=a.dark?0xff101813:0xfff5f8f5;card=a.dark?0xff202d26:0xffe7efe8;accent=a.dark?0xffa4efc6:0xff236b4c;accentInk=a.dark?0xff123325:Color.WHITE;purple=a.dark?0xffe1c2ff:0xff6d458b;
  dialog=new Dialog(a,a.dark?android.R.style.Theme_Material_NoActionBar:android.R.style.Theme_Material_Light_NoActionBar);dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
  root=col();root.setBackgroundColor(surface);root.setOnApplyWindowInsetsListener((v,i)->{v.setPadding(i.getSystemWindowInsetLeft(),i.getSystemWindowInsetTop(),i.getSystemWindowInsetRight(),i.getSystemWindowInsetBottom());return i;});
  LinearLayout head=new LinearLayout(a);head.setGravity(Gravity.CENTER_VERTICAL);head.setPadding(d(8),d(4),d(16),d(4));
  back=text("‹",30,accent,true);back.setGravity(Gravity.CENTER);back.setContentDescription(t("Volver","Back","Arrere"));back.setOnClickListener(v->{if(step>0){step--;draw();}else dialog.dismiss();});head.addView(back,d(52),d(56));
  stepText=text("",15,purple,true);head.addView(stepText,new LinearLayout.LayoutParams(0,-2,1));root.addView(head,-1,-2);
  scroll=new ScrollView(a);scroll.setFillViewport(true);body=col();body.setPadding(d(20),d(8),d(20),d(16));scroll.addView(body,-1,-2);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
  footer=col();footer.setPadding(d(20),d(6),d(20),d(12));root.addView(footer,-1,-2);
  dialog.setContentView(root);dialog.setCancelable(true);
  dialog.setOnDismissListener(v->{if(a.welcomeDialog==dialog)a.welcomeDialog=null;
   if(a.destroying){a.onboardingActive=false;return;}
   if(first&&a.onboardingActive)a.finishOnboarding();else{a.onboardingActive=false;a.getWindow().getDecorView().post(a::firstLaunchOrChecks);}
  });
 }
 static void show(MainActivity a,boolean first){if(!Guide.active&&!a.isFinishing()&&!a.isDestroyed()&&!a.destroying){a.onboardingActive=true;new WelcomeFlow(a,first).open();}}
 private void open(){draw();a.welcomeDialog=dialog;dialog.show();Window w=dialog.getWindow();if(w!=null){w.setBackgroundDrawableResource(android.R.color.transparent);w.setLayout(-1,-1);w.setStatusBarColor(surface);w.setNavigationBarColor(surface);w.getDecorView().setSystemUiVisibility(a.dark?0:View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);}root.requestApplyInsets();}
 private String t(String es,String en,String ca){return SettingsPanel.tr(a,es,en,ca);}
 private int d(int n){return a.dp(n);}
 private LinearLayout col(){LinearLayout l=new LinearLayout(a);l.setOrientation(LinearLayout.VERTICAL);return l;}
 private TextView text(String value,int sp,int color,boolean bold){TextView v=new TextView(a);v.setText(value);v.setTextSize(sp);v.setTextColor(color);v.setTypeface(Typeface.create(bold?"sans-serif-medium":"sans-serif",Typeface.NORMAL));v.setPadding(0,d(5),0,d(5));return v;}
 private void title(String value,String subtitle){body.addView(text(value,29,ink,true),-1,-2);body.addView(text(subtitle,16,muted,false),-1,-2);}
 private void info(String title,String desc){LinearLayout item=col();item.setPadding(d(14),d(10),d(14),d(10));item.setBackground(a.shape(card,22));item.addView(text(title,18,accent,true));item.addView(text(desc,15,ink,false));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=d(9);body.addView(item,lp);}
 private void action(String value,boolean primary,Runnable work){Button b=new Button(a);b.setAllCaps(false);b.setText(value);b.setTextSize(16);b.setMinHeight(d(48));b.setTextColor(primary?accentInk:ink);b.setBackground(a.shape(primary?accent:card,26));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=d(6);footer.addView(b,lp);b.setOnClickListener(v->work.run());}
 private void option(String title,boolean selected,Runnable change){TextView x=text(title,16,selected?accent:ink,true);x.setPadding(d(14),d(12),d(14),d(12));x.setMinHeight(d(52));x.setBackground(a.shape(selected?(a.dark?0xff345946:0xffb1eccd):card,20));x.setClickable(true);x.setFocusable(true);x.setSelected(selected);if(selected)x.setContentDescription(title+" · "+t("Seleccionado","Selected","Seleccionat"));x.setOnClickListener(v->{change.run();draw();});LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=d(6);body.addView(x,lp);}
 private void draw(){
  int previous=drawnStep;drawnStep=step;int scrollY=previous==step?scroll.getScrollY():0;
  stepText.setText(t("Paso ","Step ","Pas ")+(step+1)+t(" de 3"," of 3"," de 3"));body.removeAllViews();footer.removeAllViews();
  if(step==0){
   ImageView icon=new ImageView(a);icon.setImageResource(R.mipmap.mouvlc_nocturne);icon.setContentDescription("MouVLC");LinearLayout.LayoutParams size=new LinearLayout.LayoutParams(d(110),d(110));size.gravity=Gravity.CENTER;body.addView(icon,size);
   title(t("Bienvenido a MouVLC","Welcome to MouVLC","Benvingut a MouVLC"),t("Elige tu forma de viajar, sin cuentas ni publicidad.","Choose how you travel, without accounts or ads.","Tria com viatges, sense comptes ni publicitat."));
   info(t("Mapas y rutas","Maps and routes","Mapes i rutes"),t("Coche, moto, bicicleta, a pie y transporte público. El mapa local funciona sin conexión cuando hay cobertura.","Drive, ride, cycle, walk or use public transit. The local map works offline where covered.","Cotxe, moto, bici, a peu i transport públic. El mapa local funciona sense connexió quan hi ha cobertura."));
   info(t("Privacidad desde el inicio","Privacy from the start","Privacitat des del principi"),t("Los lugares guardados se quedan en tu dispositivo. La ubicación se pide sólo al utilizar una función que la necesita.","Saved places stay on your device. Location is requested only when a feature needs it.","Els llocs guardats es queden al dispositiu. La ubicació es demana només quan una funció la necessita."));
   action(t("Continuar","Continue","Continua"),true,()->{step=1;draw();});
  }else if(step==1){
   title(t("Tu mapa, a tu manera","Your map, your way","El teu mapa, a la teua manera"),t("Puedes cambiarlo en Ajustes cuando quieras.","Change these settings any time.","Pots canviar-ho en Configuració quan vullgues."));
   body.addView(text(t("Apariencia","Appearance","Aparença"),17,purple,true));
   String[] names={t("Automático","System","Automàtic"),t("Claro","Light","Clar"),t("Oscuro","Dark","Fosc"),"AMOLED"};
   for(int i=0;i<names.length;i++){final int value=i;option(names[i],theme==i,()->theme=value);}
   body.addView(text(t("Mapa inicial","Default map","Mapa inicial"),17,purple,true));
   option(t("Calles · Online","Streets · Online","Carrers · En línia"),!offline,()->offline=false);
   option(t("Callejero sin conexión","Offline street map","Carrer sense connexió"),offline,()->offline=true);
   action(t("Continuar","Continue","Continua"),true,()->{step=2;draw();});
  }else{
   title(t("Listo para viajar","Ready to travel","A punt per a viatjar"),t("Activa sólo los avisos que te resulten útiles.","Enable only the guidance you find useful.","Activa només els avisos que et resulten útils."));
   info(t("Rutas orientativas","Estimated routes","Rutes orientatives"),t("Respeta siempre la señalización y las condiciones reales. Los horarios programados pueden cambiar.","Always follow real-world signs and conditions. Scheduled times may change.","Respecta la senyalització i les condicions reals. Els horaris poden canviar."));
   option(t("Voz de navegación activada","Voice guidance on","Veu de navegació activada"),voice,()->voice=true);
   option(t("Voz de navegación desactivada","Voice guidance off","Veu de navegació desactivada"),!voice,()->voice=false);
   info(t("Actualizaciones y diagnóstico","Updates and diagnostics","Actualitzacions i diagnòstic"),t("GitHub ofrece nuevas versiones. Tú decides cuándo instalar. Los informes locales no contienen tus ubicaciones.","GitHub provides updates. You choose when to install. Local reports omit your locations.","GitHub oferix versions. Tu decidixes quan instal·lar-les. Els informes locals no inclouen ubicacions."));
   action(t("Empezar","Get started","Comença"),true,()->{
    a.prefs.edit().putInt("theme",theme).putBoolean("offlineLayer",offline).putBoolean("voice",voice).apply();dialog.dismiss();a.render();
   });
  }
  action(t("Más tarde","Later","Més tard"),false,dialog::dismiss);scroll.post(()->scroll.scrollTo(0,scrollY));
 }
}

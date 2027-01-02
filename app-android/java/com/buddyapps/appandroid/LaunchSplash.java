package com.buddyapps.appandroid;
import android.animation.ValueAnimator;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.*;
import android.widget.*;
import java.util.concurrent.atomic.AtomicBoolean;

/** Native original launch treatment, once per process; no permissions, ads or network. */
final class LaunchSplash {
 private static final AtomicBoolean PLAYED=new AtomicBoolean();
 private static final int PAPER=0xff0c1511,GREEN=0xffa4efc6,LILAC=0xffddbeff;
 static boolean shouldPlay(){return !PLAYED.get()&&!Guide.active;}
 static void show(MainActivity a){
  if(Guide.active||a.isFinishing()||!PLAYED.compareAndSet(false,true))return;
  ViewGroup decor=(ViewGroup)a.getWindow().getDecorView();
  FrameLayout overlay=new FrameLayout(a);
  overlay.setBackgroundColor(PAPER);overlay.setClickable(true);overlay.setFocusable(true);
  overlay.setElevation(a.dp(30));overlay.setContentDescription("MouVLC");
  LinearLayout hero=new LinearLayout(a);hero.setOrientation(LinearLayout.VERTICAL);hero.setGravity(Gravity.CENTER);hero.setPadding(a.dp(24),a.dp(24),a.dp(24),a.dp(24));
  ImageView icon=new ImageView(a);icon.setImageResource(R.mipmap.mouvlc_nocturne);icon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);hero.addView(icon,a.dp(120),a.dp(120));
  TextView title=new TextView(a);title.setText("MouVLC");title.setGravity(Gravity.CENTER);title.setTextColor(GREEN);title.setTextSize(34);title.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));hero.addView(title,-1,-2);
  TextView subtitle=new TextView(a);subtitle.setText(SettingsPanel.tr(a,"Navegación a tu ritmo","Navigation at your pace","Navega al teu ritme"));subtitle.setTextColor(LILAC);subtitle.setGravity(Gravity.CENTER);subtitle.setTextSize(16);hero.addView(subtitle,-1,-2);
  FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(-1,-2,Gravity.CENTER);overlay.addView(hero,lp);
  a.launchOverlay=overlay;decor.addView(overlay,new ViewGroup.LayoutParams(-1,-1));
  boolean motion=ValueAnimator.areAnimatorsEnabled();
  if(motion){hero.setAlpha(.7f);hero.setScaleX(.95f);hero.setScaleY(.95f);hero.animate().alpha(1).scaleX(1).scaleY(1).setDuration(210).start();}
  overlay.postDelayed(()->{if(a.launchOverlay!=overlay)return;
   if(motion)overlay.animate().alpha(0).setDuration(140).withEndAction(()->dismiss(a)).start();else dismiss(a);
  },motion?340:180);
 }
 static boolean dismiss(MainActivity a){
  View overlay=a.launchOverlay;if(overlay==null)return false;a.launchOverlay=null;overlay.animate().cancel();
  if(overlay.getParent() instanceof ViewGroup)((ViewGroup)overlay.getParent()).removeView(overlay);
  if(!a.destroying&&!a.isDestroyed()&&!a.isFinishing())a.getWindow().getDecorView().post(a::firstLaunchOrChecks);
  return true;
 }
}

package com.buddyapps.appandroid;
public final class MouApplication extends android.app.Application {
 @Override public void onCreate(){super.onCreate();CrashLog.install(this);}
}

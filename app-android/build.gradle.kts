import java.util.Properties
plugins { id("com.android.application") version "9.5.3" }
val releaseInfo = Properties().apply { file("app.properties").inputStream().use { load(it) } }
android {
 namespace = "com.buddyapps.appandroid"
 compileSdk = 36
 defaultConfig {
  applicationId = "com.buddyapps.appandroid"
  minSdk = 26
  targetSdk = 36
  versionCode = releaseInfo.getProperty("versionCode").toInt()
  versionName = releaseInfo.getProperty("versionName")
 }
 sourceSets["main"].apply {
  manifest.srcFile("StudioManifest.xml")
  java.srcDirs("java")
  res.srcDirs("res")
  assets.srcDirs("assets")
 }
}

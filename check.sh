set -eu
if [ -d /usr/lib/jvm/java-17-openjdk ]; then export PATH=/usr/lib/jvm/java-17-openjdk/bin:$PATH; fi
mkdir -p build
javac --release 8 -d build app-android/java/*/*/*/Network.java app-android/java/*/*/*/Roads.java app-android/java/*/*/*/Area*.java app-android/java/*/*/*/Towns.java app-android/java/*/*/*/RouteServicePolicy.java app-android/java/*/*/*/Catalog.java RoadTest.java Replay.java GtfsGateTest.java
java -Xmx192m -ea -cp build com.buddyapps.appandroid.RoadTest
java -Xmx192m -ea -cp build com.buddyapps.appandroid.Replay
java -Xmx192m -ea -cp build com.buddyapps.appandroid.GtfsGateTest
javac --release 8 -d build app-android/java/com/buddyapps/appandroid/UpdatePolicy.java UpdatePolicyTest.java
java -ea -cp build com.buddyapps.appandroid.UpdatePolicyTest

javac -d build app-android/java/com/buddyapps/appandroid/RouteServicePolicy.java RouteServicePolicyTest.java
java -ea -cp build com.buddyapps.appandroid.RouteServicePolicyTest

javac --release 8 -d build app-android/java/com/buddyapps/appandroid/GpsPolicy.java GpsPolicyTest.java
java -ea -cp build com.buddyapps.appandroid.GpsPolicyTest

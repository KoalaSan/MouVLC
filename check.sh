set -eu
if [ -d /usr/lib/jvm/java-17-openjdk ]; then export PATH=/usr/lib/jvm/java-17-openjdk/bin:$PATH; fi
mkdir -p build
javac --release 8 -d build app-android/java/*/*/*/Network.java app-android/java/*/*/*/Roads.java app-android/java/*/*/*/Area*.java app-android/java/*/*/*/Towns.java RoadTest.java Replay.java
java -Xmx192m -ea -cp build com.buddyapps.appandroid.RoadTest
java -Xmx192m -ea -cp build com.buddyapps.appandroid.Replay
javac --release 8 -d build app-android/java/com/buddyapps/appandroid/UpdatePolicy.java UpdatePolicyTest.java
java -ea -cp build com.buddyapps.appandroid.UpdatePolicyTest

javac -d build app-android/java/com/buddyapps/appandroid/RouteServicePolicy.java RouteServicePolicyTest.java
java -ea -cp build com.buddyapps.appandroid.RouteServicePolicyTest

set -eu
mkdir -p build
javac --release 8 -d build app-android/java/*/*/*/Network.java app-android/java/*/*/*/Roads.java RoadTest.java Replay.java
java -Xmx192m -ea -cp build com.buddyapps.appandroid.RoadTest
java -Xmx192m -ea -cp build com.buddyapps.appandroid.Replay

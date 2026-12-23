set -eu
export PATH=/usr/lib/jvm/java-17-openjdk/bin:$PATH
python3 -m unittest pruebas.test_gtfs
mkdir -p build
javac --release 8 -d build app-android/java/*/*/*/Network.java Check.java
java -ea -cp build com.buddyapps.appandroid.Check metro bus

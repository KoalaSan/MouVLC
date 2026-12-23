# Pruebas del 23 de diciembre de 2026

sh build.sh produjo app-android/build/app.apk. apksigner verify validó la firma y se comparó el certificado con 0.3.1. Versión 5, API 26 a 36. El intento Gradle con la referencia MapLibre exige SDK 37 y el de este proyecto SDK 36 en formato oficial. Faltan paquetes y licencias aceptadas en esa instalación. La compilación local con herramientas de Buddy sí se completó.

sh check.sh usa dos trayectos reproducibles del kit. Las posiciones de prueba se generan a partir de las geometrías en JVM, fuera de la aplicación. Se comprobaron ruta inversa, pérdida de precisión, desvíos, recuperación y destino fuera de cobertura. Es una verificación del motor y no una comparación con un GPS independiente.
1 7 min   ·   3,9 km 186
2 7 min   ·   3,9 km 186
4 9 min   ·   2,7 km 186
8 30 min   ·   2,5 km 142
farmacia 40
hospital 40
gasolinera 40
Mercat Central 5
aeroport 4
1 6 min   ·   2,6 km 132 intervalos
2 6 min   ·   2,6 km 132 intervalos
4 8 min   ·   2,1 km 118 intervalos
8 24 min   ·   2,0 km 128 intervalos
Prohibiciones directas comprobadas: 637

sh test.sh pasó con los feeds de metro.zip y bus.zip del kit anterior descargados el 23-12-2026. Para repetir la regresión deben guardarse en la raíz y corresponder a esa fecha. No se distribuyen en el ZIP. Pruebas sintéticas del calendario con python3 -m unittest pruebas.test_gtfs.
...
----------------------------------------------------------------------
Ran 3 tests in 0.007s

OK
143 11904
09:06 09:27
Torrent -> Xàtiva — cambio 09:03
Paterna -> Xàtiva — cambio 09:12
Xàtiva -> Platja Malva-rosa — cambio 09:03
Benimaclet -> Platja Malva-rosa 09:01 cambio 09:01
Burjassot -> Universitat Politècnica — cambio 09:10
Manises -> Colón 09:01 cambio 09:01
Les Carolines - Fira -> Xàtiva — cambio 09:01
1142 10966
15
Pendiente comprobar GPS físico, permisos, voz, notificación, bloqueo, GPS en túnel, consumo, cambios de orientación, modos de pantalla, capturas, ruta con transporte y cambios de cobertura. No se ha ejecutado CI.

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

## Beta 2 · 23-12-2026
- `sh test.sh`: 3 pruebas GTFS Python superadas.
- `sh build.sh`: APK beta 2 compilada y firmada localmente, versión 6.
- La prueba de GPS reproducible no pudo arrancar su JVM adicional en esta sesión por `Failed to mark memory page as executable` (`grsecurity/PaX`). La ruta reproducible sigue documentada y no se sustituyó por datos simulados en producción.

## Prueba visual física · 23-12-2026
- Instalación confirmada por Android, versión 6.
- Búsqueda local: `Mercat Central` devolvió 5 coincidencias y aceptó una selección.
- Origen manual: `Estació del Nord` resolvió y calculó una ruta al destino.
- Perfil a pie: ruta Estació del Nord -> Mercat Central, 763 m / 9 min, con maniobras detalladas.
- Transporte: Aeroport -> Xàtiva mostró líneas 5 y 3, horario programado y paradas completas.
- Valenbisi: consulta real devolvió 275 estaciones y disponibilidad por estación; los datos se identificaron como réplica vía CityBikes y pueden estar desactualizados.
- Idiomas: la selección español, valenciano e inglés recrea la interfaz y la preferencia persiste; español restaurado al finalizar.

## Beta 3 · 23-12-2026
- `sh test.sh`: 3 pruebas GTFS superadas.
- `sh build.sh`: compilación y firma completadas, versión 7.
- Bus / metro permanece como perfil dentro del mapa principal.
- Transporte público consulta la parada GTFS real más cercana al origen y destino.
- El mapa destaca líneas GTFS y paradas de la primera solución real.

## Beta 5 · 23-12-2026
- Pruebas GTFS y comprobación de compilación registradas por separado.
- Seguimiento de transporte añadido al servicio de ubicación existente; declara ubicación del teléfono y datos programados.
- El perfil de transporte añade selección de red dentro del mapa, horarios de parada y tramos peatonales en la red local.
- El botón «He subido» evita empezar el avance de paradas mientras solo se camina hacia la parada.
- `sh test.sh`: 3 pruebas unitarias GTFS y comprobaciones de feeds pasaron.
- `sh build.sh`: APK firmada, versionCode 9.
- Pendiente validación física del permiso GPS, seguimiento de paradas, notificaciones y voz en esta versión.
- El replay GPS de `sh check.sh` sigue bloqueado por la protección PaX/grsecurity de la JVM; no se atribuye como pasado.

## Beta 7 · 23-12-2026
- `sh test.sh`: las 3 pruebas GTFS pasaron.
- Integración con el GTFS oficial Renfe descargado temporalmente desde su URL pública. El filtro generó una red regional con 119 paradas, 12.801 viajes y geometrías recortadas; encontró 35 opciones programadas València-Nord → Xàtiva a las 09:00.
- `sh build.sh`: compilación completada, APK `com.buddyapps.appandroid`, versionCode 11, API 26–36.
- `apksigner verify --print-certs`: correcto. Certificado SHA-256 `5477ead4ffc23aa6f53d79633910a25e7eff42be76eb9bbf14f9f5ee54f5ee93`.
- SHA-256 APK: `08e1ac0b4283dd6058edb7fd19258e9f07a483921b079d5bc5d028a026e4442a`.
- Pendiente instalación y prueba física de permisos GPS, velocímetro/alerta roja y seguimiento en tren; no se verificó ubicación real del vehículo.

## Beta 8 · 23-12-2026
- `sh test.sh`: las 3 pruebas GTFS pasaron.
- `sh build.sh`: compilación completada, APK `com.buddyapps.appandroid`, versionCode 12, API 26–36.
- El origen GPS se inicia automáticamente al abrir el mapa y conserva la selección manual si no hay ubicación válida.
- Se añadió caché persistente de teselas y descarga por zonas a niveles 12–14.
- Material Components Android 1.14.0 fue verificada como última versión estable publicada; se aplicaron sus principios visuales nativamente por compatibilidad con el toolchain plain-Java.
- APK SHA-256: `616d03d77c18b21619714c646685479374787e7e98e6d4960060c6b79a37b004`.
- Pendiente confirmar la instalación manual. El instalador Android quedó fuera de la pantalla después de abrirlo dos veces; no se afirma que beta 8 esté instalada.

## Beta 10 · 23-12-2026
- Añadida búsqueda Photon bajo demanda con confirmación explícita de envío y sin adjuntar la ubicación.
- Verificado el cumplimiento de la política OSM: se retiró la descarga masiva por zonas y se conserva la caché HTTP de mosaicos visualizados.
- `sh test.sh`: las 3 pruebas GTFS pasaron; feed Photon comprobado con búsqueda genérica no personal.
- `sh build.sh`: compilación y verificación de firma completadas, versionCode 14, API 26–36.
- APK SHA-256: `63f2e5182fad532f5722d2db7ae84eda7a5b565cf2ae7e8f927709bf949b6bbe`.

## Beta 11 · 25-12-2026
- Añadido fondo vectorial offline desde el grafo OSM local, con índice espacial para limitar dibujo a las celdas visibles.
- El índice espacial se verificó sobre el extracto: 333.096 nodos, 20×23 celdas, 423 celdas ocupadas; la celda del centro de València contiene 1.956 nodos.
- `sh test.sh`: 3 pruebas GTFS superadas.
- `sh check.sh`: no pudo iniciar la JVM por la protección PaX/grsecurity (`Failed to mark memory page as executable`); las pruebas JVM de rutas y seguimiento quedan sin ejecutar.
- `sh build.sh`: APK beta 11 compilada y firmada por el script del toolchain, versionCode 15, API 26–36. SHA-256 `0b66d95b232927230902e313d3db6b94d1306a38d4d6f81120aef60559209d25`.
- Pendiente comprobar visualmente el render offline en el teléfono.

## Beta 12 · 25-12-2026
- El dibujo offline se limita a zoom ≥15 y ≤60.000 nodos del índice por vista, para evitar trabajo excesivo al dibujar.
- La prueba geométrica comprobó la selección de celdas visibles en zoom 12, 14, 15, 16 y 17 en orientación vertical/horizontal. En vista 1080×2200 el centro de València selecciona 42.058 nodos a zoom 16 y 11.979 a zoom 17; solo el primero queda bajo el máximo de 60.000.
- El dibujo vectorial se pospone mientras se arrastra el mapa para evitar saturar la UI.
- `sh test.sh`: las 3 pruebas GTFS pasaron.
- `sh build.sh`: APK beta 12 compilada y firmada, versionCode 16, API 26–36.
- SHA-256 APK: `d7a7b0876f10d671079e7469dc8cf12d00e47c318a24325e46a1d29f6571bba7`.
Beta 13 · check.sh y test.sh correctos. Bétera 11 devuelve coincidencias de calle. GPS y UI pendientes en dispositivo.
Beta 14 · Cuatro variantes de dirección y número inexistente, conexión peatonal, check.sh y test.sh. Pendiente inspección visual en teléfono.
Beta 15 · Servicio CartoCiudad probado con Madrid, Barcelona, Las Palmas y Bilbao. Puede proponer otros números o localidades. Pruebas Java de clasificación y cobertura. Pendiente prueba visual Android.
Beta 16 · Respuestas reales OSRM con dos opciones para cada prueba de coche (València a Málaga), bicicleta y peatón (Madrid). WMTS JPEG y geometría de población de Málaga comprobados. Regresión local check.sh y test.sh. Sin prueba en pantalla de esta versión.
Beta 17 · check.sh y test.sh OK. JourneyTest con org.json 20250517 solo en JVM, respuestas OSRM full.json y MOTIS trans.json en build. Dos recorridos completos reproducidos por puntos, cuatro itinerarios decodificados. Miniatura JPEG comprobada. Firma Android verificada. Sin prueba de interfaz, voz o GPS físico de esta versión.
Beta 18 · Tres itinerarios por par Bilbao–Santander, Madrid–Toledo y Santa Cruz de Tenerife–La Laguna. Nueve geometrías y zonas horarias comprobadas en JVM. Regresión rutas y GTFS correcta. APK firmada. Pendiente validación física.
Beta 20 · 27-12-2026
- `sh test.sh`: 3 pruebas unitarias GTFS y comprobación de feeds locales (Metrovalencia 143 paradas / 11.904 viajes; MetroBus 1.142 / 10.966) superadas.
- `sh check.sh`: portales, índice espacial de 333.096 nodos y rutas reproducibles superados; 637 prohibiciones directas comprobadas.
- `JourneyTest` y `AreaTest`: dos recorridos OSRM y seis itinerarios MOTIS; Madrid con descarga, rutas en cuatro modos y recuperación ante descargas dañadas.
- `CatalogTest` con datos reales: Renfe recortada a Madrid (76 paradas, 32.668 viajes, 3,5 MB) y EMT Málaga (1.115 paradas, 31.018 viajes, 44 líneas, 7,7 MB); consulta Sol → Chamartín resuelta con la línea C4a; identificación de ventanas Renfe por coordenadas correcta.
- `sh build.sh` / build-apk.sh: APK firmada, versionCode 24, API 26–36, certificado SHA-256 `5477ead4ffc23aa6f53d79633910a25e7eff42be76eb9bbf14f9f5ee54f5ee93`, SHA-256 APK `7dbc29c7224cadc651c880f394364508de647d7d011d023bd6f225fd3cf7a8f1`.
- Pendiente comprobar la interfaz nueva y los permisos en el teléfono.
Beta 21 · 27-12-2026: `sh test.sh` y `sh check.sh` superados; compilación y firma verificadas (versionCode 25, SHA-256 APK `052ef7a48c253d2ca5b2150668f47e6b69a8f3600c2690e3e3e2c151e06e6dd6`). Rediseño visual basado en captura real del menú; pendiente comprobar en pantalla.
Beta 22 · 27-12-2026: `sh test.sh` y `sh check.sh` superados; APK firmada versionCode 26, SHA-256 `58ac8d41cd1ace75fc0e221af4586f046aac83097c401f797bb848fe84e1fc82`. Interfaz de navegación creada sobre datos reales del servicio Guide; pendiente validación en pantalla con GPS físico.

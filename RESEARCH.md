# Evaluación del 23 de diciembre de 2026

Se descargaron los README, metadatos de los repositorios y licencias disponibles de las once bases, además del árbol de MapLibre Navigation Android. Última actividad indicada por los proveedores, no fecha de lanzamiento. La actividad no demuestra por sí sola mantenimiento futuro.

|Base|Última actividad 2026|Licencia observada y decisión|
|---|---|---|
|[Organic Maps](https://github.com/organicmaps/organicmaps)|23 dic|Apache 2.0 para código principal. Núcleo C++ y condiciones de recursos MWM separadas. Gran coste de sustitución.|
|[CoMaps](https://codeberg.org/comaps/comaps)|22 dic|Apache 2.0 en LICENSE. C++ y recursos a auditar antes de distribuir.|
|[OsmAnd](https://github.com/osmandapp/OsmAnd)|23 dic|GPLv3 con condiciones distintas en arte. Referencia de perfiles, sin copiar recursos.|
|[Trufi](https://github.com/trufi-association/trufi-core)|17 dic|GPLv3. Flutter y servidor de itinerarios implican otro entorno.|
|[MapLibre Navigation Android](https://github.com/maplibre/maplibre-navigation-android)|14 dic|MIT. La muestra Kotlin conecta SDK, mapas y Valhalla. Se intentó compilar dos veces, primero agotó el tiempo, luego faltaban SDK 37 y aceptación de licencias.|
|[MapLibre Native](https://github.com/maplibre/maplibre-native)|22 dic|BSD 2 cláusulas. Renderizado vectorial con binarios nativos externos.|
|[Valhalla](https://github.com/valhalla/valhalla)|22 dic|MIT según COPYING. Adecuado para perfiles, requiere motor nativo o servidor.|
|[MOTIS](https://github.com/motis-project/motis)|23 dic|MIT. Planificación multimodal y GTFS en servidor.|
|[Transitous](https://github.com/public-transport/transitous)|22 dic|Licencias por fuente. Catálogo es.json incluye Metro-de-Valencia y EMT-Valencia. La política https://transitous.org/api/ exige publicación abierta y atribución. No se conectó el cliente privado.|
|[OpenTripPlanner](https://github.com/opentripplanner/OpenTripPlanner)|23 dic|LGPL 3 o posterior. Servidor JVM con grafo y datos de transporte. Sin mediciones locales.|
|[Transportr](https://github.com/grote/Transportr)|30 oct|GPLv3. Android de transporte, no sustituye al navegador vial.|

Se consideró también GraphHopper. En Buddy la guía Android exige framework Java sin dependencias externas en ejecución. Se reutiliza MouVLC 0.3.1, con libosmium para preparar datos fuera del APK. No se probaron en dispositivo los once productos ni se descargó el código completo de todos. No se copiaron ni incorporaron sus repositorios. No hay servidor privado ni claves. Se mantiene la cartografía raster y se evita usar servidores públicos de demostración para rutas.

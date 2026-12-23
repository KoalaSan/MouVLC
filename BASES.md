# Qué aprovechar de apps ya hechas

| Proyecto | Qué probar primero | Límite o decisión |
|---|---|---|
|[HERE WeGo](https://support.hereweb.here.com/faq/routing_and_navigation)|Comparar coche, transporte público, bicicleta y caminata en la misma búsqueda. Guardar coche.|Referencia de uso. No se distribuye su código.|
|[Organic Maps](https://github.com/organicmaps/organicmaps)|Mapa y búsqueda offline, cálculo y voz para caminar, conducir y pedalear.|[NOTICE](https://github.com/organicmaps/organicmaps/blob/master/NOTICE) indica Apache 2.0 y condiciones diferentes para .mwm. No redistribuir mapas por defecto. Evaluar coste del núcleo C++ y compilación Android.|
|[CoMaps](https://codeberg.org/comaps/comaps)|Probar interfaz y navegación desconectada. Comparar consumo y búsqueda con Organic Maps.|Auditar la versión y los recursos concretos si se adopta.|
|[OsmAnd](https://github.com/osmandapp/OsmAnd)|Avisos, límites, perfiles, panel de conducción y personalización.|[Código GPLv3 y arte CC BY-NC-ND con excepciones](https://github.com/osmandapp/OsmAnd/blob/master/LICENSE). Usar como referencia visual. No copiar arte. El planificador de transporte no sustituye al GTFS local.|
|[Trufi Core](https://github.com/trufi-association/trufi-core)|App Flutter con mapas, itinerarios, tramos a pie y vehículos GTFS-RT opcionales.|GPL-3.0. Útil si la prioridad pasa a transporte. No introducir otro runtime en la base Kotlin.|
|[MapLibre Navigation Android](https://github.com/maplibre/maplibre-navigation-android)|Probar la aplicación de ejemplo con Valhalla antes de escribir otra interfaz de navegación.|SDK y app de ejemplo MIT. Es la vía propuesta para Kotlin. Requiere motor, cartografía y conexión con transporte.|

## Prueba de selección
1. Reproduce el mismo trayecto con el ejemplo de MapLibre y una aplicación completa. Verifica búsqueda de direcciones valencianas, rutas por sentido, voz, recálculo y operación sin conexión. Mide tamaño y tiempo de arranque. No mezcles repositorios completos.
2. Prueba [Transitous](https://github.com/public-transport/transitous) antes de desplegar nada. En [el catálogo de España](https://github.com/public-transport/transitous/blob/main/feeds/es.json) figuraban Metro-de-Valencia y EMT-Valencia. Comprueba cobertura del día, condiciones y límites del servicio. No copies credenciales. Contrasta horarios con el operador. Los avisos en directo requieren comprobación aparte.
3. Si el primer motor no es viable, documenta la razón y prueba Organic Maps para el funcionamiento offline. Elige por resultados de prueba. No presupongas que una app de mapas contiene horarios ni que una app de bus guía al conductor.

En referencia/ se incluyen LICENSE y ValhallaNavigationActivity.kt del repositorio maplibre/maplibre-navigation-android, revisión c6cd3c4edef63b6f1ad58c933747069be499ec8c, ruta app/src/main/java/org/maplibre/navigation/android/example/. Es una muestra con dependencias del proyecto original, no compila aislada. Conserva avisos y comprueba licencias transitivas.

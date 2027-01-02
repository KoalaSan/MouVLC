# Datos y límites
- Red y sitios. © colaboradores de OpenStreetMap, ODbL 1.0, https://www.openstreetmap.org/copyright . Fuente https://download.geofabrik.de/europe/spain/valencia/valencia-261222.osm.pbf con suma MD5 de origen 7f54e18cb06eb4f97d58134cbecb6b11 verificada. Extracto de 39,370 a 39,565 N y 0,520 a 0,290 O. No cubre toda la provincia. Recorte por nodos de vías, con posibles cortes en bordes. No se incluyen direcciones por portal ni todas las categorías. Las entradas incluyen nombres de calles repetidos a lo largo de su recorrido. El mapa usa este grafo como fondo vectorial offline cuando faltan teselas; no contiene edificios ni todos los elementos cartográficos.
- Teselas https://tile.openstreetmap.org/ solo con zona visible y caché HTTP conforme a las cabeceras del servidor. Condiciones https://operations.osmfoundation.org/policies/tiles/ . Sin descargas masivas ni precarga. OpenFreeMap y los datos de muestra se excluyen. La búsqueda y las rutas locales pueden funcionar sin red aunque no cargue el fondo.
- Metrovalencia y MetroBus. GTFS de FGV y Softour, copia descargada por el usuario desde las URL de Network.java. Sin redistribuir ZIP. Horarios programados. Valenbisi https://api.citybik.es/v2/networks/valenbisi con marcas de tiempo de JCDecaux. Puede haber datos antiguos.
- Cercanías Renfe. GTFS oficial de Open Data Renfe: https://data.renfe.com/dataset/horarios-cercanias , licencia CC BY 4.0. URL de descarga probada: https://ssl.renfe.com/ftransit/Fichero_CER_FOMENTO/fomento_transit.zip (HTTP 200; actualización observada 23-12-2026). La app filtra paradas, viajes y geometrías a 37,7–40,9 N y 1,8 O–0,8 E, y solo cachea el subconjunto; la fuente nacional completa no se empaqueta ni guarda. Horarios programados, sin posiciones del tren. El endpoint de descarga del NAP requiere autorización (HTTP 401); no se incorpora ni reutiliza ninguna ApiKey.
- DGT https://www.dgt.es/conoce-el-estado-del-trafico/informacion-e-incidencias-de-trafico/ enlace externo comprobado. No se ajusta la ruta al tráfico. Consulta de precios de carburantes en sedeaplicaciones.minetur.gob.es devolvió HTTP 503. Se ofrecen puntos OSM sin precios.
- Catálogos estudiados sin integrar: https://opendata.vlci.valencia.es/dataset/parkings y https://dadesobertes.gva.es/es/dataset/tra-hyr-atmv-horaris-i-rutes . Las plazas disponibles y la cobertura interurbana adicional están pendientes de validar.
- Photon geocoding. https://photon.komoot.io/ , servicio comunitario de Komoot/OpenStreetMap, uso ocasional según sus condiciones. Consulta manual, solo tras aceptar; el texto de búsqueda y la IP llegan al servicio. La consulta no incluye la ubicación del teléfono. Resultados limitados al área de cobertura de MouVLC.
- Privacidad y caché. MouVLC no incorpora analítica ni seguimiento publicitario. Horarios GTFS se guardan bajo `files/feed*.zip`; la ubicación solo se usa localmente para rutas y navegación. Las teselas visibles usan caché HTTP temporal respetando cabeceras; no hay descarga offline por zonas desde el servidor de teselas OSM.

Direcciones INSPIRE © Dirección General del Catastro (Ministerio de Hacienda), autora y propietaria. https://www.catastro.hacienda.gob.es/INSPIRE/Addresses/46/ES.SDGC.AD.atom_46.xml — fuente sujeta a licencia INSPIRE; índice histórico excluido de la variante. Extracción de entradas y transformación EPSG 25830 mediante tools/addresses.py (utm). Burjassot, València, Mislata, Godella, Rocafort y Paterna. Cobertura parcial.

Beta 15 · CartoCiudad © IGN en https://www.cartociudad.es/geocoder/api/geocoder/candidates sustituye a Photon. Información de uso en https://www.cartociudad.es/web/portal/faq. Cobertura española de direcciones bajo demanda, sin ampliar la red de navegación.
Beta 16 · Ortofotos PNOA © IGN https://www.ign.es/wmts/pnoa-ma . Contornos parciales de población CartoCiudad © IGN. Rutas OSRM FOSSGIS © OpenStreetMap contributors ODbL https://routing.openstreetmap.de/about.html . Uso interactivo ocasional, sin garantía.

Beta 17 · Transitous MOTIS v5 https://transitous.org/api/ y https://transitous.org/sources/ para pruebas ligeras no comerciales. Antes de distribución o uso sostenido requiere publicación del código con licencia abierta, revisión de condiciones de fuentes y coordinación según volumen. Cobertura dependiente de los feeds. No garantiza transbordos ni disponibilidad de billetes. Fotos cercanas de Wikimedia Commons con autor y licencia por archivo. https://commons.wikimedia.org/

Beta 20 · Catálogo en `Catalog.java` de feeds GTFS oficiales con respuesta HTTP 200 comprobada el 27-12-2026, sin credenciales:
- Renfe Cercanías `https://ssl.renfe.com/ftransit/Fichero_CER_FOMENTO/fomento_transit.zip` (15,6 MB, CC BY 4.0). El usuario elige centro y ventana (±0,25°, ±0,5° o ±1°); se guarda solo el recorte validado en `files/renfe/`, no el archivo nacional.
- EMT València `https://opendata.vlci.valencia.es/dataset/ab058cf8-ad3e-4d9c-ac89-0c6367ecf351/resource/c81b69e6-c082-44dc-acc6-66fc417b4e66/download/google_transit.zip` (16,6 MB).
- EMT Málaga `https://gtfs.emtmalaga.es/GTFS/google_transit.zip` (7,4 MB).
- AMB Barcelona `https://www.ambmobilitat.cat/OpenData/google_transit.zip` (8,1 MB).
- CRTM Madrid `https://www.arcgis.com/sharing/rest/content/items/357e63c2904f43aeb5d8a267a64346d8/data` (9,3 MB).
- Metro Bilbao `https://ctb-gtfs.s3.eu-south-2.amazonaws.com/metrobilbao.zip` (1,9 MB).
- Metro Sevilla `https://metro-sevilla.es/google-transit/google_transit.zip` (18 KB).
- Buses Compostela `https://buses-compostela.github.io/gtfs.zip` (1,0 MB).
- GV Interbus `https://gvinterbus.gva.es/estatico/gtfs.zip` (17,7 MB).
Todos los horarios son programados; no se muestran posiciones de vehículos. Cada operador conserva su licencia y atribución; no se redistribuyen los ZIP originales.

- Nomenclátor local: GeoNames © GeoNames contributors, CC BY 4.0, https://www.geonames.org/export/; filtro y conversión a towns.dat en tools/localities.py. Datos y licencia separados del código.
- Revisiones de derechos y condiciones pendientes: LICENSE-REVIEW.md (propuesta, no licencia ni autorización de distribución).

- Variante de revisión: el índice Catastro ya no se empaqueta ni se carga; búsquedas por calle aproximada OSM y CartoCiudad con consentimiento. Las direcciones no garantizan portal. Su extracción histórica no se ejecuta en build o CI.

La lista anterior es historial del desarrollo. La variante Apache habilita exclusivamente Renfe, EMT València, EMT Málaga (URL de distribución del catálogo oficial de Málaga, CC BY-SA 4.0), CRTM autobuses urbanos (atribución CRTM), Metro Bilbao y Buses Compostela (no oficial, CC BY-SA 4.0, Concello/STELA); limita FGV, MetroBus, AMB, Metro Sevilla y GV Interbus a caché e importación local autorizada. Véase LICENSE-REVIEW.md. No se solicitan feeds en CI ni se redistribuyen ZIP.

CRTM se conserva únicamente por importación/copia histórica hasta garantizar la actualidad requerida por su licencia. Metro Bilbao exige fecha fuente antes de sustituir la copia. No se han solicitado datos reales.

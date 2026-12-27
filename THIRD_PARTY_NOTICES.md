# Atribuciones
La base derivada app-android/assets/valencia.bin se entrega bajo ODbL 1.0, © OpenStreetMap contributors. Véase licenses/ODbL.html y DATA_SOURCES.md. Se entrega la base y sus herramientas de regeneración. Descargar el PBF indicado y ejecutar desde la raíz en un entorno con libosmium, protozero, zlib, C++17 y Python 3.10+.

    g++ -std=c++17 -O1 tools/extract.cpp -o extract -lz -pthread
    ./extract valencia-261222.osm.pbf > osm.tsv
    python3 tools/pack.py osm.tsv

libosmium 2.23.1 (Boost Software License 1.0) y protozero son herramientas de construcción, no se distribuyen en el APK. El wrapper Gradle 9.9.3 procede del árbol de ejemplo de MapLibre y conserva los avisos Apache 2.0 en licenses/Gradle.txt. Iconos e ilustración de los kits aportados. El ejemplo Kotlin y el arte de aplicaciones ajenas no se han integrado. El archivo original de referencia conserva su licencia MIT. No se concede una licencia pública sobre el código del usuario.

Horarios GTFS de Cercanías: © Renfe, Open Data Renfe, Creative Commons Attribution 4.0 (CC BY 4.0), https://data.renfe.com/dataset/horarios-cercanias . MouVLC transforma el feed para conservar únicamente servicios y datos geográficos de la zona regional; no incluye posiciones de tren.

Material 3. Material Components for Android 1.14.0 es la última versión estable publicada por Google en el catálogo oficial el 13-05-2026 (https://github.com/material-components/material-components-android/releases/tag/1.14.0). El APK se construye con el toolchain Java/Android nativo del proyecto, por lo que se aplican localmente equivalentes de tokens M3 Expressive (superficies, radios, estados y tipografía), sin distribuir AndroidX ni copiar código del catálogo.

Direcciones INSPIRE © Dirección General del Catastro (Ministerio de Hacienda), autora y propietaria. https://www.catastro.hacienda.gob.es/INSPIRE/Addresses/46/ES.SDGC.AD.atom_46.xml — uso gratuito con atribución. Extracción de entradas y transformación EPSG 25830 mediante tools/addresses.py (utm). Burjassot, València, Mislata, Godella, Rocafort y Paterna. Cobertura parcial.
Beta 16 · Ortofotos PNOA © IGN https://www.ign.es/wmts/pnoa-ma . Contornos parciales de población CartoCiudad © IGN. Rutas OSRM FOSSGIS © OpenStreetMap contributors ODbL https://routing.openstreetmap.de/about.html . Uso interactivo ocasional, sin garantía.
Beta 17 · Transitous MOTIS v5 https://transitous.org/api/ y https://transitous.org/sources/ para pruebas ligeras no comerciales. Antes de distribución o uso sostenido requiere publicación del código con licencia abierta, revisión de condiciones de fuentes y coordinación según volumen. Cobertura dependiente de los feeds. No garantiza transbordos ni disponibilidad de billetes. Fotos cercanas de Wikimedia Commons con autor y licencia por archivo. https://commons.wikimedia.org/
- Catálogo GTFS (Beta 20): atribuciones y licencias por operador en DATA_SOURCES.md; Renfe Cercanías © Renfe under CC BY 4.0; EMT València © Ajuntament de València; EMT Málaga © EMT Málaga; AMB © Àrea Metropolitana de Barcelona; CRTM © Consorcio Regional de Transportes de Madrid; Metro Bilbao © CTB; Metro Sevilla © Metro de Sevilla; Buses Compostela © proyecto Buses Compostela; GV Interbus © Generalitat Valenciana.

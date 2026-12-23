# Atribuciones
La base derivada app-android/assets/valencia.bin se entrega bajo ODbL 1.0, © OpenStreetMap contributors. Véase licenses/ODbL.html y DATA_SOURCES.md. Se entrega la base y sus herramientas de regeneración. Descargar el PBF indicado y ejecutar desde la raíz en un entorno con libosmium, protozero, zlib, C++17 y Python 3.10+.

    g++ -std=c++17 -O1 tools/extract.cpp -o extract -lz -pthread
    ./extract valencia-261222.osm.pbf > osm.tsv
    python3 tools/pack.py osm.tsv

libosmium 2.23.1 (Boost Software License 1.0) y protozero son herramientas de construcción, no se distribuyen en el APK. El wrapper Gradle 9.9.3 procede del árbol de ejemplo de MapLibre y conserva los avisos Apache 2.0 en licenses/Gradle.txt. Iconos e ilustración de los kits aportados. El ejemplo Kotlin y el arte de aplicaciones ajenas no se han integrado. El archivo original de referencia conserva su licencia MIT. No se concede una licencia pública sobre el código del usuario.

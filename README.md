# MouVLC 2.0 beta 1
Aplicación Android independiente, sin registro. Mínimo Android 8 (API 26). La beta se distribuye para pruebas, sin validación de seguridad para conducir. Se conserva el identificador de MouVLC 0.3.1 y su firma de pruebas. Un debug de Android Studio firmado con otra clave no puede actualizar directamente esta APK.

## Compilación
En Buddy, instalar la cadena de la guía android-app y ejecutar sh build.sh. En Android Studio abrir la raíz o extraerla en E:\Android\Projects\MouVLC y usar el wrapper con JDK 17 y SDK 36. Ejecutar ./gradlew :app-android:assembleDebug. StudioManifest.xml replica AndroidManifest.xml sin el atributo package por los requisitos del plugin. El conjunto de datos ya se incluye. No hacen falta claves. Los archivos originales del kit se conservan aparte para evitar incluir HTML y simulaciones en el producto.

## Uso
Busca un lugar o mantén pulsado el mapa y elige Ir aquí. Selecciona el origen de la misma manera o usa GPS. La ruta termina en el nodo de red elegido cerca del destino, no necesariamente en una puerta. Comprueba ambos extremos. Cambia entre coche, moto, bici y a pie. Más permite buscar servicios, cambiar tema y configurar avisos. Desliza desde el tirador del panel para acceder a los lugares guardados. Pasos muestra las maniobras. Iniciar solicita permisos y activa la guía. Finalizar la detiene. Bus / metro abre el módulo anterior con selector de operador. El botón Mapa de la cabecera vuelve al mapa principal.

## Límites
El modelo simplifica accesos, barreras, sentidos y giros. No cubre todas las excepciones, vías condicionales, restricciones complejas, cambios temporales ni accesibilidad. Los tiempos se calculan con velocidades aproximadas sin tráfico. Los límites solo se extraen de maxspeed numérico y no son una autoridad legal. Ninguna estimación garantiza un recorrido permitido o seguro. No usar como única guía. La lengua de la beta es castellano. Consultar PROGRESS.md y TEST_REPORT.md antes de distribuir.

## Licencia y fuentes
El código propio y los nuevos recursos vectoriales de esta variante están bajo Apache-2.0 (LICENSE, NOTICE.md). Los datos OSM siguen ODbL 1.0 y GeoNames CC BY 4.0. Los terceros mantienen sus términos. MouVLC se ofrece sin anuncios, compras ni uso comercial de Transitous, según su [política](https://transitous.org/api/). Esta rama candidata requiere validación y una fuente limpia antes de distribuir. El canal de actualizaciones permanece en el repositorio histórico hasta transición validada.

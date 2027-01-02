# MouVLC 2.0.5 (candidato)

- Accesos permanentes a Ajustes, Actualizaciones y Novedades desde el mapa. Ajustes coloca versión, novedades y búsqueda manual al inicio.
- Historial local traducido de las mejoras de las versiones 2.0.2–2.0.5, con versión instalada y sin depender de red.
- Prueba del botón Más tarde y reapertura directa del panel; la comprobación manual sigue disponible al posponer la oferta.

# MouVLC 2.0.4 (candidato)

- Centrar el mapa en tu ubicación no modifica el origen ni el cálculo de ruta; «Usar GPS» sigue siendo una acción explícita. Se descartan posiciones antiguas/imprecisas, se piden permisos precisos correctamente y no se muestra una posición antigua cuando la guía pierde señal.
- Prioriza horarios locales ya descargados incluso con mapas de zona; margen a pie explícito para llegar a la parada sin ruta conocida; alternativa online voluntaria y acceso a horarios sin conexión.
- La llegada se muestra incluso con el aviso sonoro desactivado; errores de recálculo no bloquean la guía. Se mantiene disponible el menú.

# MouVLC 2.0.3 (candidato)

- Inicio Nocturne breve por lanzamiento frío, con movimiento reducido y bienvenida opcional por pasos. Preferencias sólo al pulsar Empezar; no se repite al actualizar.
- Ajustes y panel de actualización GitHub con hero de estado, compilación, tamaño, novedades, velocidad basada en bytes/tiempo real, cancelar/reintentar/más tarde e instalación explícita y verificada. Sin descargas descartadas silenciosamente en segundo plano.
- Conserva paquete/certificado, diagnóstico local, navegación/GTFS y condiciones de terceros de 2.0.2. No se amplían fuentes ni se hace tráfico de prueba real. Código propio Apache-2.0 y datos separados.

2.0.0-beta1 · Nueva portada de navegación nativa, búsqueda local, red metropolitana parcial, cuatro perfiles, servicio GPS, avisos y acceso al módulo de transporte de 0.3.1.
# MouVLC 2.0 beta 2
- Idioma persistente: español, valenciano e inglés.
- Voz de navegación localizada según el idioma seleccionado.
- Identificación clara de Valenbisi como réplica JCDecaux vía CityBikes.

# MouVLC 2.0 beta 3
- Todos los perfiles permanecen sobre el mapa principal.
- Transporte público busca paradas reales, dibuja recorridos GTFS y muestra la siguiente salida en el panel inferior.
- El perfil peatonal y el transporte muestran sus paradas o maniobras dentro del mapa.

# MouVLC 2.0 beta 4
- Selección de alternativas dentro del perfil de transporte.
- La tarjeta muestra líneas, horarios y número de alternativas sin salir del mapa.

# MouVLC 2.0 beta 5
- Botón Mi ubicación dentro del perfil de transporte para iniciar la planificación desde el GPS del teléfono.
- Caminos a pie hacia la parada de subida y desde la parada final, calculados sobre la red OSM local.
- Seguimiento de ubicación en primer plano, en mapa y notificación persistente; confirma «He subido» para activar avisos de próxima parada y transbordo.
- Paradas, horarios próximos, operador y alternativas quedan dentro del mapa.
- Se identifica explícitamente que la ubicación seguida es la del teléfono y que el horario es programado; no se simula la posición del vehículo.

# MouVLC 2.0 beta 6
- La planificación de origen admite ubicación aproximada de GPS o red, indica su precisión y permite continuar si solo hay una lectura menos precisa.
- El seguimiento GPS continuo sigue exigiendo ubicación precisa.
- En coche y moto, el panel muestra velocidad, límite OSM cuando está disponible y un indicador rojo al superar el margen configurado.
- Cercanías Renfe queda pendiente: la descarga oficial revisada requiere autorización (HTTP 401); no se integra ninguna clave ni se presenta como tiempo real.

# MouVLC 2.0 beta 7
- Se añade un perfil Tren integrado en el mapa y la planificación junto a Bus / metro.
- Se conecta el GTFS oficial de Cercanías Renfe y se filtra a una zona regional antes de cachear para limitar memoria y geometrías.
- El mapa conserva horarios programados y seguimiento de paradas desde la ubicación del teléfono; no se simula la posición del tren.
- Se muestra la atribución CC BY 4.0 de Renfe en Datos y licencias.

# MouVLC 2.0 beta 8
- El origen se obtiene automáticamente al abrir el mapa; el usuario conserva la opción manual.
- Se añade descarga offline de teselas por zona, niveles 12–14, con caché persistente en el almacenamiento de la app.
- Se aplican tokens visuales de Material 3 Expressive nativos: superficies, radio, colores dinámicos, estados claros y controles grandes, sin introducir analítica ni SDK publicitario.
- No se recopila historial de uso, búsquedas ni ubicación. Las fuentes públicas reciben solo las solicitudes técnicas necesarias para mapas y horarios.

# MouVLC 2.0 beta 9
- El selector de perfiles permite desplazamiento horizontal para mantener visibles Coche, Moto, Bici, A pie, Bus/metro y Tren en todos los tamaños.
- Se mantiene la descarga directa del APK en los archivos del teléfono como alternativa a instalaciones por tiendas.

# MouVLC 2.0 beta 10
- Si la búsqueda local no encuentra un portal o dirección completa, ofrece consultar Photon de OpenStreetMap mediante una acción explícita.
- Antes de enviar el texto de búsqueda muestra un consentimiento que informa de la dirección IP transmitida; no envía la ubicación GPS.
- Corrige el acceso a direcciones por número que no están indexadas en la red vial offline.
- Retira la precarga masiva de teselas OSM: la política oficial prohíbe descargas por zona desde el servidor público. Mantiene solo la caché HTTP temporal de los mosaicos visibles.

# MouVLC 2.0 beta 11
- El mapa dibuja como fondo la red local OSM empaquetada cuando falta la mayoría de teselas; el cálculo de rutas y las calles de València funcionan también sin Internet.
- Se añade un índice espacial de nodos para renderizar solo los segmentos próximos al área visible.
- Se especifica la cobertura parcial del callejero local; no sustituye la cartografía nacional ni incluye todos los edificios y portales offline.

# MouVLC 2.0 beta 12
- Limita la visualización vectorial offline a zoom de calle y a un máximo de 60.000 nodos visibles, evitando renderizar la red completa en cada frame.
- Indica al usuario cuándo debe acercar el zoom o cuando la vista está fuera de la cobertura OSM local.
Beta 13 · Búsqueda de calle sin portal, distancia al centro del mapa y consulta online opcional con control de respuestas tardías.
Beta 14 · Buscador superior adaptable y 58.744 registros de entrada catastral sin conexión.
Beta 15 · Consulta nacional, pin de destino, ficha con acceso directo a guardar y compartir, aviso de cobertura y alternativas.
Beta 16 · Capa PNOA, ciudades con perímetro simplificado, origen y destino, categorías, alternativas nacionales en vista previa.

Beta 17 · Transporte interurbano experimental. Alternativas en el mapa, horas peninsulares, selección de salida, tren con enlaces, detalle de tramos y ordenación. Comparación temporal en memoria. Guía GPS sobre geometría OSRM completa. Galería de fotos cercanas con créditos.
Beta 18 · Hora de Canarias en viajes con origen en las islas. Red nacional opcional también dentro del área de València desde el panel ampliado.
Beta 19 · Fondo vectorial offline con índice espacial y descarga de zonas; catálogo de localidades; integración de transporte y alternativas en el mapa.
Beta 20 · Horarios oficiales descargables por zona: catálogo de 9 redes GTFS públicas verificadas (Cercanías Renfe nacional, EMT València, EMT Málaga, AMB Barcelona, CRTM Madrid, Metro Bilbao, Metro Sevilla, Buses Compostela, GV Interbus) con recorte geográfico, validación transaccional y conservación de la red anterior ante errores. El perfil Tren usa automáticamente la ventana de Renfe guardada que cubra origen y destino. Recorridos de catálogo disponibles como cuarta red sin salir del mapa.
Beta 21 · Rediseño del menú «Más» como panel inferior adaptativo con tipografía sans-serif legible, grupos, iconos, buscador y colores del tema (claro/oscuro/AMOLED). Se corrige el diálogo blanco en modo oscuro herencia del tema de plataforma y se añade una ficha real de lugares guardados y acceso directo a horarios oficiales sin conexión.
Beta 22 · Panel de navegación GPS paso a paso sobre el mapa, inspirado en la referencia adjunta: banda superior de maniobra con flecha y «Después», botones flotantes (brújula, búsqueda, silencio, capas), velocímetro con límite y aviso rojo por exceso, botón Notificar a DGT y barra inferior con tiempo restante, distancia y hora de llegada. Marcador de vehículo orientado por rumbo GPS y tramo recorrido atenuado. En transporte público conserva «He subido» y los horarios programados.

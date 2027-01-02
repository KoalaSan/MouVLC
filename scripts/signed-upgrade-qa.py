"""Only offline disposable emulator, settings UI via its real entry."""
import re, subprocess, time, xml.etree.ElementTree as ET
from pathlib import Path
SERIAL='emulator-5554'; PACKAGE='es.koalasan.mouvlc'
def adb(*args,binary=False):
 r=subprocess.run(['adb','-s',SERIAL,*args],capture_output=True,timeout=45,check=True)
 return r.stdout if binary else r.stdout.decode(errors='replace').strip()
assert adb('emu','avd','name').splitlines()[0]=='mouvlc-signed-upgrade-ci'
assert adb('shell','settings','get','global','airplane_mode_on')=='1'
def tree():
 for attempt in range(4):
  try:
   adb('shell','rm','-f','/data/local/tmp/mou-settings.xml')
   adb('shell','uiautomator','dump','/data/local/tmp/mou-settings.xml')
   root=ET.fromstring(adb('shell','cat','/data/local/tmp/mou-settings.xml'))
   break
  except (subprocess.CalledProcessError,ET.ParseError):
   if attempt==3:raise
   time.sleep(.8)
 if any(n.get('package')=='android' and n.get('text')=="Pixel Launcher isn't responding" for n in root.iter('node')):
  control=next((x for x in root.iter('node') if x.get('package')=='android' and x.get('text')=='Close app'),None)
  if control is not None:tap(control);return tree()
 return root
def label(n):return (n.get('text') or '')+' '+(n.get('content-desc') or '')
def locate(root,value,exact=False):
 value=value.casefold()
 return next((n for n in root.iter('node') if n.get('package')==PACKAGE and (value in [(n.get('text') or '').casefold(),(n.get('content-desc') or '').casefold()] if exact else value in label(n).casefold())),None)
def tap(n):
 assert n is not None
 x1,y1,x2,y2=map(int,re.findall(r'\d+',n.get('bounds','')))
 adb('shell','input','tap',str((x1+x2)//2),str((y1+y2)//2));time.sleep(.4)
def wait(value,exact=False,t=35):
 end=time.monotonic()+t
 while time.monotonic()<end:
  try:
   n=locate(tree(),value,exact)
   if n is not None:return n
  except (subprocess.CalledProcessError,ET.ParseError): pass
  time.sleep(.5)
 raise RuntimeError('Missing UI '+value)
def scroll(value,limit=25):
 for _ in range(limit):
  try:root=tree()
  except (subprocess.CalledProcessError,ET.ParseError):continue
  n=locate(root,value)
  if n is not None:return n
  group=next((x for x in root.iter('node') if x.get('package')==PACKAGE and x.get('scrollable')=='true'),None)
  if group is None:time.sleep(.4);continue
  x1,y1,x2,y2=map(int,re.findall(r'\d+',group.get('bounds','')));mid=(y1+y2)//2;distance=max(150,(y2-y1)//4)
  adb('shell','input','swipe',str((x1+x2)//2),str(mid+distance//2),str((x1+x2)//2),str(mid-distance//2),'650');time.sleep(.4)
 raise RuntimeError('Missing setting '+value)
def snap(name):Path('evidence/'+name+'.png').write_bytes(adb('exec-out','screencap','-p',binary=True))
def timetable_menu():
 tap(wait('Más',True));tap(wait('Buscar en el menú'));adb('shell','input','text','Horarios');tap(wait('Horarios oficiales sin conexión'))
def settings():
 tap(wait('Ajustes',True));wait('Personaliza MouVLC')
try:
 wait('Más',True)
 assert locate(tree(),'Bienvenido a MouVLC') is None;snap('upgraded-map')
 # Direct permanent map controls after upgrading an installation with a snoozed offer.
 tap(wait('Novedades',True));wait('Historial local de mejoras');assert locate(tree(),'2.0.5') is not None;snap('direct-news')
 adb('shell','input','keyevent','KEYCODE_BACK');wait('Más',True)
 tap(wait('Buscar actualizaciones',True));wait('Versión instalada: 2.0.5');snap('direct-update-after-snooze')
 tap(wait('Buscar actualizaciones',True));wait('No se pudo comprobar',t=45);assert locate(tree(),'Reintentar') is not None;tap(wait('Cerrar',True));wait('Más',True)
 settings();assert locate(tree(),'Oscuro') is not None;snap('upgraded-settings')
 tap(scroll('Buscar actualizaciones'));wait('Versión instalada: 2.0.5');snap('production-updater')
 tap(wait('Buscar actualizaciones',True));wait('No se pudo comprobar',t=45);assert locate(tree(),'Reintentar') is not None;snap('offline-update-error');tap(wait('Cerrar',True))
 tap(scroll('Acerca de MouVLC'));wait('Nicolás Rivas');snap('maintainer');assert scroll('Apache License 2.0') is not None
 adb('shell','input','keyevent','KEYCODE_BACK');wait('Personaliza MouVLC')
 adb('shell','input','keyevent','KEYCODE_BACK');wait('Más',True)
 tap(wait('Más',True));tap(wait('Lugares guardados'));wait('QA Demo');snap('saved-place')
 adb('shell','input','keyevent','KEYCODE_BACK');wait('Más',True)
 tap(wait('Más',True));tap(wait('Transporte público',True));tap(scroll('Abrir copia local'));wait('Abrir copia local',t=45);tap(wait('Inicio',True));wait('QA Inicio',t=45);snap('legacy-gtfs-cache')
 # Actual signed route entry: public synthetic coordinates and no location permissions or services.
 for _ in range(5):
  if locate(tree(),'¿Adónde vas?',True) is not None:break
  adb('shell','input','keyevent','KEYCODE_BACK');time.sleep(.6)
 def coordinate(value):
  end=time.monotonic()+15
  while time.monotonic()<end:
   edit=next((x for x in tree().iter('node') if x.get('package')==PACKAGE and x.get('class')=='android.widget.EditText'),None)
   if edit is not None:break
   time.sleep(.4)
  else:raise RuntimeError('Coordinate search input missing')
  tap(edit);adb('shell','input','text',value);tap(wait('del centro del mapa'))
 tap(wait('¿Adónde vas?',True));coordinate('39.4581,-.3539')
 tap(wait('Elegir origen',True));coordinate('39.4672,-.3774')
 wait('Estimación',t=45);wait('Iniciar',True);snap('gps-car')
 tap(wait('Invertir ruta',True));wait('Estimación',t=45);snap('gps-swapped')
 tap(wait('A pie',True));wait('Estimación',t=45);wait('Iniciar',True);snap('gps-walking')
 assert locate(tree(),'Centrar mi ubicación',True) is not None
 print('PASS signed GPS route UI: coordinate search, offline car/walk, route inversion, distinct map-centering control')
 print('PASS signed upgrade UI: no welcome repeat, dark theme, production update offline failure/retry, maintainer/Apache, saved place, synthetic cached GTFS')
except Exception:
 try:Path('evidence/failure.xml').write_text(ET.tostring(tree(),encoding='unicode'));snap('failure')
 except Exception:pass
 raise

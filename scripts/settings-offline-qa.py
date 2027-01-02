"""Only offline disposable emulator, settings UI via its real entry."""
import re, subprocess, time, xml.etree.ElementTree as ET
from pathlib import Path
SERIAL='emulator-5554'; PACKAGE='es.koalasan.mouvlc.debug'
def adb(*args,binary=False):
 r=subprocess.run(['adb','-s',SERIAL,*args],capture_output=True,timeout=45,check=True)
 return r.stdout if binary else r.stdout.decode(errors='replace').strip()
assert adb('emu','avd','name').splitlines()[0]=='mouvlc-offline-settings-ci'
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
def snap(name):Path('settings-qa/'+name+'.png').write_bytes(adb('exec-out','screencap','-p',binary=True))
def timetable_menu():
 tap(wait('Más',True));tap(wait('Buscar en el menú'));adb('shell','input','text','Horarios');tap(wait('Horarios oficiales sin conexión'))
def settings():
 tap(wait('Ajustes',True));wait('Personaliza MouVLC')
try:
 wait('Bienvenido a MouVLC');snap('welcome');tap(wait('Continuar',True));wait('Tu mapa, a tu manera');tap(scroll('Oscuro'));tap(scroll('Callejero sin conexión'));tap(wait('Más tarde',True));wait('Más',True)
 skipped=adb('shell','run-as',PACKAGE,'cat','shared_prefs/local.xml');assert 'name="theme" value="2"' not in skipped and 'name="offlineLayer" value="true"' not in skipped
 adb('shell','am','force-stop',PACKAGE);adb('shell','settings','put','global','animator_duration_scale','1')
 launch=subprocess.Popen(['adb','-s',SERIAL,'shell','am','start','-n',PACKAGE+'/com.buddyapps.appandroid.MainActivity'],stdout=subprocess.PIPE,stderr=subprocess.PIPE)
 for frame in range(5):time.sleep(.08);snap('cold-start-'+str(frame))
 launch.communicate(timeout=20);assert launch.returncode==0
 adb('shell','settings','put','global','animator_duration_scale','0');time.sleep(.7);wait('Más',True);assert locate(tree(),'Bienvenido a MouVLC') is None
 snap('direct-map')
 tap(wait('Novedades',True));wait('Historial local de mejoras');assert locate(tree(),'2.0.5-dev') is not None;snap('news-local')
 assert scroll('Centrar el mapa no sobrescribe') is not None
 adb('shell','input','keyevent','KEYCODE_BACK');wait('Más',True)
 tap(wait('Buscar actualizaciones',True));wait('Versión de prueba independiente');snap('direct-update');tap(wait('Cerrar',True));wait('Más',True)
 timetable_menu();tap(wait('Importar ZIP GTFS autorizado'));wait('Elige sólo un ZIP');tap(wait('Cancelar',True));wait('Más',True)
 timetable_menu();wait('Importar ZIP GTFS autorizado');assert scroll('Solo importar') is not None;snap('gtfs-gate');adb('shell','input','keyevent','KEYCODE_BACK');wait('Más',True)
 settings();snap('settings-light')
 tap(scroll('Guía de inicio'));wait('Bienvenido a MouVLC');tap(wait('Continuar',True));wait('Tu mapa, a tu manera');snap('welcome-step2');tap(scroll('Oscuro'));tap(scroll('Callejero sin conexión'));tap(wait('Continuar',True));wait('Listo para viajar');snap('welcome-step3');tap(scroll('Voz de navegación desactivada'));tap(wait('Empezar',True));wait('Más',True)
 settings();prefs=adb('shell','run-as',PACKAGE,'cat','shared_prefs/local.xml');assert 'name="theme" value="2"' in prefs and 'name="offlineLayer" value="true"' in prefs and 'name="voice" value="false"' in prefs
 assert locate(tree(),'Oscuro') is not None;snap('settings-dark')
 tap(scroll('Buscar actualizaciones'));wait('Versión de prueba independiente');snap('update-channel');tap(wait('Cerrar',True))
 tap(scroll('Diagnóstico local'));wait('No contiene ubicaciones');snap('diagnostics');tap(wait('Cerrar',True))
 tap(scroll('Acerca de MouVLC'));wait('Nicolás Rivas');snap('about');assert locate(tree(),'2.0.5-dev') is not None
 assert scroll('Apache License 2.0') is not None
 assert scroll('© GeoNames contributors') is not None;assert scroll('CityBikes · Valenbisi/JCDecaux') is not None;assert scroll('Transitous · MOTIS') is not None;snap('data-attributions')
 adb('shell','input','keyevent','KEYCODE_BACK');wait('Personaliza MouVLC')
 adb('shell','input','keyevent','KEYCODE_BACK');wait('Más',True)
 settings();assert locate(tree(),'Oscuro') is not None
 # Accessibility check on the disposable emulator only. The map rendering remains unchanged.
 adb('shell','input','keyevent','KEYCODE_BACK');wait('Ajustes',True)
 adb('shell','settings','put','system','font_scale','1.3')
 adb('shell','am','force-stop',PACKAGE)
 adb('shell','am','start','-n',PACKAGE+'/com.buddyapps.appandroid.MainActivity')
 wait('Ajustes',True);wait('Buscar actualizaciones',True);wait('Novedades',True);wait('¿Adónde vas?',True);snap('direct-map-130')
 tap(wait('Novedades',True));wait('Historial local de mejoras');snap('news-local-130')
 adb('shell','settings','put','system','font_scale','1.0')
 adb('shell','am','force-stop',PACKAGE)
 print('PASS welcome optional skip/no repeat and staged choices, direct map > Settings and release history, theme persisted, diagnostics privacy, update debug channel, About maintainer and installed build, back to map, offline')
except Exception:
 try:Path('settings-qa/failure.xml').write_text(ET.tostring(tree(),encoding='unicode'));snap('failure')
 except Exception:pass
 raise

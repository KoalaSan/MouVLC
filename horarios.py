"""Consulta GTFS por día de servicio. Python 3.10+ sin dependencias."""
import io,csv,zipfile,urllib.request,sys,datetime as dt,unicodedata
from pathlib import Path
URL={'metro':'https://www.metrovalencia.es/google_transit_feed/google_transit.zip','bus':'https://gateway.softoursistemas.com/auth/public/gtfs/atmv-publico/active'}
def norm(s):
 return ''.join(c for c in unicodedata.normalize('NFD',s.lower()) if not unicodedata.combining(c)).strip()
def rows(z,name):
 with z.open(name+'.txt') as f:
  yield from csv.DictReader(io.TextIOWrapper(f,encoding='utf-8-sig',newline=''),skipinitialspace=True)
def active(z,date):
 key=date.strftime('%Y%m%d')
 day='monday tuesday wednesday thursday friday saturday sunday'.split()[date.weekday()]
 ids=set()
 if 'calendar.txt' in z.namelist():
  ids={r['service_id'] for r in rows(z,'calendar') if r['start_date']<=key<=r['end_date'] and r[day]=='1'}
 if 'calendar_dates.txt' in z.namelist():
  for r in rows(z,'calendar_dates'):
   if r['date']==key:
    (ids.add if r['exception_type']=='1' else ids.discard)(r['service_id'])
 return ids
def seconds(s):
 h,m,*rest=map(int,s.split(':'))
 return h*3600+m*60+sum(rest)
def run(provider,date,origin='',destination='',time='00:00'):
 p=Path(provider+'.zip')
 if not p.exists() or '--actualizar' in sys.argv:
  with urllib.request.urlopen(URL[provider],timeout=45) as f:
   data=f.read(40_000_001)
  if len(data)>40_000_000: raise ValueError('Descarga demasiado grande')
 else: data=p.read_bytes()
 with zipfile.ZipFile(io.BytesIO(data)) as z:
  if sum(i.file_size for i in z.infolist())>250_000_000 or len(z.infolist())>80: raise ValueError('Límite GTFS')
  if z.testzip(): raise ValueError('ZIP dañado')
  ids=active(z,dt.date.fromisoformat(date))
  stops={r['stop_id']:r['stop_name'] for r in rows(z,'stops')}
  lines={r['route_id']:r['route_short_name'] for r in rows(z,'routes')}
  trips={r['trip_id']:r for r in rows(z,'trips') if r['service_id'] in ids}
  print(provider,date,len(stops),'paradas ·',len(lines),'variantes ·',len(trips),'viajes activos')
  if not trips: raise ValueError('Sin servicio para la fecha o calendario caducado')
  if 'stop_times.txt' not in z.namelist(): raise ValueError('Faltan horarios')
  if not p.exists() or '--actualizar' in sys.argv:
   t=p.with_suffix('.tmp')
   t.write_bytes(data)
   t.replace(p)
  if not destination:
   for k,v in stops.items():
    if origin and norm(origin) in norm(v): print(k,v)
   return
  def match(s):
   found={k for k,v in stops.items() if norm(s)==norm(v) or s==k}
   if not found: raise ValueError('Nombre exacto o ID necesario para '+s)
   return found
  a,b=match(origin),match(destination)
  starts,ends={},{}
  for r in rows(z,'stop_times'):
   k=r['trip_id']
   if k not in trips: continue
   if r['stop_id'] in a and r.get('pickup_type','0')=='0' and r['departure_time'] and seconds(r['departure_time'])>=seconds(time):
    starts.setdefault(k,[]).append((int(r['stop_sequence']),r['departure_time']))
   if r['stop_id'] in b and r.get('drop_off_type','0')=='0' and r['arrival_time']:
    ends.setdefault(k,[]).append((int(r['stop_sequence']),r['arrival_time']))
  out=sorted((seconds(x),x,y,lines[trips[k]['route_id']],trips[k].get('trip_headsign','')) for k in starts for i,x in starts[k] for j,y in ends.get(k,[]) if j>i and seconds(y)>=seconds(x))
  print(origin,'→',destination,'· horarios programados · sin transbordos')
  for _,x,y,l,h in out[:8]: print(x,'→',y,'·',l,h)
  if not out: print('Sin resultados directos en el día de servicio')
if __name__=='__main__':
 run(*[s for s in sys.argv[1:] if s!='--actualizar'])

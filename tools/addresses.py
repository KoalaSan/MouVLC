# D.G. del Catastro INSPIRE Addresses. pip install utm
import re,zipfile,utm,subprocess,pathlib
def fetch(url,file):
 if not pathlib.Path(file).exists():subprocess.run(['curl','-fsSL',url,'-o',file],check=True)
fetch('https://www.catastro.hacienda.gob.es/INSPIRE/Addresses/46/ES.SDGC.AD.atom_46.xml','build/atom')
urls=re.findall('enclosure" href="([^"]+)',open('build/atom',encoding='latin1').read())
with open('build/portales','w') as out:
 for code,town in [('46080','Burjassot'),('46137','Godella'),('46192','Paterna'),('46171','Mislata'),('46218','Rocafort'),('46900','València')]:
  f='build/'+code+'.zip'
  fetch(next(u for u in urls if '/'+code+'-' in u),f)
  z=zipfile.ZipFile(f)
  s=z.read(next(n for n in z.namelist() if n.endswith('.gml'))).decode('latin1')
  assert 'EPSG::25830' in s
  streets=dict(re.findall(r'<AD:ThoroughfareName gml:id="([^"]+)">.*?<GN:text>\s*([^<]+)',s,re.S))
  groups={}
  for a in re.finditer(r'<AD:Address gml:id=.*?</AD:Address>',s,re.S):
   block=a.group()
   key=re.search(r'#(ES.SDGC.TN.[^"]+)',block)
   num=re.search('<AD:designator>([^<]+)</AD:designator>',block)
   if not key or not num or key[1] not in streets or 'Entrance' not in block:continue
   name=streets[key[1]].strip().title()
   x,y=map(float,re.search('<gml:pos>([^<]+)',block)[1].split())
   lat,lon=utm.to_latlon(x,y,30,northern=True)
   if not 39<lat<40 or not -1<lon<0:continue
   groups.setdefault(name,[]).append('%s:%d:%d'%(num[1].strip(),round(lat*1e6),round(lon*1e6)))
  print(town,len(groups),sum(map(len,groups.values())),flush=True)
  for n,pts in groups.items():print(town,n,','.join(pts),sep='\t',file=out)

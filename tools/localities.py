"""Generate offline city index. CC BY 4.0 GeoNames, see THIRD_PARTY_NOTICES.md."""
import io, pathlib, re, struct, unicodedata, zipfile, subprocess
from collections import Counter
base=pathlib.Path("build/geo")
base.mkdir(parents=True,exist_ok=True)
def source(name):
    target=base/name
    if not target.exists():
        subprocess.run(["curl","-fLsS","https://download.geonames.org/export/dump/"+name,"-o",str(target)],check=True)
    return target
def norm(name):
    return "".join(c for c in unicodedata.normalize("NFD",name.lower()) if unicodedata.category(c)!="Mn")
provinces={}
for line in source('admin2Codes.txt').read_text().splitlines():
    k,name,*_=line.split("\t")
    if k.startswith('ES.'):
        provinces[k]=re.sub('^(Provincia de |Província de |Province of |Provincia da |Provincia do )','',name)
rows={}
for name in ['cities15000','ES']:
    with zipfile.ZipFile(source(name+'.zip')) as z:
        for line in io.TextIOWrapper(z.open(name+'.txt'),encoding='utf-8'):
            f=line.strip().split('\t')
            if f[6]!='P' or f[7] in ('PPLQ','PPLH','PPLW','PPLCH','PPLS','PPLF','PPLX'):continue
            if abs(float(f[4]))>85:continue
            c=f[8]; province=provinces.get('.'.join([c,f[10],f[11]]),'')
            key=norm(f[1]); pop=int(f[14] or 0)
            rows[f[0]]=(key,0 if c=='ES' else 1,-pop,round(float(f[4])*1e6),round(float(f[5])*1e6),f[1],province,c)
out=pathlib.Path('app-android/assets/towns.dat')
with out.open('wb') as b:
    b.write(struct.pack('>I',len(rows)))
    for key,_,neg,y,x,title,province,c in sorted(rows.values()):
        b.write(struct.pack('>iii',y,x,-neg))
        for value in (key,title,province,c):
            data=value.encode('utf-8')
            b.write(struct.pack('>H',len(data))+data)
print(len(rows),'places,',sum(r[-1]=='ES' for r in rows.values()),'in Spain,',out.stat().st_size,'bytes')

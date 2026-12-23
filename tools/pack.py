import sys,struct,math
nodes={}; pts=[]; ways={}; edges=[]; pois=[]; turns=[]; barriers={}; streets=set()
def allow(v,base):
 return base if not v else v in ['yes','permissive','designated','official','public']
for line in open(sys.argv[1]):
 if line.startswith('B '):
  _,i,t,*v=line.split();barriers[i]=0 if v and v[0] in ['no','private'] else 15 if t in ['cattle_grid','toll_booth','border_control'] or v and v[0]=='yes' else 12
 if line.startswith('P'):
  _,y,x,cat,name,alt=line.rstrip('\n').split('\t');pois.append((int(y),int(x),name.strip(),cat+' '+alt))
 if line.startswith('R '):
  _,a,b,c,k,*rest=line.split()
  if b in nodes and a in ways and c in ways:turns.append((ways[a][0],nodes[b],ways[c][0],k.startswith('only'),3 if rest and 'bicycle' in rest[0] else 7))
 if not line.startswith('W'):continue
 _,way,h,name,access,mv,car,moto,bike,foot,one,ob,junction,limit,toll,veh,cycle,alt,geo=line.rstrip('\n').split('\t')
 road=h.removesuffix('_link')
 speed={'motorway':90,'trunk':70,'primary':38,'secondary':34,'tertiary':30,'residential':22,'service':13,'unclassified':25,'living_street':10,'track':10}.get(road,0)
 if not speed and h not in ['path','pedestrian','footway','steps','cycleway','bridleway']:continue
 drive=bool(speed) and road!='track'
 walk=road not in ['motorway','trunk','cycleway','bridleway']
 mask=allow(car or mv or veh or access,drive)+2*allow(moto or mv or veh or access,drive)+4*allow(bike or veh or access,walk and h not in ['footway','pedestrian','steps'] or h=='cycleway')+8*allow(foot or access,walk)
 if not mask:continue
 flags=(toll=='yes')+2*(road in ['motorway','trunk'])+4*(h=='steps')+8*(h=='cycleway' or bool(cycle) and cycle!='no')+16*(junction=='roundabout')
 lim=int(limit) if limit.isdigit() and int(limit)<=150 else 0
 ways[way]=(len(ways),name,lim,min(speed or 12,lim or 120),flags)
 if not one and (junction=='roundabout' or road=='motorway'):one='yes'
 seq=[]
 for part in geo.split():
  i,y,x=part.split(',')
  if i not in nodes:nodes[i]=len(pts);pts.append((int(y),int(x)))
  seq.append((nodes[i],barriers.get(i,15)))
 if name and seq:
  y,x=pts[seq[len(seq)//2][0]];key=(name,y//12000,x//12000)
  if key not in streets:pois.append((y,x,name,'calle '+alt));streets.add(key)
 for (a,ma),(b,mb) in zip(seq,seq[1:]):
  for u,v,rev in [(a,b,False),(b,a,True)]:
   def wrong(o):return o in ['yes','true','1'] if rev else o=='-1'
   m=mask&ma&mb
   if wrong(one):m&=12
   if wrong(ob or one) and 'opposite' not in cycle:m&=11
   if m and u!=v:edges.append((u,v,len(ways)-1,m))
out=open('app-android/assets/valencia.bin','wb')
def write(fmt,*args):out.write(struct.pack('>'+fmt,*args))
def string(s):
 b=s.encode();write('H',len(b));out.write(b)
counts=list(map(len,[pts,ways,edges,turns,pois]));print(counts);write('5i',*counts)
for p in pts:write('ii',*p)
for i,n,l,s,f in ways.values():string(n);write('BBB',l,s,f)
for e in edges:write('iiiB',*e)
for r in turns:write('iiiBB',*r)
for y,x,n,k in pois:write('ii',y,x);string(n);string(k)

#include <osmium/io/pbf_input.hpp>
#include <osmium/visitor.hpp>
#include <osmium/handler.hpp>
#include <unordered_map>
#include <iostream>
using namespace std;
struct Pt {int y,x;};
unordered_map<long,Pt> pts;
string val(const osmium::TagList&t,const char*k){auto p=t[k];return p?p:"";}
struct Extract:osmium::handler::Handler{
 void poi(Pt p,const osmium::TagList&t){
  string cat;for(auto k:{"amenity","shop","tourism","leisure","railway","place","aeroway","public_transport","healthcare","historic"})if(t[k]){cat=t[k];break;}
  string name=val(t,"name");
  if(name.empty()&&(cat=="parking"||cat=="fuel"||cat=="charging_station"))name=val(t,"operator")+" "+cat;
  if(cat!=""&&name!="")cout<<"P\t"<<p.y<<"\t"<<p.x<<"\t"<<cat<<"\t"<<name<<"\t"<<val(t,"name:es")<<"\n";
 }
 void node(const osmium::Node&n){
  auto l=n.location();if(l.y()<393700000||l.y()>395650000||l.x()<-5200000||l.x()>-2900000)return;
  Pt p{l.y(),l.x()};pts[n.id()]=p;auto&t=n.tags();if(!t.empty())poi(p,t);
  if(t["barrier"])cout<<"B "<<n.id()<<" "<<t["barrier"]<<" "<<val(t,"access")<<"\n";
 }
 void way(const osmium::Way&w){
  auto&t=w.tags();if(w.nodes().empty())return;
  auto it=pts.find(w.nodes().front().ref());if(it==pts.end())return;
  poi(it->second,t);if(!t["highway"]||val(t,"area")=="yes")return;
  cout<<"W\t"<<w.id();for(auto k:{"highway","name","access","motor_vehicle","motorcar","motorcycle","bicycle","foot","oneway","oneway:bicycle","junction","maxspeed","toll","vehicle","cycleway","name:es"})cout<<"\t"<<val(t,k);
  cout<<"\t";for(auto&n:w.nodes()){auto i=pts.find(n.ref());if(i==pts.end())break;cout<<n.ref()<<","<<i->second.y<<","<<i->second.x<<" ";}cout<<"\n";
 }
 void relation(const osmium::Relation&r){
  if(!r.tags()["restriction"])return;
  long a=0,b=0,c=0;for(auto&m:r.members()){string k=m.role();if(k=="from")a=m.ref();if(k=="via"&&m.type()==osmium::item_type::node)b=m.ref();if(k=="to")c=m.ref();}
  if(pts.count(b))cout<<"R "<<a<<" "<<b<<" "<<c<<" "<<r.tags()["restriction"]<<" "<<val(r.tags(),"except")<<"\n";
 }
};
int main(int argc,char**argv){ios::sync_with_stdio(false);osmium::io::Reader reader{argv[1]};Extract h;osmium::apply(reader,h);reader.close();}

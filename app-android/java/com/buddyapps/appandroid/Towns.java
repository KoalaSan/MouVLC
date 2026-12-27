package com.buddyapps.appandroid;
import java.io.*;
import java.util.*;
import java.nio.charset.StandardCharsets;
import static com.buddyapps.appandroid.Roads.Place;

/** Flat sorted gazetteer. Decode display fields only for visible matches. */
final class Towns {
 static final class Town extends Place {
  Town(double lat,double lon,String name){super(lat,lon,name);}
 }
 private final byte[] data;
 private final int[] offsets;
 private final HashMap<String,String> aliases=new HashMap<>();
 private static final Locale SPANISH=new Locale("es");
 Towns(InputStream raw)throws IOException{
  try(InputStream in=raw; ByteArrayOutputStream bytes=new ByteArrayOutputStream(2800000)){
   byte[] buffer=new byte[32768];int n;
   while((n=in.read(buffer))!=-1)bytes.write(buffer,0,n);
   data=bytes.toByteArray();
  }
  offsets=new int[number(0)];
  int pos=4;
  for(int i=0;i<offsets.length;i++){
   offsets[i]=pos;pos+=12;
   for(int j=0;j<4;j++)pos+=2+len(pos);
  }
  if(pos!=data.length)throw new IOException("towns.dat");
  aliases.put("la coruna","a coruna");aliases.put("gerona","girona");aliases.put("lerida","lleida");
  aliases.put("orense","ourense");aliases.put("alacant","alicante");aliases.put("elx","elche");
  aliases.put("londres","london");aliases.put("nueva york","new york city");aliases.put("lisboa","lisbon");
 }
 private int number(int i){return (data[i]<<24)|((data[i+1]&255)<<16)|((data[i+2]&255)<<8)|(data[i+3]&255);}
 private int len(int pos){return (data[pos]&255)*256+(data[pos+1]&255);}
 private String text(int pos){return new String(data,pos+2,len(pos),StandardCharsets.UTF_8);}
 private String key(int idx){return text(offsets[idx]+12);}
 private Town town(int idx){
  int pos=offsets[idx],p=pos+12;p+=len(p)+2;
  String name=text(p);p+=len(p)+2;
  String province=text(p);p+=len(p)+2;
  String country=new Locale("",text(p)).getDisplayCountry(SPANISH);
  return new Town(number(pos)/1e6,number(pos+4)/1e6,name+" · "+(province.isEmpty()||province.equalsIgnoreCase(name)?"":province+", ")+country);
 }
 List<Place> search(String query,int max){
  String term=Network.norm(query);
  if(term.length()<2||term.length()>100)return Collections.emptyList();
  ArrayList<Place> result=new ArrayList<>();
  append(result,term,max);
  if(aliases.containsKey(term))append(result,aliases.get(term),max);
  return result;
 }
 private void append(ArrayList<Place> result,String term,int max){
  int lo=0,hi=offsets.length;
  while(lo<hi){int m=(lo+hi)>>>1;if(key(m).compareTo(term)<0)lo=m+1;else hi=m;}
  ArrayList<Integer> found=new ArrayList<>();
  for(int i=lo;i<offsets.length;i++){
   String name=key(i);if(!name.startsWith(term))break;
   if(name.equals(term)){result.add(town(i));if(result.size()>=max)return;}
   else found.add(i);
  }
  found.sort((i,j)->Integer.compare(number(offsets[j]+8),number(offsets[i]+8)));
  for(int i:found){if(result.size()>=max)break;result.add(town(i));}
 }
}

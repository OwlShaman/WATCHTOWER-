package org.watchtower.alert;
import android.content.*;
import android.graphics.*;
import org.json.*;
import java.net.*;
import java.io.*;
import java.time.*;
import java.util.*;
import java.nio.charset.StandardCharsets;
final class FieldData {
 static final String FS="https://apps.fs.usda.gov/arcx/rest/services/EDW/";
 static final String HYDRO="https://hydro.nationalmap.gov/arcgis/rest/services/nhd/MapServer/";
 static final String IMAGERY="https://basemap.nationalmap.gov/arcgis/rest/services/USGSImageryOnly/MapServer/tile/";
 static final String NAIP="https://imagery.nationalmap.gov/arcgis/rest/services/USGSNAIPPlus/ImageServer/exportImage";
 static final String TOPO="https://basemap.nationalmap.gov/arcgis/rest/services/USGSTopo/MapServer/tile/";
 static final String DISCLAIMER="Offline intelligence reflects the records available when downloaded. Source surveys can be older; conditions, closures, water and wildlife may change. A mapped water source is not proof of flow, access or potability. Never rely on a map to identify edible plants or locate game. Observe local access, hunting and harvesting laws. Not an emergency navigation guarantee.";
 static final class Area{
  final int z,x,y,size; final double west,east,north,south;
  Area(double lat,double lon,int level,int span){z=level;size=Math.max(3,Math.min(7,span));int n=1<<z;double yy=(1-Math.log(Math.tan(Math.PI/4+Math.toRadians(lat)/2))/Math.PI)/2*n;
   x=Math.max(0,Math.min(n-size,(int)Math.floor((lon+180)/360*n)-size/2));y=Math.max(0,Math.min(n-size,(int)Math.floor(yy)-size/2));
   west=x*360.0/n-180;east=(x+size)*360.0/n-180;north=latitude(y,z);south=latitude(y+size,z);}
  static double latitude(int y,int z){return Math.toDegrees(Math.atan(Math.sinh(Math.PI*(1-2.0*y/(1<<z)))));}
  String bbox(){return String.format(Locale.US,"%.7f,%.7f,%.7f,%.7f",west,south,east,north);}
  JSONObject json()throws Exception{return new JSONObject().put("west",west).put("east",east).put("north",north).put("south",south).put("z",z).put("x",x).put("y",y).put("size",size).put("totalTiles",size*size);}
 }
 interface Progress{void update(String s);}
 static File root(Context c){File f=new File(c.getFilesDir(),"fieldpacks");f.mkdirs();return f;}
 static byte[] bytes(String url,int limit)throws Exception{
  URL u=new URL(url);if(!u.getProtocol().equals("https"))throw new IOException("HTTPS required");javax.net.ssl.HttpsURLConnection c=(javax.net.ssl.HttpsURLConnection)u.openConnection();c.setInstanceFollowRedirects(false);c.setConnectTimeout(10000);c.setReadTimeout(15000);c.setRequestProperty("User-Agent","WATCHTOWER-Android/0.3 wilderness prototype");
  try{if(c.getResponseCode()!=200)throw new IOException("HTTP "+c.getResponseCode());try(InputStream in=c.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream()){byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1){if(out.size()+n>limit)throw new IOException("Response too large");out.write(b,0,n);}return out.toByteArray();}}finally{c.disconnect();}
 }
 static String enc(String s)throws Exception{return URLEncoder.encode(s,"UTF-8");}
 static JSONObject query(Area a,String url,String where,String fields)throws Exception{
  String uri=url+"/query?f=json&where="+enc(where)+"&geometry="+enc(a.bbox())+"&geometryType=esriGeometryEnvelope&inSR=4326&outSR=4326&spatialRel=esriSpatialRelIntersects&outFields="+enc(fields)+"&returnGeometry=true&resultRecordCount=1000&returnZ=false&returnM=false";
  JSONObject d=new JSONObject(new String(bytes(uri,12000000),StandardCharsets.UTF_8));if(d.has("error"))throw new IOException(d.optJSONObject("error").optString("message","Source rejected request"));JSONArray features=d.getJSONArray("features");
  return new JSONObject().put("features",features).put("partial",d.optBoolean("exceededTransferLimit")||features.length()>=1000).put("downloaded",Instant.now().toString());
 }
 static File download(Context c,Area a,boolean imagery,boolean highDetail,Progress progress)throws Exception{
  if(!NetMode.bulk(c))throw new IOException("Map downloads require an ordinary data connection");
  File dir=new File(root(c),"pack-"+System.currentTimeMillis());if(!dir.mkdir())throw new IOException("Cannot create pack");boolean done=false;
  try{
   JSONObject meta=a.json().put("downloaded",Instant.now().toString());JSONArray layers=new JSONArray();int success=0;
   String[][] sources={
    {"Recreation sites",FS+"EDW_InfraRecreationSites_01/MapServer/0","1=1","site_name,water_availability,restroom_availability,restrictions,season_description","site_name"},
    {"Forest trails",FS+"EDW_TrailNFSPublish_01/MapServer/0","1=1","trail_name","trail_name"},
    {"Springs / seeps",HYDRO+"0","FTYPE=458","GNIS_NAME,FTYPE,FDATE","GNIS_NAME"},
    {"Streams / rivers",HYDRO+"6","1=1","GNIS_NAME,FTYPE,FDATE","GNIS_NAME"},
    {"Lakes / ponds",HYDRO+"12","1=1","GNIS_NAME,FTYPE,FDATE","GNIS_NAME"}};
   for(String[] src:sources){if(Thread.currentThread().isInterrupted())throw new InterruptedIOException();progress.update("Downloading "+src[0]+"…");JSONObject l;
    try{if(!NetMode.bulk(c))throw new IOException("Limited network");l=query(a,src[1],src[2],src[3]);success++;}catch(Exception ex){l=new JSONObject().put("error","Unavailable or download limit reached").put("features",new JSONArray());}
    l.put("name",src[0]).put("source",src[1]).put("label",src[4]);layers.put(l);
   }
   int tiles=mosaic(c,a,TOPO,new File(dir,"topo.png"),"Topographic",progress);
   int images=imagery?mosaic(c,a,IMAGERY,new File(dir,"imagery.png"),"Aerial imagery",progress):0;
   if(success==0&&tiles==0&&images==0)throw new IOException("No resource data could be downloaded");
   int highTopo=0,highAerial=0; if(highDetail){highTopo=detailTiles(c,a,false,dir,progress);if(imagery)highAerial=detailTiles(c,a,true,dir,progress);}
   meta.put("detailZ",a.z+1).put("detailTopo",highTopo).put("detailAerial",highAerial).put("detailRequested",highDetail).put("topoTiles",tiles).put("imageryTiles",images).put("imageryRequested",imagery).put("layers",layers).put("completeTime",Instant.now().toString());
   File temp=new File(dir,"manifest.tmp");try(FileOutputStream out=new FileOutputStream(temp)){out.write(meta.toString().getBytes(StandardCharsets.UTF_8));out.getFD().sync();}if(!temp.renameTo(new File(dir,"manifest.json")))throw new IOException("Could not finalize pack");
   done=true;return dir;
  }finally{if(!done){File[] files=dir.listFiles();if(files!=null)for(File file:files)file.delete();dir.delete();}}
 }
 static String tileUrl(boolean imagery,int z,int x,int y){if(!imagery||z<=16)return (imagery?IMAGERY:TOPO)+z+"/"+y+"/"+x;double w=20037508.342789244,step=2*w/(1<<z);double west=-w+x*step,east=west+step,north=w-y*step,south=north-step;return String.format(Locale.US,"%s?bbox=%.4f,%.4f,%.4f,%.4f&bboxSR=3857&imageSR=3857&size=256,256&format=jpg&f=image",NAIP,west,south,east,north);}
 static String detailName(boolean aerial,int x,int y){return (aerial?"hi-a-":"hi-t-")+x+"-"+y+".tile";}
 static int detailTiles(Context c,Area a,boolean aerial,File dir,Progress progress)throws Exception{int size=a.size*2,count=0,z=a.z+1;for(int dy=0;dy<size;dy++)for(int dx=0;dx<size;dx++){if(Thread.currentThread().isInterrupted()||!NetMode.bulk(c))throw new InterruptedIOException("Detail download interrupted");progress.update((aerial?"High-detail aerial ":"High-detail topo ")+(dy*size+dx+1)+"/"+(size*size));int x=a.x*2+dx,y=a.y*2+dy;try{byte[] raw=bytes(tileUrl(aerial,z,x,y),1500000);BitmapFactory.Options o=new BitmapFactory.Options();o.inJustDecodeBounds=true;BitmapFactory.decodeByteArray(raw,0,raw.length,o);if(o.outWidth!=256||o.outHeight!=256)continue;try(FileOutputStream os=new FileOutputStream(new File(dir,detailName(aerial,x,y)))){os.write(raw);}count++;}catch(Exception ignored){}}return count;}
 static int mosaic(Context c,Area a,String base,File output,String label,Progress progress)throws Exception{
  Bitmap b=Bitmap.createBitmap(256*a.size,256*a.size,Bitmap.Config.ARGB_8888);int count=0;Canvas cv=new Canvas(b);cv.drawColor(0xff11242f);
  try{for(int dy=0;dy<a.size;dy++)for(int dx=0;dx<a.size;dx++){if(Thread.currentThread().isInterrupted())throw new InterruptedIOException();if(!NetMode.bulk(c))throw new IOException("Connection became unavailable or constrained");progress.update(label+" "+(dy*a.size+dx+1)+"/"+(a.size*a.size)+"…");
   try{byte[] raw=bytes(tileUrl(base.equals(IMAGERY),a.z,a.x+dx,a.y+dy),1500000);Bitmap tile=BitmapFactory.decodeByteArray(raw,0,raw.length);if(tile==null)throw new IOException("Invalid tile");cv.drawBitmap(tile,null,new Rect(dx*256,dy*256,(dx+1)*256,(dy+1)*256),new Paint(3));tile.recycle();count++;}catch(Exception ignored){}}
   if(count>0)try(FileOutputStream os=new FileOutputStream(output)){if(!b.compress(Bitmap.CompressFormat.PNG,100,os))throw new IOException("Map save failed");}return count;
  }finally{b.recycle();}
 }
 static JSONObject read(File f)throws Exception{try(InputStream in=new FileInputStream(new File(f,"manifest.json"));ByteArrayOutputStream out=new ByteArrayOutputStream()){byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1){if(out.size()+n>70000000)throw new IOException("Pack too large");out.write(b,0,n);}return new JSONObject(out.toString("UTF-8"));}}
 static List<File> packs(Context c){File[] dirs=root(c).listFiles(f->f.isDirectory()&&new File(f,"manifest.json").isFile());ArrayList<File> a=new ArrayList<>();if(dirs!=null)Collections.addAll(a,dirs);a.sort(Comparator.comparing(File::getName).reversed());return a;}
 static String attr(JSONObject a,String key){if(a==null)return "";Iterator<String> keys=a.keys();while(keys.hasNext()){String k=keys.next();if(k.equalsIgnoreCase(key)&&!a.isNull(k))return a.optString(k);}return "";}
}

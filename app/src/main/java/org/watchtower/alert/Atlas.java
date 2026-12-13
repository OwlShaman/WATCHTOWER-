package org.watchtower.alert;

import android.app.AlertDialog;
import android.graphics.*;
import android.text.*;
import android.view.*;
import android.widget.*;
import java.text.Normalizer;
import java.util.*;
import org.json.*;

/** Natural Earth overview vectors and a local-only search. Labels are not event positions. */
final class Atlas {
    final WorldMap map;
    final List<WorldMap.City> countries=new ArrayList<>();
    final List<WorldMap.Shape> water=new ArrayList<>(),lines=new ArrayList<>();
    final Paint ink=new Paint(Paint.ANTI_ALIAS_FLAG);
    WorldMap.City target;
    Atlas(WorldMap m){
        map=m;
        try{
            JSONArray a=m.asset("countries.json");
            for(int i=0;i<a.length();i++){
                JSONArray c=a.getJSONArray(i);
                countries.add(new WorldMap.City(c.getString(0),c.getDouble(1),c.getDouble(2),c.getInt(3),"Country"));
            }
            countries.sort(Comparator.comparingInt(c->c.rank));
        }catch(Exception ignored){}
    }
    boolean loaded;
    void prepare(){
        if(loaded)return;
        loaded=true;
        Thread reader=new Thread(()->{
            List<WorldMap.Shape> a=paths("lakes.json",0xff0b364b);
            List<WorldMap.Shape> b=paths("rivers.json",0xff469bbe);
            b.addAll(paths("regions.json",0xd29eb3bd));
            map.post(()->{water.addAll(a);lines.addAll(b);map.invalidate();});
        },"WatchtowerAtlas");
        reader.start();
    }
    List<WorldMap.Shape> paths(String file,int color){
        List<WorldMap.Shape> result=new ArrayList<>();
        try{
            JSONArray a=map.asset(file);
            for(int i=0;i<a.length();i++){
                JSONArray row=a.getJSONArray(i);
                Path p=new Path();float last=0;
                for(int j=0;j+1<row.length();j+=2){
                    float x=(float)row.getDouble(j),y=WorldMap.merc(row.getDouble(j+1));
                    if(j==0||Math.abs(x-last)>180)p.moveTo(x,y);else p.lineTo(x,y);
                    last=x;
                }
                result.add(new WorldMap.Shape(p,color));
            }
        }catch(Exception ignored){}
        return result;
    }
    void draw(Canvas c,RectF viewport,float u){
        if(map.zoom<3)return;
        prepare();
        ink.setStyle(Paint.Style.FILL);
        for(WorldMap.Shape s:water)if(RectF.intersects(s.bounds,viewport)){
            ink.setColor(s.color);c.drawPath(s.path,ink);
        }
        ink.setStyle(Paint.Style.STROKE);
        ink.setStrokeWidth(map.dp(map.zoom>12?1.35f:.75f)/u);
        for(WorldMap.Shape s:lines)if(RectF.intersects(s.bounds,viewport)){
            ink.setColor(s.color);c.drawPath(s.path,ink);
        }
    }
    void labels(Canvas c){
        List<RectF> taken=new ArrayList<>();
        float d=map.dp(1);
        taken.add(new RectF(0,0,94*d,35*d));
        taken.add(new RectF(0,map.getHeight()-61*d,118*d,map.getHeight()));
        for(WorldMap.Group g:map.displayed)taken.add(new RectF(g.x-16*d,g.y-16*d,g.x+16*d,g.y+16*d));
        if(target!=null)print(c,taken,target,true,false);
        if(map.zoom<1.8f){
            String[] names={"NORTH AMERICA","SOUTH AMERICA","AFRICA","EUROPE","ASIA","AUSTRALIA"};
            double[] lat={47,-15,8,52,44,-25},lon={-106,-60,18,16,96,134};
            for(int i=0;i<names.length;i++)print(c,taken,new WorldMap.City(names[i],lat[i],lon[i],0,""),false,true);
        }else{
            if(map.zoom<22)for(WorldMap.City country:countries){
                if(country.rank>(map.zoom<3?2:map.zoom<6?4:9))break;
                if(country!=target)print(c,taken,country,false,true);
            }
            int limit=map.zoom<3?1:map.zoom<6?3:map.zoom<15?6:10;
            for(WorldMap.City city:map.cities){
                if(city.rank>limit)break;
                if(city!=target)print(c,taken,city,false,false);
            }
        }
    }
    void print(Canvas c,List<RectF> taken,WorldMap.City city,boolean focus,boolean area){
        float x=map.x(city.lon),y=map.y(city.lat),d=map.dp(1);
        if(x<0||x>map.getWidth()||y<16*d||y>map.getHeight()-26*d)return;
        String name=area?city.name.toUpperCase(Locale.ROOT):city.name;
        ink.setTypeface(area||focus?Typeface.DEFAULT_BOLD:Typeface.DEFAULT);
        ink.setTextSize(d*(focus?13:area?(map.zoom<1.8?8.6f:10):11));
        float width=ink.measureText(name),left=area?x-width/2:x+5*d,base=area?y:y-3*d;
        if(focus){base=y-22*d;left=Math.max(6*d,Math.min(map.getWidth()-width-6*d,x-width/2));}
        RectF rect=new RectF(left-4*d,base-12*d,left+width+4*d,base+5*d);
        if(rect.left<0||rect.right>map.getWidth()||rect.top<0)return;
        for(RectF r:taken)if(RectF.intersects(r,rect))return;
        taken.add(rect);
        ink.setStyle(Paint.Style.STROKE);ink.setStrokeWidth(3*d);ink.setColor(0xed03121e);
        ink.setStrokeJoin(Paint.Join.ROUND);c.drawText(name,left,base,ink);
        ink.setStyle(Paint.Style.FILL);ink.setColor(focus?0xffffedaa:area?0xffb9e7ee:0xffe2f2fb);
        c.drawText(name,left,base,ink);
        if(!area&&!focus)c.drawCircle(x,y,1.75f*d,ink);
        if(focus){
            ink.setStyle(Paint.Style.STROKE);ink.setStrokeWidth(1.6f*d);c.drawCircle(x,y,8*d,ink);
            for(int i=0;i<4;i++){c.save();c.rotate(i*90,x,y);c.drawLine(x+5*d,y,x+12*d,y,ink);c.restore();}
        }
    }
    private static final java.util.regex.Pattern MARKS=java.util.regex.Pattern.compile("\\p{M}+");
    static String key(String s){
        return MARKS.matcher(Normalizer.normalize(s,Normalizer.Form.NFD)).replaceAll("").toLowerCase(Locale.ROOT);
    }
    List<WorldMap.City> search(String q){
        String query=key(q.trim());
        List<WorldMap.City> found=new ArrayList<>();
        if(query.isEmpty())return found;
        for(List<WorldMap.City> list:Arrays.asList(countries,map.cities))
            for(WorldMap.City city:list)if(city.search.contains(query))found.add(city);
        found.sort(Comparator.comparingInt(c->c.search.equals(query)?0:c.search.startsWith(query)?1:2));
        return found.subList(0,Math.min(30,found.size()));
    }
    void focus(WorldMap.City city){
        target=city;
        map.centerLon=(float)city.lon;map.centerY=WorldMap.merc(city.lat);
        map.zoom=city.region.equals("Country")?6f:32f;map.clamp();map.invalidate();
    }
    void dialog(){
        android.content.Context context=map.getContext();
        LinearLayout box=new LinearLayout(context);box.setOrientation(LinearLayout.VERTICAL);
        int d=(int)map.dp(14);box.setPadding(d,0,d,0);
        EditText query=new EditText(context);query.setHint("City or country");query.setSingleLine();
        box.addView(query);
        ListView list=new ListView(context);box.addView(list,new LinearLayout.LayoutParams(-1,(int)map.dp(270)));
        ArrayAdapter<String> adapter=new ArrayAdapter<>(context,android.R.layout.simple_list_item_1);
        list.setAdapter(adapter);
        List<WorldMap.City> rows=new ArrayList<>();
        AlertDialog dialog=new AlertDialog.Builder(context).setTitle("Find a place offline")
            .setView(box).setNegativeButton("Close",null).create();
        query.addTextChangedListener(new TextWatcher(){
            public void beforeTextChanged(CharSequence s,int i,int n,int m){}
            public void onTextChanged(CharSequence s,int i,int n,int m){}
            public void afterTextChanged(Editable s){
                rows.clear();rows.addAll(search(s.toString()));adapter.clear();
                for(WorldMap.City city:rows)adapter.add(city.name+"  ·  "+city.region);
                if(rows.isEmpty())adapter.add("No match in the offline index");
            }
        });
        list.setOnItemClickListener((p,v,i,id)->{if(i<rows.size()){focus(rows.get(i));dialog.dismiss();}});
        dialog.show();
    }
}

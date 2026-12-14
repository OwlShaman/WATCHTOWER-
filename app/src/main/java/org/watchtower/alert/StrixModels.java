package org.watchtower.alert;

import android.content.Context;
import android.graphics.Bitmap;
import ai.onnxruntime.*;
import java.io.*;
import java.nio.*;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.regex.*;
import org.json.*;

/** One joint quantized TinyCLIP graph, one session per request. Model outputs can rank references only. */
final class StrixModels {
    static final String[] sceneLabels={"a hamburger on a plate","a dog","a cat","a person indoors","a tent in a campsite",
        "a forest with tall trees","a lake or river","a mountain cliff with rocks","a beach on the coast","a snowy landscape",
        "an open grass field","a city street with buildings","a dry desert","a road or trail","a waterfall","an indoor room","a blank wall"};
    static final class Tokens {
        final Map<String,Integer> vocab=new HashMap<>(),merges=new HashMap<>();
        final char[] alphabet=new char[256];
        final Pattern words=Pattern.compile("'s|'t|'re|'ve|'m|'ll|'d|\\p{L}+|\\p{N}|[^\\s\\p{L}\\p{N}]+");
        Tokens(Context c)throws Exception{
            int extra=256;
            for(int i=0;i<256;i++)alphabet[i]=(char)((i>=33&&i<=126||i>=161&&i<=172||i>=174)?i:extra++);
            try(DataInputStream in=new DataInputStream(new BufferedInputStream(c.getAssets().open("strix.tokens")))){
                int size=in.readInt(),count=in.readInt();
                for(int i=0;i<size;i++)vocab.put(in.readUTF(),in.readInt());
                for(int i=0;i<count;i++)merges.put(in.readUTF(),i);
            }
        }
        long[] encode(String text){
            long[] ids=new long[77];int n=0;ids[n++]=49406;
            Matcher matcher=words.matcher(text.toLowerCase(Locale.ROOT));
            while(n<76&&matcher.find()){
                ArrayList<String> pieces=new ArrayList<>();
                String word=matcher.group();
                for(byte b:word.substring(0,Math.min(64,word.length())).getBytes(StandardCharsets.UTF_8))pieces.add(String.valueOf(alphabet[b&255]));
                int last=pieces.size()-1;
                pieces.set(last,pieces.get(last)+"</w>");
                while(pieces.size()>1){
                    int best=Integer.MAX_VALUE,index=-1;
                    for(int j=1;j<pieces.size();j++){
                        Integer rank=merges.get(pieces.get(j-1)+" "+pieces.get(j));
                        if(rank!=null&&rank<best){best=rank;index=j;}
                    }
                    if(index<0)break;
                    String l=pieces.get(index-1),r=pieces.get(index);
                    for(int j=1;j<pieces.size();j++)if(l.equals(pieces.get(j-1))&&r.equals(pieces.get(j))){
                        pieces.set(j-1,l+r);pieces.remove(j);
                    }
                }
                for(String token:pieces){if(n>=76)break;ids[n++]=vocab.getOrDefault(token,49407);}
            }
            ids[n++]=49407;return Arrays.copyOf(ids,n);
        }
    }
    static float[] pixels(Bitmap source){
        int wh=224*224;
        float[] v=new float[3*wh];if(source==null)return v;
        Bitmap b=Bitmap.createScaledBitmap(source,224,224,true);
        int[] rgb=new int[wh];b.getPixels(rgb,0,224,0,0,224,224);if(b!=source)b.recycle();
        for(int i=0;i<wh;i++){
            v[i]=(((rgb[i]>>16)&255)/255f-.48145466f)/.26862954f;
            v[i+wh]=(((rgb[i]>>8)&255)/255f-.4578275f)/.26130258f;
            v[i+2*wh]=((rgb[i]&255)/255f-.40821073f)/.27577711f;
        }
        return v;
    }
    static double cosine(float[] a,float[] b){
        double s=0,aa=0,bb=0;
        for(int i=0;i<a.length;i++){s+=a[i]*b[i];aa+=a[i]*a[i];bb+=b[i]*b[i];}
        if(aa<=0||bb<=0||!Double.isFinite(s))throw new IllegalArgumentException();
        return s/Math.sqrt(aa*bb);
    }
    static JSONObject infer(Context c,String query,JSONArray docs,Bitmap photo)throws Exception{
        if(query.length()>2000||docs.length()>120)throw new IllegalArgumentException();
        Tokens tokenizer=new Tokens(c);
        List<long[]> sequences=new ArrayList<>();sequences.add(tokenizer.encode(query.isEmpty()?"a photo":query));
        for(int i=0;i<docs.length();i++)sequences.add(tokenizer.encode(docs.getString(i)));
        if(photo!=null)for(String label:sceneLabels)sequences.add(tokenizer.encode(label));
        int n=sequences.size(),max=2;for(long[] a:sequences)max=Math.max(max,a.length);
        long[][] ids=new long[n][max],mask=new long[n][max];
        for(int i=0;i<n;i++){
            long[] seq=sequences.get(i);Arrays.fill(ids[i],49407);System.arraycopy(seq,0,ids[i],0,seq.length);
            Arrays.fill(mask[i],0,seq.length,1);
        }
        OrtEnvironment env=OrtEnvironment.getEnvironment();
        try(var asset=c.getAssets().openFd("strix.onnx");
            var stream=new FileInputStream(asset.getFileDescriptor());
            var opts=new OrtSession.SessionOptions()){
            opts.setIntraOpNumThreads(2);opts.setInterOpNumThreads(1);
            ByteBuffer graph=stream.getChannel().map(FileChannel.MapMode.READ_ONLY,asset.getStartOffset(),asset.getLength());
            try(var session=env.createSession(graph,opts);
                var text=OnnxTensor.createTensor(env,ids);var attn=OnnxTensor.createTensor(env,mask);
                var visual=OnnxTensor.createTensor(env,FloatBuffer.wrap(pixels(photo)),new long[]{1,3,224,224})){
                Map<String,OnnxTensor> in=new HashMap<>();
                in.put("input_ids",text);in.put("pixel_values",visual);
                if(session.getInputNames().contains("attention_mask"))in.put("attention_mask",attn);
                try(var results=session.run(in)){
                    float[][] t=(float[][])results.get("text_embeds").get().getValue();
                    float[] im=((float[][])results.get("image_embeds").get().getValue())[0];
                    List<double[]> ranking=new ArrayList<>();
                    for(int i=0;i<docs.length();i++){
                        double score=cosine(t[0],t[i+1]);
                        if(photo!=null)score=.8*score+.2*cosine(im,t[i+1]);
                        ranking.add(new double[]{i,score});
                    }
                    ranking.sort((a,b)->Double.compare(b[1],a[1]));
                    JSONArray guides=new JSONArray(),labels=new JSONArray();
                    for(int i=0;i<Math.min(4,ranking.size());i++)guides.put(new JSONArray().put((int)ranking.get(i)[0]).put(ranking.get(i)[1]));
                    if(photo!=null){
                        List<double[]> scored=new ArrayList<>();
                        for(int i=0;i<sceneLabels.length;i++)scored.add(new double[]{i,cosine(im,t[i+docs.length()+1])});
                        scored.sort((a,b)->Double.compare(b[1],a[1]));
                        for(int i=0;i<5;i++)labels.put(new JSONObject().put("name",sceneLabels[(int)scored.get(i)[0]]).put("score",scored.get(i)[1]));
                    }
                    return new JSONObject().put("guides",guides).put("labels",labels);
                }
            }
        }
    }
}

package org.watchtower.alert;

import java.io.*;
import java.net.URL;
import java.security.MessageDigest;
import java.util.zip.*;
import javax.net.ssl.HttpsURLConnection;

final class ScannerModel {
    static final String NAME="vosk-model-small-en-us-0.15";
    static final String HASH="30f26242c4eb449f948e42cb302dd7a686cb29a3423a8367f99ff41780942498";
    static void clear(File f) {
        File[] children=f.listFiles();
        if(children!=null)for(File child:children)clear(child);
        f.delete();
    }
    static synchronized File install(File root) throws Exception {
        File model=new File(root,NAME);
        if(model.isDirectory())return model;
        File stage=new File(root,"scanner-stage"),zip=new File(root,"scanner.zip");
        clear(stage);
        if(!stage.mkdirs())throw new IOException();
        HttpsURLConnection conn=(HttpsURLConnection)new URL("https://alphacephei.com/vosk/models/"+NAME+".zip").openConnection();
        conn.setConnectTimeout(15000);
        conn.setReadTimeout(20000);
        byte[] buf=new byte[32768];
        try {
            MessageDigest hash=MessageDigest.getInstance("SHA-256");
            int n,total=0;
            try(InputStream in=conn.getInputStream();OutputStream out=new FileOutputStream(zip)){
                while((n=in.read(buf))!=-1){
                    if(Thread.currentThread().isInterrupted()||(total+=n)>50000000)throw new IOException();
                    hash.update(buf,0,n);
                    out.write(buf,0,n);
                }
            }
            if(!HASH.equals(String.format(java.util.Locale.ROOT,"%064x",new java.math.BigInteger(1,hash.digest()))))throw new IOException("Model checksum");
            try(ZipInputStream in=new ZipInputStream(new BufferedInputStream(new FileInputStream(zip)))){
                ZipEntry e;
                while((e=in.getNextEntry())!=null){
                    File f=new File(stage,e.getName());
                    if(!f.getCanonicalPath().startsWith(stage.getCanonicalPath()+File.separator))throw new IOException();
                    if(e.isDirectory())continue;
                    f.getParentFile().mkdirs();
                    try(OutputStream out=new FileOutputStream(f)){
                        while((n=in.read(buf))!=-1){
                            if(Thread.currentThread().isInterrupted()||(total+=n)>200000000)throw new IOException();
                            out.write(buf,0,n);
                        }
                    }
                }
            }
            if(!new File(stage,NAME).renameTo(model))throw new IOException();
            return model;
        } finally {conn.disconnect();zip.delete();clear(stage);}
    }
}

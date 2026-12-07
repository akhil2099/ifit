package com.akhil.ifit;
import android.content.ContentValues; import android.content.Context; import android.net.Uri; import android.os.Build; import android.provider.MediaStore;
import java.io.*;
/** Keeps a second copy of the app state outside WebView storage: a private file (restores on an empty launch)
 *  and a throttled copy in Downloads/ifit-auto-backup.json that survives an uninstall. */
final class Mirror {
  static final String NAME="ifit-auto-backup.json"; static long lastPub=0; static String lastPubJson="";
  static synchronized void save(Context c,String j){
    if(j==null||j.length()<20) return;
    try{ File f=new File(c.getFilesDir(),"state.json"), t=new File(c.getFilesDir(),"state.tmp"), pv=new File(c.getFilesDir(),"state.prev");
      try(FileOutputStream o=new FileOutputStream(t)){ o.write(j.getBytes("UTF-8")); o.getFD().sync(); }
      long now=System.currentTimeMillis(); if(f.exists()&&now-pv.lastModified()>6*3600*1000L){ pv.delete(); f.renameTo(pv); }
      if(!t.renameTo(f)){ f.delete(); t.renameTo(f); } }catch(Exception e){}
    long now=System.currentTimeMillis();
    if(now-lastPub>10*60*1000L&&!j.equals(lastPubJson)){ lastPub=now; lastPubJson=j; final String q=j; new Thread(()->publish(c,q)).start(); }
  }
  static String read(Context c){ for(String n:new String[]{"state.json","state.prev"}){ try{ File f=new File(c.getFilesDir(),n); if(!f.exists()) continue; try(FileInputStream i=new FileInputStream(f)){ ByteArrayOutputStream b=new ByteArrayOutputStream(); byte[] x=new byte[8192]; int k; while((k=i.read(x))>0) b.write(x,0,k); String t=b.toString("UTF-8"); if(t.length()>20) return t; } }catch(Exception e){} } return ""; }
  static synchronized void publish(Context c,String j){
    try{
      if(Build.VERSION.SDK_INT>=29){
        android.content.ContentResolver r=c.getContentResolver(); Uri col=MediaStore.Downloads.EXTERNAL_CONTENT_URI; Uri ex=null;
        try(android.database.Cursor q=r.query(col,new String[]{MediaStore.MediaColumns._ID},MediaStore.MediaColumns.DISPLAY_NAME+"=?",new String[]{NAME},null)){ if(q!=null&&q.moveToFirst()) ex=android.content.ContentUris.withAppendedId(col,q.getLong(0)); }
        if(ex==null){ ContentValues v=new ContentValues(); v.put(MediaStore.MediaColumns.DISPLAY_NAME,NAME); v.put(MediaStore.MediaColumns.MIME_TYPE,"application/json"); v.put(MediaStore.MediaColumns.RELATIVE_PATH,"Download/"); ex=r.insert(col,v); }
        if(ex!=null) try(OutputStream o=r.openOutputStream(ex,"wt")){ o.write(j.getBytes("UTF-8")); }
      }
    }catch(Exception e){}
  }
}

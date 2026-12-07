package com.akhil.ifit;
import android.app.Activity; import android.content.Intent; import android.content.pm.PackageInfo; import android.net.Uri; import android.os.Build;
import org.json.JSONArray; import org.json.JSONObject;
import java.io.*; import java.net.HttpURLConnection; import java.net.URL; 

/** Update check against the project's public GitHub releases. The app only reads release information; the APK itself is
 *  downloaded and installed by the browser and Android, never by this app. Nothing about the user is sent. */
final class Updater {
  static final String API="https://api.github.com/repos/akhil2099/ifit/releases/latest";
  interface Out { void js(String code); }

  static String get(String u,int max) throws IOException {
    HttpURLConnection c=open(u); try{ if(c.getResponseCode()!=200) throw new IOException("HTTP "+c.getResponseCode());
      ByteArrayOutputStream b=new ByteArrayOutputStream(); try(InputStream in=c.getInputStream()){ byte[] x=new byte[8192]; int n; while((n=in.read(x))>0&&b.size()<max) b.write(x,0,n); } return b.toString("UTF-8"); } finally{ c.disconnect(); } }
  static HttpURLConnection open(String u) throws IOException {
    HttpURLConnection c=(HttpURLConnection)new URL(u).openConnection(); c.setConnectTimeout(10000); c.setReadTimeout(20000); c.setInstanceFollowRedirects(true);
    c.setRequestProperty("User-Agent","iFit-Android"); c.setRequestProperty("Accept","application/vnd.github+json"); return c; }
  static String q(String s){ return JSONObject.quote(s==null?"":s); }
  static long code(Activity a){ try{ PackageInfo p=a.getPackageManager().getPackageInfo(a.getPackageName(),0); return Build.VERSION.SDK_INT>=28?p.getLongVersionCode():p.versionCode; }catch(Exception e){ return 0; } }
  static String name(Activity a){ try{ return a.getPackageManager().getPackageInfo(a.getPackageName(),0).versionName; }catch(Exception e){ return ""; } }

  /** Looks up the latest release and reports {current,latest,notes,url,size,sha,date} or {err} to window.onUpdate. */
  static void check(Activity a,Out o){ new Thread(()->{ JSONObject r=new JSONObject(); try{
      r.put("current",name(a));
      JSONObject j=new JSONObject(get(API,400000)); String tag=j.optString("tag_name","").replaceFirst("^v","");
      r.put("latest",tag); r.put("notes",j.optString("body","")); r.put("date",j.optString("published_at",""));
      JSONArray as=j.optJSONArray("assets"); String abi=Build.SUPPORTED_ABIS.length>0?Build.SUPPORTED_ABIS[0]:"", best=null, sums=null; long size=0; String uni=null; long usize=0;
      for(int i=0;as!=null&&i<as.length();i++){ JSONObject x=as.getJSONObject(i); String n=x.optString("name"), u=x.optString("browser_download_url");
        if(n.equals("SHA256SUMS")) sums=u; else if(n.endsWith(".apk")){ if(n.contains(abi)){ best=u; size=x.optLong("size"); r.put("file",n); } else if(n.contains("universal")){ uni=u; usize=x.optLong("size"); if(!r.has("file")) r.put("ufile",n); } } }
      if(best==null&&uni!=null){ best=uni; size=usize; r.put("file",r.optString("ufile")); }
      if(best==null) throw new IOException("No APK in the latest release");
      r.put("url",best); r.put("size",size);
      if(sums!=null){ String fn=r.optString("file"); for(String line:get(sums,20000).split("\n")){ String[] p=line.trim().split("\\s+"); if(p.length==2&&p[1].replace("*","").equals(fn)) r.put("sha",p[0].toLowerCase()); } }
      r.put("newer",newer(tag,name(a)));
    }catch(Exception e){ try{ r.put("err",e.getMessage()==null?"Could not check for updates":e.getMessage()); }catch(Exception ignored){} }
    o.js("window.onUpdate&&window.onUpdate("+r+")"); }).start(); }

  static boolean newer(String a,String b){ String[] x=a.split("[.\\-]"), y=b.split("[.\\-]"); for(int i=0;i<Math.max(x.length,y.length);i++){ int p=i<x.length?num(x[i]):0, q=i<y.length?num(y[i]):0; if(p!=q) return p>q; } return false; }
  static int num(String s){ try{ return Integer.parseInt(s.replaceAll("\\D","")); }catch(Exception e){ return 0; } }

  /** Opens the release APK in the browser; the browser's download and Android's own installer take it from there. */
  static void open(Activity a,String url){ if(url==null||!url.startsWith("https://github.com/akhil2099/ifit/")) return;
    try{ a.startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(url))); }catch(Exception e){} }
}

package com.akhil.ifit;
import android.app.Activity; import android.content.Intent; import android.content.pm.PackageInfo; import android.content.pm.PackageManager; import android.net.Uri; import android.os.Build;
import org.json.JSONArray; import org.json.JSONObject;
import java.io.*; import java.net.HttpURLConnection; import java.net.URL; import java.security.MessageDigest;

/** Self-update from the project's GitHub releases. The new APK must carry the same signing certificate and a higher
 *  versionCode, so Android installs it as an in-place update: app data (WebView storage, files) is kept untouched.
 *  Only public release metadata is fetched; nothing about the user is sent. */
final class Updater {
  static final String API="https://api.github.com/repos/akhil2099/ifit/releases/latest";
  interface Out { void js(String code); }
  static volatile boolean busy=false, cancel=false;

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

  static File apk(Activity a){ File d=new File(a.getCacheDir(),"updates"); d.mkdirs(); return new File(d,"ifit-update.apk"); }

  /** Downloads the APK with progress (window.onUpdProgress(done,total)), checks SHA-256, signer and version, then
   *  calls window.onUpdReady(true) or window.onUpdReady(false,"reason"). */
  static void download(Activity a,String url,String sha,Out o){ if(busy) return; busy=true; cancel=false; new Thread(()->{
    File f=apk(a), t=new File(f.getPath()+".part"); String err=null;
    try{
      HttpURLConnection c=open(url); c.setRequestProperty("Accept","application/octet-stream"); int rc=c.getResponseCode(); if(rc!=200) throw new IOException("Download failed (HTTP "+rc+")");
      long total=c.getContentLengthLong(), done=0, last=0; MessageDigest md=MessageDigest.getInstance("SHA-256");
      try(InputStream in=c.getInputStream(); OutputStream out=new FileOutputStream(t)){ byte[] b=new byte[65536]; int n;
        while((n=in.read(b))>0){ if(cancel) throw new IOException("cancelled"); out.write(b,0,n); md.update(b,0,n); done+=n; long now=System.currentTimeMillis(); if(now-last>120){ last=now; o.js("window.onUpdProgress&&window.onUpdProgress("+done+","+total+")"); } } }
      c.disconnect(); o.js("window.onUpdProgress&&window.onUpdProgress("+done+","+total+",true)");
      StringBuilder h=new StringBuilder(); for(byte x:md.digest()) h.append(String.format("%02x",x));
      if(sha!=null&&!sha.isEmpty()&&!sha.equalsIgnoreCase(h.toString())) throw new IOException("The download was damaged (checksum mismatch). Please try again.");
      if(f.exists()) f.delete(); if(!t.renameTo(f)) throw new IOException("Could not save the update");
      verify(a,f);
    }catch(Exception e){ err=e.getMessage(); t.delete(); if("cancelled".equals(err)) f.delete(); }
    busy=false; o.js(err==null?"window.onUpdReady&&window.onUpdReady(true)":"window.onUpdReady&&window.onUpdReady(false,"+q(err)+")"); }).start(); }

  /** Same package, same signing key, higher version: exactly what Android needs to keep the data on update. */
  static void verify(Activity a,File f) throws IOException {
    PackageManager pm=a.getPackageManager(); int fl=Build.VERSION.SDK_INT>=28?PackageManager.GET_SIGNING_CERTIFICATES:PackageManager.GET_SIGNATURES;
    PackageInfo n=pm.getPackageArchiveInfo(f.getPath(),fl); if(n==null){ f.delete(); throw new IOException("The downloaded file is not a valid app"); }
    if(!a.getPackageName().equals(n.packageName)){ f.delete(); throw new IOException("Wrong app in the download"); }
    long nc=Build.VERSION.SDK_INT>=28?n.getLongVersionCode():n.versionCode; if(nc<=code(a)){ f.delete(); throw new IOException("You already have this version or newer"); }
    try{ PackageInfo cur=pm.getPackageInfo(a.getPackageName(),fl); if(!sameSigner(cur,n)){ f.delete(); throw new IOException("The update is not signed with the same key, so it was not installed. Your data is safe."); } }
    catch(PackageManager.NameNotFoundException e){ throw new IOException("Could not read the installed app"); } }
  @SuppressWarnings("deprecation")
  static boolean sameSigner(PackageInfo a,PackageInfo b){
    android.content.pm.Signature[] x,y;
    if(Build.VERSION.SDK_INT>=28){ if(a.signingInfo==null||b.signingInfo==null) return false; x=a.signingInfo.getApkContentsSigners(); y=b.signingInfo.getApkContentsSigners(); }
    else { x=a.signatures; y=b.signatures; }
    if(x==null||y==null||x.length==0||x.length!=y.length) return false;
    java.util.Set<String> s=new java.util.HashSet<>(); for(android.content.pm.Signature g:x) s.add(g.toCharsString()); for(android.content.pm.Signature g:y) if(!s.contains(g.toCharsString())) return false; return true; }

  static boolean canInstall(Activity a){ return Build.VERSION.SDK_INT<26||a.getPackageManager().canRequestPackageInstalls(); }
  static void askInstallPermission(Activity a){ if(Build.VERSION.SDK_INT>=26) a.startActivity(new Intent(android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,Uri.parse("package:"+a.getPackageName()))); }
  /** Opens the system installer for the verified APK. Returns false if there is nothing ready to install. */
  static boolean install(Activity a){
    File f=apk(a); if(!f.exists()) return false;
    try{ verify(a,f); }catch(IOException e){ return false; }
    Uri u=androidx.core.content.FileProvider.getUriForFile(a,a.getPackageName()+".files",f);
    Intent i=new Intent(Intent.ACTION_VIEW).setDataAndType(u,"application/vnd.android.package-archive").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_ACTIVITY_NEW_TASK);
    a.startActivity(i); return true; }
  static boolean ready(Activity a){ File f=apk(a); if(!f.exists()) return false; try{ verify(a,f); return true; }catch(IOException e){ return false; } }
  static void clean(Activity a){ File d=new File(a.getCacheDir(),"updates"); File[] fs=d.listFiles(); if(fs!=null) for(File f:fs) f.delete(); }
}

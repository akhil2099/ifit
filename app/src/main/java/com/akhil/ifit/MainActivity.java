package com.akhil.ifit;
import android.app.Activity; import android.content.Intent; import android.os.Bundle; import android.webkit.*; import android.view.View;
public class MainActivity extends Activity {
  void paint(int bg,boolean light){ w.setBackgroundColor(bg); getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(bg)); getWindow().setStatusBarColor(bg); getWindow().setNavigationBarColor(bg);
    if(android.os.Build.VERSION.SDK_INT>=23){ int f=getWindow().getDecorView().getSystemUiVisibility(); f=light?(f|View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR):(f&~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR); if(android.os.Build.VERSION.SDK_INT>=26) f=light?(f|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR):(f&~View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR); getWindow().getDecorView().setSystemUiVisibility(f); } }
  public class Bridge { @JavascriptInterface public String appVersion(){ return Updater.name(MainActivity.this); } @JavascriptInterface public void checkUpdate(){ Updater.check(MainActivity.this,MainActivity.this::js); } @JavascriptInterface public void downloadUpdate(String url,String sha){ Updater.download(MainActivity.this,url,sha,MainActivity.this::js); } @JavascriptInterface public void cancelUpdate(){ Updater.cancel=true; } @JavascriptInterface public boolean updateReady(){ return Updater.ready(MainActivity.this); } @JavascriptInterface public boolean canInstall(){ return Updater.canInstall(MainActivity.this); } @JavascriptInterface public void allowInstalls(){ runOnUiThread(()->{ try{ Updater.askInstallPermission(MainActivity.this); }catch(Exception e){} }); } @JavascriptInterface public boolean installUpdate(String state){ if(state!=null&&state.length()>20){ Mirror.save(MainActivity.this,state); Mirror.publish(MainActivity.this,state); } final boolean[] ok={false}; try{ ok[0]=Updater.install(MainActivity.this); }catch(Exception e){} return ok[0]; } @JavascriptInterface public void mirror(String j){ Mirror.save(MainActivity.this,j); } @JavascriptInterface public String readMirror(){ return Mirror.read(MainActivity.this); } @JavascriptInterface public void setWidget(String j){ WaterWidget.store(MainActivity.this,j); } @JavascriptInterface public String takePending(){ return WaterWidget.take(MainActivity.this); } @JavascriptInterface public void scanLive(){ runOnUiThread(()->startActivityForResult(new Intent(MainActivity.this,BarcodeActivity.class),32)); } @JavascriptInterface public void saveBackup(String json){ pendBackup=json; final String n="ifit-backup-"+new java.text.SimpleDateFormat("yyyy-MM-dd",java.util.Locale.US).format(new java.util.Date())+".json"; runOnUiThread(()->{ try{ startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("application/json").putExtra(Intent.EXTRA_TITLE,n),33); }catch(Exception e){ js("window.onBackup&&window.onBackup(false)"); } }); } @JavascriptInterface public void pickBackup(){ runOnUiThread(()->{ try{ startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"),34); }catch(Exception e){ js("window.onRestore&&window.onRestore('')"); } }); } @JavascriptInterface public void lookup(final String code){ if(code==null||!code.matches("\\d{8,14}")){ lookupDone(String.valueOf(code),null); return; } new Thread(()->{ String out=null; try{ java.net.HttpURLConnection c=(java.net.HttpURLConnection)new java.net.URL("https://world.openfoodfacts.org/api/v2/product/"+code+".json?fields=product_name,brands,nutriments,serving_quantity,product_quantity").openConnection(); c.setConnectTimeout(8000); c.setReadTimeout(8000); c.setRequestProperty("User-Agent","iFit-Android/1.2"); int rc=c.getResponseCode(); if(rc==404) out="{\"status\":0}"; else if(rc==200){ java.io.ByteArrayOutputStream b=new java.io.ByteArrayOutputStream(); try(java.io.InputStream in=c.getInputStream()){ byte[] buf=new byte[8192]; int n; while((n=in.read(buf))>0&&b.size()<200000) b.write(buf,0,n); } out=b.toString("UTF-8"); } c.disconnect(); }catch(Exception e){ out=null; } lookupDone(code,out); }).start(); } @JavascriptInterface public void setTheme(String hex,boolean light){ final int c=android.graphics.Color.parseColor(hex); getSharedPreferences("ui",0).edit().putInt("bg",c).putBoolean("light",light).apply(); runOnUiThread(()->paint(c,light)); } @JavascriptInterface public void setReminders(String j){ Notifier.apply(MainActivity.this,j); } @JavascriptInterface public void askPermission(){ runOnUiThread(()->{ if(android.os.Build.VERSION.SDK_INT>=33 && checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=android.content.pm.PackageManager.PERMISSION_GRANTED) requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},7); }); } @JavascriptInterface public boolean allowed(){ return android.os.Build.VERSION.SDK_INT<33 || checkSelfPermission("android.permission.POST_NOTIFICATIONS")==android.content.pm.PackageManager.PERMISSION_GRANTED; } @JavascriptInterface public boolean canScan(){ return true; } @JavascriptInterface public void scan(String slot,String src){ runOnUiThread(()->startScan(slot,src)); } @JavascriptInterface public void test(){ Notifier.channel(MainActivity.this); new Thread(()->{ try{ Thread.sleep(300);}catch(Exception e){} Intent i=new Intent(MainActivity.this,ReminderReceiver.class).putExtra("id",99).putExtra("t","i fit reminder").putExtra("x","Notifications are working."); sendBroadcast(i); }).start(); } }
  WebView w; String pendBackup="", camSlot="front";
  void js(String code){ runOnUiThread(()->w.evaluateJavascript(code,null)); }
  java.io.File pendFile;
  void lookupDone(String code,String json){ final String j=org.json.JSONObject.quote(json==null?"":json), c=org.json.JSONObject.quote(code); runOnUiThread(()->w.evaluateJavascript("window.onLookup&&window.onLookup("+c+","+j+")",null)); }
  void sendScan(String json){ runOnUiThread(()->w.evaluateJavascript("window.onScan&&window.onScan("+json+")",null)); }
  void scanErr(String slot,String m){ try{ org.json.JSONObject o=new org.json.JSONObject(); o.put("slot",slot); o.put("err",m); sendScan(o.toString()); }catch(Exception e){} }
  void startScan(String slot,String src){
    if("camera".equals(src)&&android.os.Build.VERSION.SDK_INT>=23&&checkSelfPermission("android.permission.CAMERA")!=android.content.pm.PackageManager.PERMISSION_GRANTED){ camSlot=slot; requestPermissions(new String[]{"android.permission.CAMERA"},8); return; }
    try{
      android.content.SharedPreferences.Editor ed=getSharedPreferences("ui",0).edit().putString("pslot",slot); Intent i; pendFile=null;
      if("camera".equals(src)){
        java.io.File dir=new java.io.File(getCacheDir(),"scans"); dir.mkdirs(); pendFile=java.io.File.createTempFile("scan",".jpg",dir);
        android.net.Uri u=androidx.core.content.FileProvider.getUriForFile(this,getPackageName()+".files",pendFile);
        i=new Intent(android.provider.MediaStore.ACTION_IMAGE_CAPTURE).putExtra(android.provider.MediaStore.EXTRA_OUTPUT,u).addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION|Intent.FLAG_GRANT_READ_URI_PERMISSION);
        i.setClipData(android.content.ClipData.newRawUri("",u));
      } else { i=new Intent(Intent.ACTION_GET_CONTENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE); }
      ed.putString("pfile",pendFile==null?"":pendFile.getPath()).apply();
      startActivityForResult(i,31);
    }catch(Exception e){ scanErr(slot,"No camera or gallery app available"); }
  }
  @Override public void onRequestPermissionsResult(int rc,String[] p,int[] r){
    super.onRequestPermissionsResult(rc,p,r);
    if(rc==8){ if(r.length>0&&r[0]==android.content.pm.PackageManager.PERMISSION_GRANTED) startScan(camSlot,"camera"); else scanErr(camSlot,"Allow the camera permission to take photos here, or use Gallery"); }
  }
  @Override protected void onActivityResult(int rc,int res,Intent d){
    super.onActivityResult(rc,res,d);
    if(rc==32){ try{ org.json.JSONObject o=new org.json.JSONObject(); o.put("slot","bar"); String code=d==null?null:d.getStringExtra("code"); if(res==RESULT_OK&&code!=null){ o.put("barcodes",new org.json.JSONArray().put(code)); o.put("lines",new org.json.JSONArray()); } else if(d!=null&&d.getStringExtra("err")!=null) o.put("err",d.getStringExtra("err")); else o.put("cancel",true); sendScan(o.toString()); }catch(Exception e){} return; }
    if(rc==33){ boolean ok=false; if(res==RESULT_OK&&d!=null&&d.getData()!=null){ try(java.io.OutputStream os=getContentResolver().openOutputStream(d.getData(),"wt")){ os.write(pendBackup.getBytes("UTF-8")); ok=true; }catch(Exception e){} js("window.onBackup&&window.onBackup("+ok+")"); } pendBackup=""; return; }
    if(rc==34){ if(res==RESULT_OK&&d!=null&&d.getData()!=null){ String t=""; try(java.io.InputStream in=getContentResolver().openInputStream(d.getData())){ java.io.ByteArrayOutputStream b=new java.io.ByteArrayOutputStream(); byte[] buf=new byte[8192]; int n; while((n=in.read(buf))>0&&b.size()<20000000) b.write(buf,0,n); t=b.toString("UTF-8"); }catch(Exception e){} final String q=org.json.JSONObject.quote(t); js("window.onRestore&&window.onRestore("+q+")"); } return; }
    if(rc!=31) return;
    android.content.SharedPreferences u=getSharedPreferences("ui",0); final String slot=u.getString("pslot","front"); String pf=u.getString("pfile","");
    final java.io.File f=pf.isEmpty()?null:new java.io.File(pf);
    if(res!=RESULT_OK){ if(f!=null) f.delete(); try{ org.json.JSONObject o=new org.json.JSONObject(); o.put("slot",slot); o.put("cancel",true); sendScan(o.toString()); }catch(Exception e){} return; }
    android.net.Uri uri=(d!=null&&d.getData()!=null)?d.getData():(f!=null?android.net.Uri.fromFile(f):null);
    if(uri==null){ scanErr(slot,"No image received"); return; }
    PacketScanner.scan(this,uri,slot,json->{ if(f!=null) f.delete(); sendScan(json); });
  }
  @Override protected void onCreate(Bundle b){
    super.onCreate(b);
    w=new WebView(this); setContentView(w);
    WebSettings s=w.getSettings(); s.setJavaScriptEnabled(true); s.setDomStorageEnabled(true); s.setAllowFileAccess(true); s.setAllowFileAccessFromFileURLs(false); s.setAllowUniversalAccessFromFileURLs(false); s.setAllowContentAccess(false); s.setGeolocationEnabled(false);
    w.setBackgroundColor(0xFF14110F); w.setOverScrollMode(View.OVER_SCROLL_NEVER); w.setVerticalScrollBarEnabled(false); s.setTextZoom(100); s.setSupportZoom(false); w.setWebViewClient(new WebViewClient(){ @Override public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r){ return !"file".equals(r.getUrl().getScheme()); } });
    w.setWebChromeClient(new WebChromeClient()); w.addJavascriptInterface(new Bridge(),"Native");
    { android.content.SharedPreferences u=getSharedPreferences("ui",0); paint(u.getInt("bg",0xFF14110F),u.getBoolean("light",false)); }
    w.loadUrl("file:///android_asset/index.html");
    // a finished update leaves its APK behind: remove it once the new version is running
    { android.content.SharedPreferences u=getSharedPreferences("ui",0); String v=Updater.name(this); if(!v.equals(u.getString("ver",""))){ Updater.clean(this); u.edit().putString("ver",v).apply(); } }
  }
  @Override protected void onResume(){ super.onResume(); if(w!=null) w.evaluateJavascript("window.onAppResume&&window.onAppResume()",null); }
  @Override public void onBackPressed(){ if(w.canGoBack()) w.goBack(); else super.onBackPressed(); }
}

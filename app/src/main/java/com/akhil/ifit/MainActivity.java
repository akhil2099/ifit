package com.akhil.ifit;
import android.app.Activity; import android.content.Intent; import android.os.Bundle; import android.webkit.*; import android.view.View;
public class MainActivity extends Activity {
  void paint(int bg,boolean light){ w.setBackgroundColor(bg); getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(bg)); getWindow().setStatusBarColor(bg); getWindow().setNavigationBarColor(bg);
    if(android.os.Build.VERSION.SDK_INT>=23){ int f=getWindow().getDecorView().getSystemUiVisibility(); f=light?(f|View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR):(f&~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR); if(android.os.Build.VERSION.SDK_INT>=26) f=light?(f|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR):(f&~View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR); getWindow().getDecorView().setSystemUiVisibility(f); } }
  public class Bridge { @JavascriptInterface public void lookup(final String code){ if(code==null||!code.matches("\\d{8,14}")){ lookupDone(String.valueOf(code),null); return; } new Thread(()->{ String out=null; try{ java.net.HttpURLConnection c=(java.net.HttpURLConnection)new java.net.URL("https://world.openfoodfacts.org/api/v2/product/"+code+".json?fields=product_name,brands,nutriments,serving_quantity").openConnection(); c.setConnectTimeout(8000); c.setReadTimeout(8000); c.setRequestProperty("User-Agent","iFit-Android/1.2"); if(c.getResponseCode()==200){ java.io.ByteArrayOutputStream b=new java.io.ByteArrayOutputStream(); try(java.io.InputStream in=c.getInputStream()){ byte[] buf=new byte[8192]; int n; while((n=in.read(buf))>0&&b.size()<200000) b.write(buf,0,n); } out=b.toString("UTF-8"); } c.disconnect(); }catch(Exception e){ out=null; } lookupDone(code,out); }).start(); } @JavascriptInterface public void setTheme(String hex,boolean light){ final int c=android.graphics.Color.parseColor(hex); getSharedPreferences("ui",0).edit().putInt("bg",c).putBoolean("light",light).apply(); runOnUiThread(()->paint(c,light)); } @JavascriptInterface public void setReminders(String j){ Notifier.apply(MainActivity.this,j); } @JavascriptInterface public void askPermission(){ runOnUiThread(()->{ if(android.os.Build.VERSION.SDK_INT>=33 && checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=android.content.pm.PackageManager.PERMISSION_GRANTED) requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},7); }); } @JavascriptInterface public boolean allowed(){ return android.os.Build.VERSION.SDK_INT<33 || checkSelfPermission("android.permission.POST_NOTIFICATIONS")==android.content.pm.PackageManager.PERMISSION_GRANTED; } @JavascriptInterface public boolean canScan(){ return true; } @JavascriptInterface public void scan(String slot,String src){ runOnUiThread(()->startScan(slot,src)); } @JavascriptInterface public void test(){ Notifier.channel(MainActivity.this); new Thread(()->{ try{ Thread.sleep(300);}catch(Exception e){} Intent i=new Intent(MainActivity.this,ReminderReceiver.class).putExtra("id",99).putExtra("t","i fit reminder").putExtra("x","Notifications are working."); sendBroadcast(i); }).start(); } }
  WebView w;
  java.io.File pendFile;
  void lookupDone(String code,String json){ final String j=org.json.JSONObject.quote(json==null?"":json), c=org.json.JSONObject.quote(code); runOnUiThread(()->w.evaluateJavascript("window.onLookup&&window.onLookup("+c+","+j+")",null)); }
  void sendScan(String json){ runOnUiThread(()->w.evaluateJavascript("window.onScan&&window.onScan("+json+")",null)); }
  void scanErr(String slot,String m){ try{ org.json.JSONObject o=new org.json.JSONObject(); o.put("slot",slot); o.put("err",m); sendScan(o.toString()); }catch(Exception e){} }
  void startScan(String slot,String src){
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
  @Override protected void onActivityResult(int rc,int res,Intent d){
    super.onActivityResult(rc,res,d); if(rc!=31) return;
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
  }
  @Override public void onBackPressed(){ if(w.canGoBack()) w.goBack(); else super.onBackPressed(); }
}

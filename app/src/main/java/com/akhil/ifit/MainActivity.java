package com.akhil.ifit;
import android.app.Activity; import android.content.Intent; import android.os.Bundle; import android.webkit.*; import android.view.View;
public class MainActivity extends Activity {
  void paint(int bg,boolean light){ w.setBackgroundColor(bg); getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(bg)); getWindow().setStatusBarColor(bg); getWindow().setNavigationBarColor(bg);
    if(android.os.Build.VERSION.SDK_INT>=23){ int f=getWindow().getDecorView().getSystemUiVisibility(); f=light?(f|View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR):(f&~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR); if(android.os.Build.VERSION.SDK_INT>=26) f=light?(f|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR):(f&~View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR); getWindow().getDecorView().setSystemUiVisibility(f); } }
  public class Bridge { @JavascriptInterface public void setTheme(String hex,boolean light){ final int c=android.graphics.Color.parseColor(hex); getSharedPreferences("ui",0).edit().putInt("bg",c).putBoolean("light",light).apply(); runOnUiThread(()->paint(c,light)); } @JavascriptInterface public void setReminders(String j){ Notifier.apply(MainActivity.this,j); } @JavascriptInterface public void askPermission(){ runOnUiThread(()->{ if(android.os.Build.VERSION.SDK_INT>=33 && checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=android.content.pm.PackageManager.PERMISSION_GRANTED) requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},7); }); } @JavascriptInterface public boolean allowed(){ return android.os.Build.VERSION.SDK_INT<33 || checkSelfPermission("android.permission.POST_NOTIFICATIONS")==android.content.pm.PackageManager.PERMISSION_GRANTED; } @JavascriptInterface public void test(){ Notifier.channel(MainActivity.this); new Thread(()->{ try{ Thread.sleep(300);}catch(Exception e){} Intent i=new Intent(MainActivity.this,ReminderReceiver.class).putExtra("id",99).putExtra("t","i fit reminder").putExtra("x","Notifications are working."); sendBroadcast(i); }).start(); } }
  WebView w;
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

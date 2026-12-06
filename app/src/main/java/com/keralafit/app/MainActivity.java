package com.keralafit.app;
import android.app.Activity; import android.os.Bundle; import android.webkit.*; import android.view.View;
public class MainActivity extends Activity {
  WebView w;
  @Override protected void onCreate(Bundle b){
    super.onCreate(b);
    w=new WebView(this); setContentView(w);
    WebSettings s=w.getSettings(); s.setJavaScriptEnabled(true); s.setDomStorageEnabled(true); s.setAllowFileAccess(true);
    w.setBackgroundColor(0xFF14110F); w.setOverScrollMode(View.OVER_SCROLL_NEVER); w.setVerticalScrollBarEnabled(false); s.setTextZoom(100); s.setSupportZoom(false); w.setWebViewClient(new WebViewClient());
    w.setWebChromeClient(new WebChromeClient());
    w.loadUrl("file:///android_asset/index.html");
  }
  @Override public void onBackPressed(){ if(w.canGoBack()) w.goBack(); else super.onBackPressed(); }
}

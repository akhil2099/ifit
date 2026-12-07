package com.akhil.ifit;
import android.Manifest; import android.content.Intent; import android.content.pm.PackageManager; import android.graphics.Canvas; import android.graphics.Paint; import android.graphics.PorterDuff; import android.graphics.PorterDuffXfermode; import android.graphics.RectF; import android.os.Bundle; import android.view.Gravity; import android.view.View; import android.view.ViewGroup; import android.widget.FrameLayout; import android.widget.TextView;
import androidx.activity.ComponentActivity; import androidx.camera.core.Camera; import androidx.camera.core.CameraSelector; import androidx.camera.core.ImageAnalysis; import androidx.camera.core.ImageProxy; import androidx.camera.core.Preview; import androidx.camera.lifecycle.ProcessCameraProvider; import androidx.camera.view.PreviewView; import androidx.core.content.ContextCompat;
import com.google.common.util.concurrent.ListenableFuture;
import com.google.mlkit.vision.barcode.BarcodeScanner; import com.google.mlkit.vision.barcode.BarcodeScannerOptions; import com.google.mlkit.vision.barcode.BarcodeScanning; import com.google.mlkit.vision.barcode.common.Barcode; import com.google.mlkit.vision.common.InputImage;
import java.util.concurrent.ExecutorService; import java.util.concurrent.Executors;

/** Live camera barcode scanner: returns the first EAN/UPC code it sees. Frames are analysed on the device and never stored. */
public class BarcodeActivity extends ComponentActivity {
  private PreviewView pv; private BarcodeScanner sc; private Camera cam; private volatile boolean done; private boolean torch;
  private final ExecutorService ex = Executors.newSingleThreadExecutor();

  private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }

  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    getWindow().setStatusBarColor(0xFF000000); getWindow().setNavigationBarColor(0xFF000000);
    FrameLayout root = new FrameLayout(this); root.setBackgroundColor(0xFF000000);
    pv = new PreviewView(this); pv.setImplementationMode(PreviewView.ImplementationMode.COMPATIBLE); root.addView(pv, new FrameLayout.LayoutParams(-1, -1));
    root.addView(new Frame(this), new FrameLayout.LayoutParams(-1, -1));
    TextView hint = label("Point the camera at the barcode"); FrameLayout.LayoutParams hp = new FrameLayout.LayoutParams(-2, -2, Gravity.TOP | Gravity.CENTER_HORIZONTAL); hp.topMargin = dp(110); root.addView(hint, hp);
    TextView close = label("Close"); close.setOnClickListener(v -> finishWith(null, null)); FrameLayout.LayoutParams cp = new FrameLayout.LayoutParams(-2, -2, Gravity.TOP | Gravity.START); cp.topMargin = dp(44); cp.leftMargin = dp(16); root.addView(close, cp);
    TextView tl = label("Torch"); tl.setOnClickListener(v -> { torch = !torch; if (cam != null) cam.getCameraControl().enableTorch(torch); tl.setAlpha(torch ? 1f : .8f); });
    FrameLayout.LayoutParams tp = new FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL); tp.bottomMargin = dp(60); root.addView(tl, tp);
    setContentView(root);
    sc = BarcodeScanning.getClient(new BarcodeScannerOptions.Builder().setBarcodeFormats(Barcode.FORMAT_EAN_13, Barcode.FORMAT_EAN_8, Barcode.FORMAT_UPC_A, Barcode.FORMAT_UPC_E).build());
    if (checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) start(); else requestPermissions(new String[]{Manifest.permission.CAMERA}, 5);
  }

  private TextView label(String t) {
    TextView v = new TextView(this); v.setText(t); v.setTextColor(0xFFFFFFFF); v.setTextSize(16); v.setPadding(dp(18), dp(10), dp(18), dp(10));
    android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable(); g.setColor(0x99000000); g.setCornerRadius(dp(24)); v.setBackground(g); return v;
  }

  @Override public void onRequestPermissionsResult(int rc, String[] p, int[] r) {
    super.onRequestPermissionsResult(rc, p, r);
    if (rc == 5) { if (r.length > 0 && r[0] == PackageManager.PERMISSION_GRANTED) start(); else finishWith(null, "Allow the camera permission to scan barcodes, or pick a photo from the gallery"); }
  }

  private void start() {
    final ListenableFuture<ProcessCameraProvider> f = ProcessCameraProvider.getInstance(this);
    f.addListener(() -> {
      try {
        ProcessCameraProvider p = f.get();
        Preview pr = new Preview.Builder().build(); pr.setSurfaceProvider(pv.getSurfaceProvider());
        ImageAnalysis ia = new ImageAnalysis.Builder().setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST).build();
        ia.setAnalyzer(ex, this::analyze);
        p.unbindAll(); cam = p.bindToLifecycle(this, CameraSelector.DEFAULT_BACK_CAMERA, pr, ia);
      } catch (Exception e) { finishWith(null, "Camera unavailable"); }
    }, ContextCompat.getMainExecutor(this));
  }

  @androidx.camera.core.ExperimentalGetImage
  private void analyze(ImageProxy ip) {
    android.media.Image im = ip.getImage();
    if (im == null || done) { ip.close(); return; }
    sc.process(InputImage.fromMediaImage(im, ip.getImageInfo().getRotationDegrees()))
      .addOnSuccessListener(list -> { for (Barcode b : list) { String v = b.getRawValue(); if (v != null && !done && v.matches("\\d{8,14}")) { done = true; runOnUiThread(() -> finishWith(v, null)); break; } } })
      .addOnCompleteListener(t -> ip.close());
  }

  private void finishWith(String code, String err) {
    Intent i = new Intent(); if (code != null) i.putExtra("code", code); if (err != null) i.putExtra("err", err);
    setResult(code != null ? RESULT_OK : RESULT_CANCELED, i); finish();
  }

  @Override protected void onDestroy() { super.onDestroy(); try { sc.close(); } catch (Exception ignored) {} ex.shutdown(); }

  /** Dimmed overlay with a clear window and accent corners. */
  private static final class Frame extends View {
    private final Paint dim = new Paint(), clear = new Paint(Paint.ANTI_ALIAS_FLAG), line = new Paint(Paint.ANTI_ALIAS_FLAG);
    Frame(android.content.Context c) { super(c); setLayerType(LAYER_TYPE_HARDWARE, null); dim.setColor(0x88000000); clear.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.CLEAR)); line.setStyle(Paint.Style.STROKE); line.setStrokeWidth(6f); line.setColor(0xFFEBA23B); }
    @Override protected void onDraw(Canvas cv) {
      int w = getWidth(), h = getHeight(); float bw = w * .84f, bh = bw * .55f, l = (w - bw) / 2, t = h * .38f - bh / 2; RectF r = new RectF(l, t, l + bw, t + bh);
      cv.drawRect(0, 0, w, h, dim); cv.drawRoundRect(r, 36, 36, clear); cv.drawRoundRect(r, 36, 36, line);
    }
  }
}

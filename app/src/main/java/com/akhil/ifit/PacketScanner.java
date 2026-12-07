package com.akhil.ifit;
import android.content.Context; import android.graphics.Bitmap; import android.graphics.BitmapFactory; import android.graphics.Matrix; import android.graphics.Rect; import android.media.ExifInterface; import android.net.Uri;
import com.google.mlkit.vision.barcode.BarcodeScanner; import com.google.mlkit.vision.barcode.BarcodeScanning; import com.google.mlkit.vision.barcode.common.Barcode;
import com.google.mlkit.vision.common.InputImage; import com.google.mlkit.vision.text.Text; import com.google.mlkit.vision.text.TextRecognition; import com.google.mlkit.vision.text.TextRecognizer; import com.google.mlkit.vision.text.latin.TextRecognizerOptions;
import org.json.JSONArray; import org.json.JSONObject; import java.io.InputStream;

/** Reads a packet photo fully on the device: text lines (with size and position) and barcodes. */
final class PacketScanner {
  interface Done { void run(String json); }

  static Bitmap load(Context c, Uri u) throws Exception {
    BitmapFactory.Options o = new BitmapFactory.Options(); o.inJustDecodeBounds = true;
    try (InputStream in = c.getContentResolver().openInputStream(u)) { BitmapFactory.decodeStream(in, null, o); }
    int side = Math.max(o.outWidth, o.outHeight), sample = 1; while (side / sample > 3000) sample *= 2;
    o = new BitmapFactory.Options(); o.inSampleSize = sample;
    Bitmap b; try (InputStream in = c.getContentResolver().openInputStream(u)) { b = BitmapFactory.decodeStream(in, null, o); }
    if (b == null) throw new Exception("decode");
    int deg = 0;
    try (InputStream in = c.getContentResolver().openInputStream(u)) {
      int ori = new ExifInterface(in).getAttributeInt(ExifInterface.TAG_ORIENTATION, 1);
      deg = ori == 6 ? 90 : ori == 3 ? 180 : ori == 8 ? 270 : 0;
    } catch (Exception ignored) {}
    if (deg != 0) { Matrix m = new Matrix(); m.postRotate(deg); b = Bitmap.createBitmap(b, 0, 0, b.getWidth(), b.getHeight(), m, true); }
    return b;
  }

  static void scan(Context c, Uri u, String slot, Done done) {
    final JSONObject out = new JSONObject();
    try { out.put("slot", slot); } catch (Exception ignored) {}
    final Bitmap bmp;
    try { bmp = load(c, u); } catch (Throwable e) { fail(out, "Could not open that image", done); return; }
    final InputImage img = InputImage.fromBitmap(bmp, 0);
    final TextRecognizer tr = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);
    final BarcodeScanner bs = BarcodeScanning.getClient();
    tr.process(img).addOnSuccessListener(t -> {
      try {
        JSONArray lines = new JSONArray();
        for (Text.TextBlock bl : t.getTextBlocks()) for (Text.Line l : bl.getLines()) {
          Rect r = l.getBoundingBox(); JSONObject o = new JSONObject();
          o.put("t", l.getText()); o.put("h", r == null ? 0 : r.height()); o.put("y", r == null ? 0 : r.top); o.put("x", r == null ? 0 : r.left); o.put("w", r == null ? 0 : r.width()); lines.put(o);
        }
        out.put("lines", lines);
      } catch (Exception ignored) {}
      bs.process(img).addOnSuccessListener(codes -> {
        try { JSONArray a = new JSONArray(); for (Barcode b : codes) if (b.getRawValue() != null) a.put(b.getRawValue()); out.put("barcodes", a); } catch (Exception ignored) {}
        finish(tr, bs, bmp, out, done);
      }).addOnFailureListener(e -> finish(tr, bs, bmp, out, done));
    }).addOnFailureListener(e -> { tr.close(); bs.close(); bmp.recycle(); fail(out, "Could not read the text", done); });
  }
  private static void finish(TextRecognizer tr, BarcodeScanner bs, Bitmap bmp, JSONObject out, Done done) { tr.close(); bs.close(); bmp.recycle(); done.run(out.toString()); }
  private static void fail(JSONObject out, String msg, Done done) { try { out.put("err", msg); } catch (Exception ignored) {} done.run(out.toString()); }
}

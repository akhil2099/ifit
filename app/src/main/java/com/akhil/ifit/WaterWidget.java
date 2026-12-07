package com.akhil.ifit;
import android.app.PendingIntent; import android.appwidget.AppWidgetManager; import android.appwidget.AppWidgetProvider; import android.content.ComponentName; import android.content.Context; import android.content.Intent; import android.content.SharedPreferences; import android.widget.RemoteViews; import android.graphics.Bitmap; import android.graphics.Canvas; import android.graphics.Paint; import android.graphics.RectF;
import org.json.JSONArray; import org.json.JSONObject; import java.text.SimpleDateFormat; import java.util.Date; import java.util.Locale;

/** Home-screen widget: calories left and water, with a one-tap +250 ml. Taps are queued and applied when the app next opens. */
public class WaterWidget extends AppWidgetProvider {
  static final String ADD = "com.akhil.ifit.ADD_WATER";
  static final int GLASS = 250;

  static String today() { return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date()); }
  static SharedPreferences prefs(Context c) { return c.getSharedPreferences("widget", 0); }

  /** Called from the app with the latest numbers for today. */
  static void store(Context c, String json) {
    try {
      JSONObject o = new JSONObject(json);
      prefs(c).edit().putString("date", o.optString("date")).putInt("goal", o.optInt("goal")).putInt("eaten", o.optInt("eaten")).putInt("water", o.optInt("water")).putInt("wgoal", o.optInt("wgoal", 2500)).apply();
      refresh(c);
    } catch (Exception ignored) {}
  }

  /** Returns the queued widget taps as [{d,ml}] and clears the queue. */
  static String take(Context c) {
    SharedPreferences p = prefs(c); String s = p.getString("pending", "");
    JSONArray a = new JSONArray();
    for (String e : s.split(";")) { int i = e.indexOf(':'); if (i > 0) try { JSONObject o = new JSONObject(); o.put("d", e.substring(0, i)); o.put("ml", Integer.parseInt(e.substring(i + 1))); a.put(o); } catch (Exception ignored) {} }
    p.edit().remove("pending").apply(); refresh(c); return a.toString();
  }

  static final Object LOCK = new Object();

  /** Redraws every widget, sweeping the rings from what was last shown to the new values. */
  static void refresh(final Context c) {
    final Context a = c.getApplicationContext();
    new Thread(new Runnable() { public void run() { animate(a); } }).start();
  }

  static float[] target(Context c) {
    SharedPreferences p = prefs(c); String t = today(); boolean fresh = t.equals(p.getString("date", ""));
    int goal = p.getInt("goal", 0), eaten = fresh ? p.getInt("eaten", 0) : 0, wgoal = p.getInt("wgoal", 2500);
    return new float[] { goal > 0 ? eaten / (float) goal : 0f, wgoal > 0 ? water(c) / (float) wgoal : 0f };
  }

  static int water(Context c) {
    SharedPreferences p = prefs(c); String t = today(); int w = t.equals(p.getString("date", "")) ? p.getInt("water", 0) : 0;
    for (String e : p.getString("pending", "").split(";")) if (e.startsWith(t + ":")) try { w += Integer.parseInt(e.substring(t.length() + 1)); } catch (Exception ignored) {}
    return w;
  }

  static void animate(Context c) {
    synchronized (LOCK) {
      AppWidgetManager m = AppWidgetManager.getInstance(c); int[] ids = m.getAppWidgetIds(new ComponentName(c, WaterWidget.class));
      if (ids.length == 0) return;
      SharedPreferences p = prefs(c); float[] to = target(c); float f0 = p.getFloat("shownK", 0f), w0 = p.getFloat("shownW", 0f);
      boolean change = Math.abs(to[0] - f0) > 0.004f || Math.abs(to[1] - w0) > 0.004f;
      int frames = change ? 14 : 0;
      for (int i = 1; i <= frames; i++) {
        float t = i / (float) frames, e = 1f - (1f - t) * (1f - t) * (1f - t);
        RemoteViews v = views(c, f0 + (to[0] - f0) * e, w0 + (to[1] - w0) * e);
        for (int id : ids) m.updateAppWidget(id, v);
        try { Thread.sleep(32); } catch (Exception ignored) {}
      }
      RemoteViews v = views(c, to[0], to[1]);
      for (int id : ids) m.updateAppWidget(id, v);
      p.edit().putFloat("shownK", to[0]).putFloat("shownW", to[1]).apply();
    }
  }

  /** Progress ring: coloured arc over a dark track. */
  static Bitmap ring(float f, int col) {
    int n = 200, w = 20; Bitmap b = Bitmap.createBitmap(n, n, Bitmap.Config.ARGB_8888); Canvas c = new Canvas(b);
    Paint p = new Paint(Paint.ANTI_ALIAS_FLAG); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(w); p.setStrokeCap(Paint.Cap.ROUND);
    RectF r = new RectF(w, w, n - w, n - w);
    p.setColor(0xFF3A342D); c.drawArc(r, 0, 360, false, p);
    if (f > 0.005f) { p.setColor(f > 1f && col == 0xFFEBA23B ? 0xFFE0674F : col); c.drawArc(r, -90, Math.max(8f, Math.min(1f, f) * 360f), false, p); }
    return b;
  }

  static RemoteViews views(Context c, float fk, float fw) {
    SharedPreferences p = prefs(c); String t = today(); boolean fresh = t.equals(p.getString("date", ""));
    int goal = p.getInt("goal", 0), eaten = fresh ? p.getInt("eaten", 0) : 0, wgoal = p.getInt("wgoal", 2500), water = water(c);
    RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget);
    boolean over = goal > 0 && eaten > goal;
    v.setTextViewText(R.id.kcal, goal > 0 ? String.valueOf(Math.abs(goal - eaten)) : "–");
    v.setTextViewText(R.id.sub, goal <= 0 ? "open i fit" : over ? "kcal over" : "kcal left");
    v.setTextViewText(R.id.water, String.format(Locale.US, "%.2f L", water / 1000f));
    v.setTextViewText(R.id.wsub, String.format(Locale.US, "of %.1f L", wgoal / 1000f));
    v.setImageViewBitmap(R.id.ring, ring(fk, 0xFFEBA23B));
    v.setImageViewBitmap(R.id.wring, ring(fw, 0xFF7FC4E8));
    Intent open = new Intent(c, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
    PendingIntent po = PendingIntent.getActivity(c, 0, open, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    v.setOnClickPendingIntent(R.id.left, po); v.setOnClickPendingIntent(R.id.mid, po);
    Intent add = new Intent(c, WaterWidget.class).setAction(ADD);
    v.setOnClickPendingIntent(R.id.add, PendingIntent.getBroadcast(c, 1, add, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT));
    return v;
  }

  @Override public void onUpdate(final Context c, AppWidgetManager m, int[] ids) { refresh(c); }

  @Override public void onReceive(final Context c, Intent i) {
    super.onReceive(c, i);
    if (ADD.equals(i.getAction())) {
      final PendingResult r = goAsync(); final Context a = c.getApplicationContext();
      new Thread(new Runnable() { public void run() {
        SharedPreferences p = prefs(a); String s = p.getString("pending", "");
        p.edit().putString("pending", (s.isEmpty() ? "" : s + ";") + today() + ":" + GLASS).commit();
        try { animate(a); } finally { r.finish(); }
      } }).start();
    }
  }
}

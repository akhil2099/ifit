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

  static void refresh(Context c) {
    AppWidgetManager m = AppWidgetManager.getInstance(c); int[] ids = m.getAppWidgetIds(new ComponentName(c, WaterWidget.class));
    for (int id : ids) m.updateAppWidget(id, views(c));
  }

  /** Calorie progress ring: amber arc over a dark track; red once over the goal. */
  static Bitmap ring(float f) {
    int n = 300, w = 26; Bitmap b = Bitmap.createBitmap(n, n, Bitmap.Config.ARGB_8888); Canvas c = new Canvas(b);
    Paint p = new Paint(Paint.ANTI_ALIAS_FLAG); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(w); p.setStrokeCap(Paint.Cap.ROUND);
    RectF r = new RectF(w, w, n - w, n - w);
    p.setColor(0xFF332E28); c.drawArc(r, 0, 360, false, p);
    if (f > 0) { p.setColor(f > 1f ? 0xFFE0674F : 0xFFEBA23B); c.drawArc(r, -90, Math.max(6f, Math.min(1f, f) * 360f), false, p); }
    return b;
  }

  static RemoteViews views(Context c) {
    SharedPreferences p = prefs(c); String t = today(); boolean fresh = t.equals(p.getString("date", ""));
    int goal = p.getInt("goal", 0), eaten = fresh ? p.getInt("eaten", 0) : 0, water = fresh ? p.getInt("water", 0) : 0, wgoal = p.getInt("wgoal", 2500);
    for (String e : p.getString("pending", "").split(";")) if (e.startsWith(t + ":")) try { water += Integer.parseInt(e.substring(t.length() + 1)); } catch (Exception ignored) {}
    RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget);
    v.setTextViewText(R.id.kcal, goal > 0 ? String.valueOf(Math.max(0, goal - eaten)) : "–");
    v.setTextViewText(R.id.sub, goal > 0 ? (eaten > goal ? "kcal over" : "kcal left") : "open app");
    if (goal > 0 && eaten > goal) v.setTextViewText(R.id.kcal, String.valueOf(eaten - goal));
    v.setImageViewBitmap(R.id.ring, ring(goal > 0 ? eaten / (float) goal : 0f));
    v.setProgressBar(R.id.wbar, 100, Math.min(100, wgoal > 0 ? water * 100 / wgoal : 0), false);
    v.setTextViewText(R.id.water, String.format(Locale.US, "%.2f / %.1f L", water / 1000f, wgoal / 1000f));
    Intent open = new Intent(c, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
    v.setOnClickPendingIntent(R.id.left, PendingIntent.getActivity(c, 0, open, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT));
    Intent add = new Intent(c, WaterWidget.class).setAction(ADD);
    v.setOnClickPendingIntent(R.id.add, PendingIntent.getBroadcast(c, 1, add, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT));
    return v;
  }

  @Override public void onUpdate(Context c, AppWidgetManager m, int[] ids) { for (int id : ids) m.updateAppWidget(id, views(c)); }

  @Override public void onReceive(Context c, Intent i) {
    super.onReceive(c, i);
    if (ADD.equals(i.getAction())) {
      SharedPreferences p = prefs(c); String s = p.getString("pending", "");
      p.edit().putString("pending", (s.isEmpty() ? "" : s + ";") + today() + ":" + GLASS).apply(); refresh(c);
    }
  }
}

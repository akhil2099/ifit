package com.keralafit.app;
import android.app.*; import android.content.*; import android.os.Build; import org.json.*; import java.util.Calendar;
public class Notifier {
  static final String CH="reminders", PREF="notif", KEY="list";
  static void channel(Context c){
    if(Build.VERSION.SDK_INT>=26){ NotificationManager nm=c.getSystemService(NotificationManager.class);
      nm.createNotificationChannel(new NotificationChannel(CH,"Reminders",NotificationManager.IMPORTANCE_DEFAULT)); }
  }
  static PendingIntent pi(Context c,int id,String title,String text){
    Intent i=new Intent(c,ReminderReceiver.class).setAction("fit.remind."+id).putExtra("id",id).putExtra("t",title).putExtra("x",text);
    return PendingIntent.getBroadcast(c,id,i,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
  }
  static long next(int h,int m,int dow){
    Calendar t=Calendar.getInstance(); t.set(Calendar.HOUR_OF_DAY,h); t.set(Calendar.MINUTE,m); t.set(Calendar.SECOND,0); t.set(Calendar.MILLISECOND,0);
    for(int k=0;k<8;k++){
      boolean dayOk = dow<0 || (t.get(Calendar.DAY_OF_WEEK)-1)==dow;
      if(dayOk && t.getTimeInMillis()>System.currentTimeMillis()+1000) return t.getTimeInMillis();
      t.add(Calendar.DAY_OF_YEAR,1);
    }
    return t.getTimeInMillis();
  }
  static void cancelAll(Context c){
    AlarmManager am=(AlarmManager)c.getSystemService(Context.ALARM_SERVICE);
    try{ JSONArray old=new JSONArray(c.getSharedPreferences(PREF,0).getString(KEY,"[]"));
      for(int i=0;i<old.length();i++){ JSONObject o=old.getJSONObject(i); am.cancel(pi(c,o.getInt("id"),"","")); } }catch(Exception e){}
  }
  static void scheduleOne(Context c,JSONObject o) throws JSONException {
    AlarmManager am=(AlarmManager)c.getSystemService(Context.ALARM_SERVICE);
    int id=o.getInt("id"); long at=next(o.getInt("h"),o.getInt("m"),o.optInt("dow",-1));
    PendingIntent p=pi(c,id,o.getString("title"),o.getString("text"));
    if(Build.VERSION.SDK_INT>=23) am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,at,p); else am.set(AlarmManager.RTC_WAKEUP,at,p);
  }
  static void apply(Context c,String json){
    channel(c); cancelAll(c);
    c.getSharedPreferences(PREF,0).edit().putString(KEY,json).apply();
    try{ JSONArray a=new JSONArray(json); for(int i=0;i<a.length();i++) scheduleOne(c,a.getJSONObject(i)); }catch(Exception e){}
  }
  static void reschedule(Context c){
    try{ JSONArray a=new JSONArray(c.getSharedPreferences(PREF,0).getString(KEY,"[]")); for(int i=0;i<a.length();i++) scheduleOne(c,a.getJSONObject(i)); }catch(Exception e){}
  }
  static JSONObject find(Context c,int id){
    try{ JSONArray a=new JSONArray(c.getSharedPreferences(PREF,0).getString(KEY,"[]")); for(int i=0;i<a.length();i++){ JSONObject o=a.getJSONObject(i); if(o.getInt("id")==id) return o; } }catch(Exception e){}
    return null;
  }
}

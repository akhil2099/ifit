package com.keralafit.app;
import android.app.*; import android.content.*; import android.os.Build; import org.json.JSONObject;
public class ReminderReceiver extends BroadcastReceiver {
  @Override public void onReceive(Context c,Intent in){
    int id=in.getIntExtra("id",0); Notifier.channel(c);
    Intent open=new Intent(c,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP);
    PendingIntent po=PendingIntent.getActivity(c,0,open,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
    Notification.Builder b=Build.VERSION.SDK_INT>=26?new Notification.Builder(c,Notifier.CH):new Notification.Builder(c);
    b.setSmallIcon(R.drawable.ic_notif).setContentTitle(in.getStringExtra("t")).setContentText(in.getStringExtra("x")).setAutoCancel(true).setContentIntent(po).setColor(0xFFD0913A);
    if(Build.VERSION.SDK_INT<33 || c.checkSelfPermission("android.permission.POST_NOTIFICATIONS")==android.content.pm.PackageManager.PERMISSION_GRANTED)
      ((NotificationManager)c.getSystemService(Context.NOTIFICATION_SERVICE)).notify(id,b.build());
    JSONObject o=Notifier.find(c,id); if(o!=null) try{ Notifier.scheduleOne(c,o);}catch(Exception e){}
  }
}

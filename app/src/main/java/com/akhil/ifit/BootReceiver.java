package com.akhil.ifit;
import android.content.*;
public class BootReceiver extends BroadcastReceiver { @Override public void onReceive(Context c,Intent i){ Notifier.reschedule(c); } }

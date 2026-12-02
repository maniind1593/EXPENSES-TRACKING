package app.mani.money;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import java.util.Calendar;

public class Reminder extends BroadcastReceiver {
  static final String ACT = "app.mani.money.REMIND";

  static PendingIntent pi(Context c) {
    return PendingIntent.getBroadcast(c, 18, new Intent(c, Reminder.class).setAction(ACT),
        PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
  }

  static void schedule(Context c) {
    Calendar t = Calendar.getInstance();
    t.set(Calendar.DAY_OF_MONTH, 18);
    t.set(Calendar.HOUR_OF_DAY, 19);
    t.set(Calendar.MINUTE, 0);
    t.set(Calendar.SECOND, 0);
    t.set(Calendar.MILLISECOND, 0);
    if (t.getTimeInMillis() <= System.currentTimeMillis()) {
      t.add(Calendar.MONTH, 1);
      t.set(Calendar.DAY_OF_MONTH, 18);
    }
    AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
    am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t.getTimeInMillis(), pi(c));
  }

  static void cancel(Context c) {
    ((AlarmManager) c.getSystemService(Context.ALARM_SERVICE)).cancel(pi(c));
  }

  static void show(Context c) {
    NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
    Notification.Builder b;
    if (Build.VERSION.SDK_INT >= 26) {
      nm.createNotificationChannel(new NotificationChannel("mm", "Monthly reminder", NotificationManager.IMPORTANCE_HIGH));
      b = new Notification.Builder(c, "mm");
    } else {
      b = new Notification.Builder(c);
    }
    PendingIntent open = PendingIntent.getActivity(c, 0, new Intent(c, MainActivity.class),
        PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    b.setSmallIcon(android.R.drawable.ic_dialog_info)
        .setContentTitle("Money status check")
        .setContentText("இன்னைக்கு 18-ம் தேதி: SIP, செலவு, CIBIL status பாருங்க.")
        .setContentIntent(open)
        .setAutoCancel(true);
    nm.notify(18, b.build());
  }

  @Override public void onReceive(Context c, Intent i) {
    if (!c.getSharedPreferences("mm", 0).getBoolean("rem", false)) return;
    if (ACT.equals(i.getAction())) show(c);
    schedule(c);
  }
}

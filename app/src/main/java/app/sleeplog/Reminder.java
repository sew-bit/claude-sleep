package app.sleeplog;

import android.app.AlarmManager;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import java.util.Calendar;

public final class Reminder {
  private static final String PREFS = "sleep_log";
  private static final String CHANNEL = "sleep_reminders";
  private static final int[] REQUESTS = {4101, 4102};

  static SharedPreferences prefs(Context context) {
    return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
  }

  static boolean done(Context context) {
    String dates = prefs(context).getString("dates", "");
    return dates != null && dates.contains(java.time.LocalDate.now().toString());
  }

  static void schedule(Context context) {
    AlarmManager alarms = context.getSystemService(AlarmManager.class);
    if (alarms == null) return;
    SharedPreferences p = prefs(context);
    for (int i = 0; i < REQUESTS.length; i++) {
      PendingIntent alarm = alarmIntent(context, i);
      alarms.cancel(alarm);
      if (!p.getBoolean("on", false) || done(context)) continue;
      int minute = p.getInt(i == 0 ? "t0" : "t1", i == 0 ? 420 : 540);
      Calendar when = Calendar.getInstance();
      when.set(Calendar.HOUR_OF_DAY, minute / 60);
      when.set(Calendar.MINUTE, minute % 60);
      when.set(Calendar.SECOND, 0);
      when.set(Calendar.MILLISECOND, 0);
      if (when.getTimeInMillis() <= System.currentTimeMillis()) {
        when.add(Calendar.DAY_OF_YEAR, 1);
      }
      alarms.setInexactRepeating(AlarmManager.RTC_WAKEUP, when.getTimeInMillis(),
        AlarmManager.INTERVAL_DAY, alarm);
    }
  }

  private static PendingIntent alarmIntent(Context context, int index) {
    Intent intent = new Intent(context, AlarmReceiver.class).putExtra("slot", index);
    return PendingIntent.getBroadcast(context, REQUESTS[index], intent,
      PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
  }

  public static final class AlarmReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context context, Intent intent) {
      if (!prefs(context).getBoolean("on", false) || done(context)) {
        schedule(context);
        return;
      }
      NotificationManager manager = context.getSystemService(NotificationManager.class);
      if (manager == null) return;
      if (Build.VERSION.SDK_INT >= 26) {
        manager.createNotificationChannel(new NotificationChannel(CHANNEL, "Sleep reminders",
          NotificationManager.IMPORTANCE_DEFAULT));
      }
      Intent open = new Intent(context, MainActivity.class);
      PendingIntent tap = PendingIntent.getActivity(context, 4203, open,
        PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
      android.app.Notification notification = new android.app.Notification.Builder(context, CHANNEL)
        .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
        .setContentTitle("SleepLog")
        .setContentText("Take a moment to record your sleep.")
        .setContentIntent(tap).setAutoCancel(true).build();
      manager.notify(4204 + intent.getIntExtra("slot", 0), notification);
    }
  }

  public static final class BootReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context context, Intent intent) {
      if (Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) schedule(context);
      if (Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) { Notes.schedule(context); Notes.quick(context); }
    }
  }
}

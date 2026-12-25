package app.sleeplog;
import android.app.*;
import android.content.*;
import java.time.*;
public class Reminder extends BroadcastReceiver {
  static SharedPreferences prefs(Context c) { return c.getSharedPreferences("s", 0); }
  static boolean done(Context c) { return prefs(c).getString("dates", "").contains(LocalDate.now().toString()); }
  static void schedule(Context c) {
    AlarmManager a = c.getSystemService(AlarmManager.class);
    for (int i = 0; i < 2; i++) {
      PendingIntent p = PendingIntent.getBroadcast(c, i + 1, new Intent(c, Reminder.class).putExtra("n", i + 1), PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
      a.cancel(p);
      if (!prefs(c).getBoolean("on", false)) continue;
      int m = prefs(c).getInt("t" + i, i == 0 ? 420 : 540);
      ZonedDateTime t = LocalDate.now().atTime(m / 60, m % 60).atZone(ZoneId.systemDefault());
      if (!t.isAfter(ZonedDateTime.now())) t = t.plusDays(1);
      a.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t.toInstant().toEpochMilli(), p);
    }
  }
  @Override public void onReceive(Context c, Intent in) {
    int n = in.getIntExtra("n", 0);
    if (n > 0 && !done(c)) {
      NotificationManager m = c.getSystemService(NotificationManager.class);
      m.createNotificationChannel(new NotificationChannel("r", "Sleep reminders", NotificationManager.IMPORTANCE_DEFAULT));
      m.notify(n, new Notification.Builder(c, "r").setSmallIcon(R.drawable.icon).setContentTitle("Last night isn\u2019t recorded")
        .setContentIntent(PendingIntent.getActivity(c, 0, new Intent(c, MainActivity.class), PendingIntent.FLAG_IMMUTABLE)).setAutoCancel(true).build());
    }
    schedule(c);
    Widget.draw(c);
  }
}

package app.sleeplog;

import android.app.*;
import android.content.*;
import android.net.Uri;
import android.os.Bundle;
import java.time.*;
import org.json.*;

public final class Notes extends BroadcastReceiver {
  static NotificationManager manager(Context c) {
    NotificationManager m = c.getSystemService(NotificationManager.class);
    m.createNotificationChannel(new NotificationChannel("quick", "Quick note", NotificationManager.IMPORTANCE_LOW));
    m.createNotificationChannel(new NotificationChannel("note", "Reminder notes", NotificationManager.IMPORTANCE_HIGH));
    return m;
  }
  static PendingIntent open(Context c, boolean remind) {
    Intent i = new Intent(c, MainActivity.class).putExtra("remind", remind).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP);
    return PendingIntent.getActivity(c, remind ? 4311 : 4310, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
  }
  static void quick(Context c) {
    NotificationManager m = manager(c);
    if (!Reminder.prefs(c).getBoolean("quick", false)) { m.cancel(4300); return; }
    PendingIntent reply = PendingIntent.getBroadcast(c, 4302, new Intent(c, Notes.class).setAction("reply"),
      PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_MUTABLE);
    Notification.Action today = new Notification.Action.Builder(null, "Note for today", reply)
      .addRemoteInput(new RemoteInput.Builder("text").setLabel("Note for today").build()).build();
    Notification.Action later = new Notification.Action.Builder(null, "Reminder note", open(c, true)).build();
    m.notify(4300, new Notification.Builder(c, "quick").setSmallIcon(android.R.drawable.ic_menu_edit)
      .setContentTitle("SleepLog").setContentText("Add a note").setOngoing(true).setOnlyAlertOnce(true)
      .setContentIntent(open(c, false)).addAction(today).addAction(later).build());
  }
  static PendingIntent alarm(Context c, String id, String text) {
    Intent i = new Intent(c, Notes.class).setAction("due").setData(Uri.parse("sleeplog://note/" + id)).putExtra("text", text);
    return PendingIntent.getBroadcast(c, 0, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
  }
  static synchronized void schedule(Context c) {
    SharedPreferences p = Reminder.prefs(c);
    AlarmManager a = c.getSystemService(AlarmManager.class);
    for (String id : p.getString("alarms", "").split(",")) if (!id.isEmpty()) a.cancel(alarm(c, id, ""));
    StringBuilder ids = new StringBuilder();
    try {
      JSONArray list = new JSONArray(p.getString("rems", "[]"));
      for (int k = 0; k < list.length(); k++) {
        JSONObject o = list.getJSONObject(k);
        String id = o.getString("id");
        long at = LocalDateTime.parse(o.getString("date") + "T" + o.getString("time")).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
        if (o.optBoolean("done") || p.getBoolean("fired" + id, false) || at < System.currentTimeMillis() - 86400000L) continue;
        PendingIntent due = alarm(c, id, o.getString("text"));
        if (a.canScheduleExactAlarms()) a.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, due);
        else a.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, due);
        ids.append(id).append(',');
      }
    } catch (Exception e) { android.util.Log.e("SleepLog", "reminder notes", e); }
    p.edit().putString("alarms", ids.toString()).apply();
  }
  static synchronized void add(Context c, String text) {
    SharedPreferences p = Reminder.prefs(c);
    try {
      JSONArray a = new JSONArray(p.getString("inbox", "[]"));
      a.put(new JSONObject().put("date", LocalDate.now().toString()).put("text", text));
      p.edit().putString("inbox", a.toString()).apply();
    } catch (JSONException e) { android.util.Log.e("SleepLog", "quick note", e); }
  }
  static synchronized String take(Context c) {
    String s = Reminder.prefs(c).getString("inbox", "[]");
    Reminder.prefs(c).edit().remove("inbox").apply();
    return s;
  }
  @Override public void onReceive(Context c, Intent i) {
    if ("reply".equals(i.getAction())) {
      Bundle b = RemoteInput.getResultsFromIntent(i);
      CharSequence t = b == null ? null : b.getCharSequence("text");
      if (t != null && !t.toString().trim().isEmpty()) add(c, t.toString().trim());
      quick(c);
      if (MainActivity.live != null) MainActivity.live.js("inbox()");
    } else if ("due".equals(i.getAction())) {
      String text = i.getStringExtra("text");
      manager(c).notify(i.getDataString().hashCode(), new Notification.Builder(c, "note")
        .setSmallIcon(android.R.drawable.ic_menu_edit).setContentTitle("Reminder note").setContentText(text)
        .setStyle(new Notification.BigTextStyle().bigText(text)).setContentIntent(open(c, false)).setAutoCancel(true).build());
      Reminder.prefs(c).edit().putBoolean("fired" + i.getData().getLastPathSegment(), true).apply();
    }
  }
}

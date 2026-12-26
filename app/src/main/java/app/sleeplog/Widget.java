package app.sleeplog;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;
import java.time.LocalDate;

public final class Widget extends AppWidgetProvider {
  static void draw(Context context) {
    AppWidgetManager manager = AppWidgetManager.getInstance(context);
    int[] ids = manager.getAppWidgetIds(new ComponentName(context, Widget.class));
    if (ids.length > 0) new Widget().onUpdate(context, manager, ids);
  }

  @Override public void onUpdate(Context context, AppWidgetManager manager, int[] ids) {
    boolean done = Reminder.done(context);
    String dates = Reminder.prefs(context).getString("dates", "");
    int count = dates == null || dates.isEmpty() ? 0 : dates.split(",").length;
    RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.sleep_widget);
    views.setTextViewText(R.id.widget_text,
      "SleepLog\n" + (done ? "Last night recorded" : "Tap to record last night") + " · " + count + " nights");
    Intent open = new Intent(context, MainActivity.class);
    PendingIntent tap = PendingIntent.getActivity(context, 4301, open,
      PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    views.setOnClickPendingIntent(R.id.widget_text, tap);
    manager.updateAppWidget(ids, views);
  }
}

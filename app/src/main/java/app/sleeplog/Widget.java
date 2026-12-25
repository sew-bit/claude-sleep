package app.sleeplog;
import android.app.PendingIntent;
import android.appwidget.*;
import android.content.*;
import android.widget.RemoteViews;
public class Widget extends AppWidgetProvider {
  @Override public void onUpdate(Context c, AppWidgetManager m, int[] ids) { draw(c); }
  static void draw(Context c) {
    RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget);
    v.setTextViewText(R.id.msg, Reminder.done(c) ? "Last night is recorded" : "Last night isn\u2019t recorded");
    v.setOnClickPendingIntent(R.id.root, PendingIntent.getActivity(c, 0, new Intent(c, MainActivity.class), PendingIntent.FLAG_IMMUTABLE));
    AppWidgetManager.getInstance(c).updateAppWidget(new ComponentName(c, Widget.class), v);
  }
}

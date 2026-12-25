package app.sleeplog;
import android.app.*;
import android.os.Bundle;
import android.webkit.*;
public class MainActivity extends Activity {
  WebView w;
  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    w = new WebView(this);
    w.getSettings().setJavaScriptEnabled(true);
    w.getSettings().setDomStorageEnabled(true);
    w.setWebChromeClient(new WebChromeClient());
    w.addJavascriptInterface(this, "Android");
    w.loadUrl("file:///android_asset/index.html");
    setContentView(w);
  }
  @Override protected void onResume() { super.onResume(); w.evaluateJavascript("window.resume&&resume()", null); }
  @JavascriptInterface public void sync(String dates, int t0, int t1, boolean on) {
    Reminder.prefs(this).edit().putString("dates", dates).putInt("t0", t0).putInt("t1", t1).putBoolean("on", on).apply();
    Reminder.schedule(this);
    Widget.draw(this);
    if (Reminder.done(this)) getSystemService(NotificationManager.class).cancelAll();
  }
  @JavascriptInterface public void askNotify() {
    runOnUiThread(() -> requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 1));
  }
}

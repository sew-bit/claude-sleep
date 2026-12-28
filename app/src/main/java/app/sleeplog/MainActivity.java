package app.sleeplog;
import android.app.*;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import org.json.JSONObject;
import android.webkit.*;
public class MainActivity extends Activity {
  WebView w;
  String pending;
  static MainActivity live;
  @JavascriptInterface public String takeNotes() { return Notes.take(this); }
  @JavascriptInterface public void notes(String rems, boolean quick) {
    Reminder.prefs(this).edit().putString("rems", rems).putBoolean("quick", quick).apply();
    Notes.schedule(this);
    Notes.quick(this);
  }
  void js(String s) { w.post(() -> w.evaluateJavascript(s, null)); }
  void openForm() {
    if (!getIntent().getBooleanExtra("remind", false)) return;
    getIntent().removeExtra("remind");
    js("remForm()");
  }
  @Override protected void onNewIntent(Intent i) { super.onNewIntent(i); setIntent(i); openForm(); }
  @Override public void onRequestPermissionsResult(int r, String[] p, int[] g) { Notes.quick(this); }
  @Override protected void onDestroy() { if (live == this) live = null; super.onDestroy(); }
  @JavascriptInterface public void backup(String json) {
    pending = json;
    startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("application/json").putExtra(Intent.EXTRA_TITLE, "sleeplog-" + LocalDate.now() + ".json"), 2);
  }
  @JavascriptInterface public void restore() {
    startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"), 3);
  }
  @Override protected void onActivityResult(int req, int res, Intent data) {
    if (res != RESULT_OK || data == null) return;
    try {
      if (req == 2 && pending != null) {
        try (OutputStream o = getContentResolver().openOutputStream(data.getData(), "wt")) { o.write(pending.getBytes(StandardCharsets.UTF_8)); }
        Toast.makeText(this, "Backup saved", Toast.LENGTH_SHORT).show();
      } else if (req == 3) {
        try (InputStream in = getContentResolver().openInputStream(data.getData())) {
          String t = new String(in.readAllBytes(), StandardCharsets.UTF_8);
          w.evaluateJavascript("restored(" + JSONObject.quote(t) + ")", null);
        }
      }
    } catch (Exception e) { Toast.makeText(this, "File could not be used", Toast.LENGTH_LONG).show(); }
  }
  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    w = new WebView(this);
    w.getSettings().setJavaScriptEnabled(true);
    w.getSettings().setDomStorageEnabled(true);
    w.setWebChromeClient(new WebChromeClient());
    w.addJavascriptInterface(this, "Android");
    live = this;
    w.setWebViewClient(new WebViewClient() {
      @Override public void onPageFinished(WebView v, String url) { openForm(); }
    });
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

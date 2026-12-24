package kz.molitvoslov.app;

import android.Manifest;
import android.app.Activity;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.view.Window;
import android.webkit.JavascriptInterface;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import androidx.webkit.WebViewAssetLoader;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import org.json.JSONObject;

/** Приложение «Лампада»: сайт из папки assets/www, работает без интернета. */
public class MainActivity extends Activity {
  static final String HOST = "appassets.androidplatform.net";
  static final String START = "https://" + HOST + "/assets/www/index.html";
  static final String EXTRA_TAB = "tab";
  /** Обновления: номер последней версии и сам APK лежат только на нашем сайте. */
  static final String UPD_JSON = "https://zhdanovivan24-byte.github.io/Molitvoslov/apk/version.json";
  static final String UPD_APK = "https://zhdanovivan24-byte.github.io/Molitvoslov/apk/molitvoslov.apk";
  static final String UPD_BASE = "https://zhdanovivan24-byte.github.io/Molitvoslov/";
  /** Файл последней версии под своим именем (из version.json, поле apk): его содержимое никогда не меняется,
   *  поэтому браузер не может склеить куски двух выпусков. Пока не прочитан, качаем по старому имени. */
  static volatile String updApk = null;
  WebView web;

  /** Мост для вкладки «Виджеты»: добавить виджет на главный экран, если телефон это умеет. */
  public class Bridge {
    @JavascriptInterface public boolean canPin() {
      AppWidgetManager m = getSystemService(AppWidgetManager.class);
      return m != null && m.isRequestPinAppWidgetSupported();
    }
    @JavascriptInterface public boolean pinWidget(String kind) {
      java.util.Map<String, Class<?>> all = new java.util.HashMap<>();
      all.put("lampada", LampadaWidget.class); all.put("hram", HramWidget.class); all.put("ikona", IkonaWidget.class); all.put("zvezda", ZvezdaWidget.class);
      all.put("prayer", PrayerWidget.class); all.put("segodnya", SegodnyaWidget.class); all.put("verse", VerseWidget.class); all.put("fathers", FathersWidget.class);
      all.put("calendar", SegodnyaWidget.class); all.put("eda", EdaWidget.class);
      Class<?> c = all.get(kind);
      AppWidgetManager m = getSystemService(AppWidgetManager.class);
      if (c == null || m == null || !m.isRequestPinAppWidgetSupported()) return false;
      try { return m.requestPinAppWidget(new ComponentName(MainActivity.this, c), null, null); } catch (Exception e) { return false; }
    }
    /** Цвет системных панелей под выбранный вид: день (кремовый) или ночь (тёмный). */
    @JavascriptInterface public void setNight(final boolean night) {
      runOnUiThread(() -> applyBars(night));
    }
    /** Номер установленной версии (растёт с каждым выпуском). */
    @JavascriptInterface public int versionCode() {
      try { PackageInfo p = getPackageManager().getPackageInfo(getPackageName(), 0); return Build.VERSION.SDK_INT >= 28 ? (int) p.getLongVersionCode() : p.versionCode; } catch (Exception e) { return 0; }
    }
    @JavascriptInterface public String versionName() {
      try { return getPackageManager().getPackageInfo(getPackageName(), 0).versionName; } catch (Exception e) { return ""; }
    }
    /** Читает version.json с сайта в фоне (не из WebView: без ограничений CORS и без кэша) и отдаёт ответ странице. */
    // Проба: проверка обновлений выключена (метод не виден странице), чтобы проба не предлагала рабочую версию.
    public void checkUpdate() {
      new Thread(() -> {
        String body = null, err = null; HttpURLConnection c = null;
        try {
          c = (HttpURLConnection) new URL(UPD_JSON + "?t=" + (System.currentTimeMillis() / 60000)).openConnection();
          c.setConnectTimeout(8000); c.setReadTimeout(8000); c.setUseCaches(false); c.setInstanceFollowRedirects(false);
          if (c.getResponseCode() != 200) err = "bad";
          else { InputStream in = c.getInputStream(); byte[] b = new byte[4096]; int n = 0, r; while (n < b.length && (r = in.read(b, n, b.length - n)) > 0) n += r; body = new String(b, 0, n, "UTF-8"); }
          if (body != null) { try { String a = new JSONObject(body).optString("apk", ""); if (a.matches("apk/lampada-1\\.0\\.\\d{1,5}\\.apk")) updApk = UPD_BASE + a; } catch (Exception e) { } }
        } catch (IOException e) { err = "net"; } catch (Exception e) { err = "bad"; } finally { if (c != null) c.disconnect(); }
        final String js = "window.lampadaUpd&&lampadaUpd(" + (body == null ? "null" : JSONObject.quote(body)) + "," + (err == null ? "null" : JSONObject.quote(err)) + ")";
        runOnUiThread(() -> { if (web != null) web.evaluateJavascript(js, null); });
      }).start();
    }
    /** «Обновить»: APK скачивается браузером телефона только с нашего адреса; установку подтверждает человек. */
    public void openUpdate() {
      new Thread(() -> {
        String got = null; { HttpURLConnection c = null; try {
          c = (HttpURLConnection) new URL(UPD_JSON + "?t=" + (System.currentTimeMillis() / 60000)).openConnection();
          c.setConnectTimeout(5000); c.setReadTimeout(5000); c.setUseCaches(false); c.setInstanceFollowRedirects(false);
          if (c.getResponseCode() == 200) { InputStream in = c.getInputStream(); byte[] b = new byte[4096]; int n = 0, r; while (n < b.length && (r = in.read(b, n, b.length - n)) > 0) n += r;
            String a = new JSONObject(new String(b, 0, n, "UTF-8")).optString("apk", ""); if (a.matches("apk/lampada-1\\.0\\.\\d{1,5}\\.apk")) got = UPD_BASE + a; }
        } catch (Exception e) { } finally { if (c != null) c.disconnect(); } }
        final String u = got != null ? got : updApk != null ? updApk : UPD_APK;
        runOnUiThread(() -> { try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(u))); } catch (Exception e) { } });
      }).start();
    }
    /** «Поделиться»: обычное меню телефона (WhatsApp, Telegram, СМС…); во встроенном окне navigator.share не работает. */
    @JavascriptInterface public void share(final String title, final String text) {
      runOnUiThread(() -> { try {
        Intent i = new Intent(Intent.ACTION_SEND); i.setType("text/plain"); i.putExtra(Intent.EXTRA_SUBJECT, title); i.putExtra(Intent.EXTRA_TEXT, text);
        startActivity(Intent.createChooser(i, "Поделиться"));
      } catch (Exception e) { } });
    }
    /** Утреннее уведомление: состояние для Настроек. asked — разрешение уже спрашивали (или оно не нужно), значит, отказ можно поправить только в настройках телефона. */
    @JavascriptInterface public String utroState() {
      try { return new JSONObject().put("on", Utro.on(MainActivity.this)).put("h", Utro.hour(MainActivity.this)).put("m", Utro.minute(MainActivity.this))
          .put("allowed", Utro.allowed(MainActivity.this)).put("asked", Build.VERSION.SDK_INT < 33 || Utro.p(MainActivity.this).getBoolean("asked", false)).toString(); } catch (Exception e) { return "{}"; }
    }
    @JavascriptInterface public void utroSet(boolean on, int h, int m) {
      Utro.p(MainActivity.this).edit().putBoolean("on", on).putInt("h", Math.max(0, Math.min(23, h))).putInt("m", Math.max(0, Math.min(59, m))).apply();
      Utro.schedule(MainActivity.this);
      if (on) askNotif(false);
    }
    /** «Показать сейчас»: сразу показать уведомление; если разрешения ещё нет — спросить и показать после согласия. */
    @JavascriptInterface public boolean utroTest() {
      if (Utro.allowed(MainActivity.this)) return Utro.show(MainActivity.this);
      askNotif(true); return false;
    }
    @JavascriptInterface public void utroSettings() {
      runOnUiThread(() -> { try { startActivity(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName())); }
        catch (Exception e) { try { startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName()))); } catch (Exception x) { } } });
    }
    @JavascriptInterface public boolean prayedToday() { return PrayerWidget.prayedToday(MainActivity.this, BaseWidget.today()); }
  }

  void applyBars(boolean night) {
    Window w = getWindow();
    w.setStatusBarColor(night ? 0xFF4A1216 : 0xFFF8F1E4);
    w.setNavigationBarColor(night ? 0xFF4A1216 : 0xFFFFFBF3);
    View d = w.getDecorView();
    int f = d.getSystemUiVisibility();
    f = night ? (f & ~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR) : (f | View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
    if (Build.VERSION.SDK_INT >= 27) f = night ? (f & ~View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR) : (f | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
    d.setSystemUiVisibility(f);
    web.setBackgroundColor(night ? 0xFF110D0C : 0xFFF8F1E4);
  }

  static String urlFor(Intent i) {
    String t = i == null ? null : i.getStringExtra(EXTRA_TAB);
    return t != null && t.matches("[a-z]{2,12}(-[a-z0-9]{1,40}){0,5}") ? START + "?w=1#" + t : START;
  }

  @Override protected void onCreate(Bundle state) {
    super.onCreate(state);
    final WebViewAssetLoader loader = new WebViewAssetLoader.Builder()
        .addPathHandler("/assets/", new WebViewAssetLoader.AssetsPathHandler(this)).build();
    web = new WebView(this);
    web.setBackgroundColor(0xFFF8F1E4);
    WebSettings s = web.getSettings();
    s.setJavaScriptEnabled(true);
    s.setDomStorageEnabled(true);
    s.setAllowFileAccess(false);
    s.setAllowContentAccess(false);
    web.addJavascriptInterface(new Bridge(), "MolitvoslovApp");
    web.setWebViewClient(new WebViewClient() {
      @Override public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) { return loader.shouldInterceptRequest(r.getUrl()); }
      @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
        Uri u = r.getUrl();
        if (HOST.equals(u.getHost())) return false;
        try { startActivity(new Intent(Intent.ACTION_VIEW, u)); } catch (Exception e) { }
        return true;
      }
    });
    setContentView(web);
    if (state != null && getIntent().getStringExtra(EXTRA_TAB) == null) web.restoreState(state); else web.loadUrl(urlFor(getIntent()));
  }

  boolean testAfterAsk = false;
  /** Спросить разрешение на уведомления (Android 13+) один раз; после ответа обновить карточку в Настройках. */
  void askNotif(boolean test) {
    runOnUiThread(() -> {
      if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
        testAfterAsk = test; Utro.p(this).edit().putBoolean("asked", true).apply();
        requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 71);
      } else refreshUtro();
    });
  }
  void refreshUtro() { if (web != null) web.evaluateJavascript("window.lampadaUtro&&lampadaUtro()", null); }
  @Override public void onRequestPermissionsResult(int code, String[] perms, int[] res) {
    super.onRequestPermissionsResult(code, perms, res);
    if (code == 71) { if (testAfterAsk && Utro.allowed(this)) Utro.show(this); testAfterAsk = false; refreshUtro(); }
  }

  @Override protected void onNewIntent(Intent i) {
    super.onNewIntent(i);
    String t = i.getStringExtra(EXTRA_TAB);
    if (t == null) return;
    String u = web.getUrl();
    // Приложение уже открыто: без перезагрузки, но прежняя история сбрасывается и «Назад» ведёт на «Сегодня»
    if (u != null && u.startsWith(START) && t.matches("[a-z]{2,12}(-[a-z0-9]{1,40}){0,5}")) {
      web.clearHistory();
      web.evaluateJavascript("window.fromWidget ? fromWidget('" + t + "') : (location.hash = '#" + t + "')", null);
    } else web.loadUrl(urlFor(i));
  }

  @Override protected void onSaveInstanceState(Bundle out) { super.onSaveInstanceState(out); web.saveState(out); }

  @Override public void onBackPressed() { if (web.canGoBack()) web.goBack(); else super.onBackPressed(); }
}

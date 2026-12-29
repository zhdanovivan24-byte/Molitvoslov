package kz.molitvoslov.app;

import android.app.Activity;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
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
  /** Обновления: номер последней версии и сам APK лежат только на наших сайтах. Сначала короткий адрес, если он не ответил — прежний. */
  static final String[] UPD_BASES = { "https://lampada-app.github.io/", "https://zhdanovivan24-byte.github.io/Molitvoslov/" };
  static final String UPD_APK = UPD_BASES[1] + "apk/molitvoslov.apk";
  /** Файл последней версии под своим именем (из version.json, поле apk): его содержимое никогда не меняется,
   *  поэтому браузер не может склеить куски двух выпусков. Пока не прочитан, качаем по старому имени. */
  static volatile String updApk = null;

  /** Ответ одного адреса: body — годный version.json, иначе err: "net" (нет связи) или "bad" (ответ не тот). */
  static final class Upd { String body, err, apk; }
  /** Читает version.json по одному адресу; переадресации не выполняются. */
  static Upd readUpd(String base, int timeout) {
    Upd u = new Upd(); HttpURLConnection c = null;
    try {
      c = (HttpURLConnection) new URL(base + "apk/version.json?t=" + (System.currentTimeMillis() / 60000)).openConnection();
      c.setConnectTimeout(timeout); c.setReadTimeout(timeout); c.setUseCaches(false); c.setInstanceFollowRedirects(false);
      if (c.getResponseCode() != 200) { u.err = "bad"; return u; }
      InputStream in = c.getInputStream(); byte[] b = new byte[4096]; int n = 0, r;
      while (n < b.length && (r = in.read(b, n, b.length - n)) > 0) n += r;
      parseUpd(u, base, new String(b, 0, n, "UTF-8"));
    } catch (IOException e) { u.err = "net"; } catch (Exception e) { u.err = "bad"; } finally { if (c != null) c.disconnect(); }
    return u;
  }
  static void parseUpd(Upd u, String base, String text) {
    try {
      JSONObject j = new JSONObject(text);
      if (j.getInt("versionCode") <= 0) { u.err = "bad"; return; }
      u.body = text; String a = j.optString("apk", "");
      if (a.matches("apk/lampada-1\\.0\\.\\d{1,5}\\.apk")) u.apk = base + a;
    } catch (Exception e) { u.err = "bad"; }
  }
  /** Первый адрес с годным ответом; если не ответил ни один, ошибка последнего. */
  static Upd latest(int timeout) { Upd u = null; for (String b : UPD_BASES) { u = readUpd(b, timeout); if (u.body != null) return u; } return u; }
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
    @JavascriptInterface public void checkUpdate() {
      new Thread(() -> {
        final Upd u = latest(8000); if (u.apk != null) updApk = u.apk;
        final String js = "window.lampadaUpd&&lampadaUpd(" + (u.body == null ? "null" : JSONObject.quote(u.body)) + "," + (u.err == null ? "null" : JSONObject.quote(u.err)) + ")";
        runOnUiThread(() -> { if (web != null) web.evaluateJavascript(js, null); });
      }).start();
    }
    /** «Обновить»: APK скачивается браузером телефона только с наших адресов; установку подтверждает человек. */
    @JavascriptInterface public void openUpdate() {
      new Thread(() -> {
        String got = latest(5000).apk;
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
    /** Открытка картинкой: меню телефона с самой картинкой и подписью. */
    @JavascriptInterface public void shareImage(String path, String text) { shareCard(path, null, text); }
    /** То же для любой открытки, и живой (видео); title — имя файла, которое увидит получатель. */
    @JavascriptInterface public void shareCard(final String path, final String title, final String text) {
      new Thread(() -> {
        final Intent i = Otkrytki.share(MainActivity.this, path, title, text);
        runOnUiThread(() -> { try { if (i != null) { startActivity(i); return; } } catch (Exception e) { }
          if (web != null) web.evaluateJavascript("window.otFail&&otFail()", null); });
      }).start();
    }
    @JavascriptInterface public boolean canSaveImage() { return Otkrytki.canSave(); }
    @JavascriptInterface public boolean saveImage(String path) { return Otkrytki.save(MainActivity.this, path); }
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
    s.setMediaPlaybackRequiresUserGesture(false); // живая открытка идёт сама, без звука
    s.setAllowFileAccess(false);
    s.setAllowContentAccess(false);
    web.addJavascriptInterface(new Bridge(), "MolitvoslovApp");
    web.setWebViewClient(new WebViewClient() {
      @Override public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) {
        // Крупной открытки внутри приложения нет: берём с сайта (этот метод работает не в главном потоке)
        String p = r.getUrl().getPath(), www = "/assets/www/";
        if (HOST.equals(r.getUrl().getHost()) && p != null && p.startsWith(www) && Otkrytki.good(p.substring(www.length()))) return Otkrytki.answer(MainActivity.this, p.substring(www.length()));
        return loader.shouldInterceptRequest(r.getUrl());
      }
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

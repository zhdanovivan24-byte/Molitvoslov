package kz.molitvoslov.app;

import android.app.Activity;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Intent;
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

/** Приложение «Молитвослов»: сайт из папки assets/www, работает без интернета. */
public class MainActivity extends Activity {
  static final String HOST = "appassets.androidplatform.net";
  static final String START = "https://" + HOST + "/assets/www/index.html";
  static final String EXTRA_TAB = "tab";
  WebView web;

  /** Мост для вкладки «Виджеты»: добавить виджет на главный экран, если телефон это умеет. */
  public class Bridge {
    @JavascriptInterface public boolean canPin() {
      AppWidgetManager m = getSystemService(AppWidgetManager.class);
      return m != null && m.isRequestPinAppWidgetSupported();
    }
    @JavascriptInterface public boolean pinWidget(String kind) {
      Class<?> c = "verse".equals(kind) ? VerseWidget.class : "fathers".equals(kind) ? FathersWidget.class
          : "calendar".equals(kind) ? CalendarWidget.class : "prayer".equals(kind) ? PrayerWidget.class : null;
      AppWidgetManager m = getSystemService(AppWidgetManager.class);
      if (c == null || m == null || !m.isRequestPinAppWidgetSupported()) return false;
      try { return m.requestPinAppWidget(new ComponentName(MainActivity.this, c), null, null); } catch (Exception e) { return false; }
    }
    /** Цвет системных панелей под выбранный вид: день (кремовый) или ночь (тёмный). */
    @JavascriptInterface public void setNight(final boolean night) {
      runOnUiThread(() -> applyBars(night));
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
    return t != null && t.matches("[a-z]{2,12}") ? START + "#" + t : START;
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

  @Override protected void onNewIntent(Intent i) {
    super.onNewIntent(i);
    if (i.getStringExtra(EXTRA_TAB) != null) web.loadUrl(urlFor(i));
  }

  @Override protected void onSaveInstanceState(Bundle out) { super.onSaveInstanceState(out); web.saveState(out); }

  @Override public void onBackPressed() { if (web.canGoBack()) web.goBack(); else super.onBackPressed(); }
}

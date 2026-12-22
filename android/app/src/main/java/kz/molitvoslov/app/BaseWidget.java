package kz.molitvoslov.app;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.widget.RemoteViews;
import java.time.LocalDate;
import java.time.ZoneId;

/** Общая основа виджетов: три размера, обновление в полночь, открытие приложения по нажатию. */
public abstract class BaseWidget extends AppWidgetProvider {
  static final String MIDNIGHT = "kz.molitvoslov.app.MIDNIGHT";
  static final int SMALL = 0, MEDIUM = 1, LARGE = 2;
  static final Class<?>[] ALL = {PrayerWidget.class, VerseWidget.class, FathersWidget.class, CalendarWidget.class};

  /** w, h — размер виджета на экране в dp (в книжной ориентации). */
  abstract RemoteViews build(Context ctx, int size, LocalDate today, int w, int h);

  static int[] dims(AppWidgetManager mgr, int id) {
    Bundle o = mgr.getAppWidgetOptions(id);
    return new int[]{o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 250), o.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 110)};
  }

  /** Сколько знаков поместится в поле текста: ширина и высота поля в dp, размер шрифта в sp. Берём с запасом. */
  static int capacity(int textW, int textH, float sp) {
    int lines = (int) Math.floor(textH / (sp * 1.4f));
    int perLine = (int) Math.floor(textW / (sp * 0.58f));
    return Math.max(0, (int) (lines * perLine * 0.8f));
  }

  static LocalDate today() { return LocalDate.now(ZoneId.systemDefault()); }

  /** Размер по тому, сколько места виджету дали на экране (в dp). */
  static int sizeOf(AppWidgetManager mgr, int id) {
    Bundle o = mgr.getAppWidgetOptions(id);
    int w = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 250);
    int h = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 110);
    if (w < 200) return SMALL;
    if (h >= 250) return LARGE;
    return MEDIUM;
  }

  void render(Context ctx, AppWidgetManager mgr, int id) {
    int[] d = dims(mgr, id);
    try { mgr.updateAppWidget(id, build(ctx, sizeOf(mgr, id), today(), d[0], d[1])); } catch (Exception e) { }
  }

  @Override public void onUpdate(Context ctx, AppWidgetManager mgr, int[] ids) {
    for (int id : ids) render(ctx, mgr, id);
    scheduleMidnight(ctx);
  }

  @Override public void onAppWidgetOptionsChanged(Context ctx, AppWidgetManager mgr, int id, Bundle opts) { render(ctx, mgr, id); }

  @Override public void onReceive(Context ctx, Intent intent) {
    super.onReceive(ctx, intent);
    String a = intent.getAction();
    if (MIDNIGHT.equals(a) || Intent.ACTION_TIME_CHANGED.equals(a) || Intent.ACTION_TIMEZONE_CHANGED.equals(a)) updateAll(ctx);
  }

  static void updateAll(Context ctx) {
    AppWidgetManager mgr = AppWidgetManager.getInstance(ctx);
    for (Class<?> c : ALL) {
      int[] ids = mgr.getAppWidgetIds(new ComponentName(ctx, c));
      if (ids.length == 0) continue;
      Intent i = new Intent(ctx, c).setAction(AppWidgetManager.ACTION_APPWIDGET_UPDATE).putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids);
      ctx.sendBroadcast(i);
    }
    scheduleMidnight(ctx);
  }

  static PendingIntent open(Context ctx, String tab, int req) {
    Intent i = new Intent(ctx, MainActivity.class).putExtra(MainActivity.EXTRA_TAB, tab).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
    return PendingIntent.getActivity(ctx, req, i, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
  }

  static void scheduleMidnight(Context ctx) {
    AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
    if (am == null) return;
    long at = today().plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli() + 60000;
    Intent i = new Intent(ctx, PrayerWidget.class).setAction(MIDNIGHT);
    am.set(AlarmManager.RTC, at, PendingIntent.getBroadcast(ctx, 1, i, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT));
  }

  static int pick(LocalDate d, int n) { return (int) Math.floorMod(d.toEpochDay(), (long) n); }

  static int pad(int size) { return size == SMALL ? 12 : size == LARGE ? 20 : 16; }
  /** Место под текст: вычитаем отступы, строку-заголовок (кроме малого) и нижнюю строку (источник или «Аминь»). */
  static int textH(int size, int h, boolean amen) {
    int r = 2 * pad(size) + (size == SMALL ? 0 : 18) + (amen ? 38 : 22);
    return h - r;
  }
  static int textW(int size, int w) { return w - 2 * pad(size); }
  static String fit(String t, int size, int w, int h, boolean amen) {
    float sp = size == LARGE ? 14 : size == MEDIUM ? 12 : 11;
    return cut(t, Math.max(12, capacity(textW(size, w), textH(size, h, amen), sp)));
  }

  static int layout(int size) { return size == SMALL ? R.layout.w_small : size == LARGE ? R.layout.w_large : R.layout.w_medium; }

  /** Самая поздняя пауза в пределах max знаков. */
  static String cut(String t, int max) {
    if (t.length() <= max) return t;
    int best = -1;
    for (int k = 15; k < max; k++) { char c = t.charAt(k); if (c == ';' || c == ':' || c == ',' || c == '.' || c == '?') best = k; }
    if (best > 0) return t.substring(0, best) + "…";
    return t.substring(0, max).replaceAll("\\s+\\S*$", "") + "…";
  }

  static String dateLine(LocalDate d) {
    LocalDate old = d.minusDays(13);
    return Cal.dm(d) + " · ст. ст. " + Cal.dm(old);
  }
}

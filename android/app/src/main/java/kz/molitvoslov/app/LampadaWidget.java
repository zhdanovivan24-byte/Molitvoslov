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
import java.time.ZonedDateTime;

/**
 * Виджет «Лампада» (проба): короткий стих или молитва по времени суток, смена в начале каждого часа.
 * Тексты и выбор те же, что в виджете на iPhone. Без постоянной работы в фоне: один неточный будильник
 * на начало следующего часа (без пробуждения телефона и без особых разрешений); при включении экрана
 * виджет догоняет. Перерисовка также при смене времени и часового пояса и при обновлении системой.
 */
public class LampadaWidget extends AppWidgetProvider {
  static final String HOUR = "kz.molitvoslov.app.LAMPADA_HOUR";

  @Override public void onUpdate(Context ctx, AppWidgetManager mgr, int[] ids) {
    for (int id : ids) render(ctx, mgr, id);
    scheduleNextHour(ctx);
  }

  @Override public void onAppWidgetOptionsChanged(Context ctx, AppWidgetManager mgr, int id, Bundle opts) { render(ctx, mgr, id); }

  @Override public void onDisabled(Context ctx) {
    AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
    if (am != null) am.cancel(hourIntent(ctx));
  }

  @Override public void onReceive(Context ctx, Intent intent) {
    super.onReceive(ctx, intent);
    String a = intent.getAction();
    if (HOUR.equals(a) || Intent.ACTION_TIME_CHANGED.equals(a) || Intent.ACTION_TIMEZONE_CHANGED.equals(a)) {
      AppWidgetManager mgr = AppWidgetManager.getInstance(ctx);
      int[] ids = mgr.getAppWidgetIds(new ComponentName(ctx, LampadaWidget.class));
      for (int id : ids) render(ctx, mgr, id);
      if (ids.length > 0) scheduleNextHour(ctx);
    }
  }

  static PendingIntent hourIntent(Context ctx) {
    Intent i = new Intent(ctx, LampadaWidget.class).setAction(HOUR);
    return PendingIntent.getBroadcast(ctx, 21, i, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
  }

  static void scheduleNextHour(Context ctx) {
    AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
    if (am == null) return;
    ZonedDateTime n = ZonedDateTime.now(ZoneId.systemDefault());
    long at = n.withMinute(0).withSecond(0).withNano(0).plusHours(1).toInstant().toEpochMilli() + 5000;
    am.set(AlarmManager.RTC, at, hourIntent(ctx));
  }

  /** Размер по месту на экране (dp): малый, средний, большой. */
  static int sizeOf(AppWidgetManager mgr, int id) {
    Bundle o = mgr.getAppWidgetOptions(id);
    int w = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 250);
    int h = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 110);
    if (w < 200) return 0;
    if (h >= 250) return 2;
    return 1;
  }

  static String[] pick(ZonedDateTime now, int maxLen) {
    int h = now.getHour();
    String slot = LampadaTexts.slotOf(h);
    String[][] all = LampadaTexts.of(slot);
    java.util.ArrayList<String[]> list = new java.util.ArrayList<>();
    for (String[] x : all) if (x[1].length() <= maxLen) list.add(x);
    if (list.isEmpty()) for (String s : LampadaTexts.SLOTS) for (String[] x : LampadaTexts.of(s)) if (x[1].length() <= maxLen) list.add(x);
    long d = LocalDate.of(now.getYear(), now.getMonthValue(), now.getDayOfMonth()).toEpochDay();
    int k = (int) Math.floorMod(h + d * 5, (long) list.size());
    return new String[]{slot, list.get(k)[0], list.get(k)[1]};
  }

  static void render(Context ctx, AppWidgetManager mgr, int id) {
    try {
      int size = sizeOf(mgr, id);
      // Узкий виджет берёт тексты покороче, чтобы ничего не обрезалось
      int w = mgr.getAppWidgetOptions(id).getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 250);
      int max = LampadaTexts.MAXLEN[size];
      if (size == 0 && w < 140) max = 34;
      if (size == 1 && w < 280) max = 52;
      String[] x = pick(ZonedDateTime.now(ZoneId.systemDefault()), max);
      int layout = size == 0 ? R.layout.lampada_small : size == 2 ? R.layout.lampada_large : R.layout.lampada_medium;
      RemoteViews v = new RemoteViews(ctx.getPackageName(), layout);
      v.setTextViewText(R.id.l_ref, size == 0 ? x[0] : x[0] + " · " + x[1]);
      v.setTextViewText(R.id.l_text, x[2]);
      v.setOnClickPendingIntent(R.id.l_root, BaseWidget.open(ctx, "today", 22));
      mgr.updateAppWidget(id, v);
    } catch (Exception e) { }
  }
}

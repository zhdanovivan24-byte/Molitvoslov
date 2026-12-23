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

/** Основа новых виджетов: малый или широкий вид, перерисовка после полуночи, при смене времени и пояса, открытие приложения. */
abstract class Wid extends AppWidgetProvider {
  static final String TICK = "kz.molitvoslov.app.WIDGET_TICK";
  abstract RemoteViews build(Context ctx, boolean small, LocalDate today, int w, int h);
  /** Прежний будильник полуночи у старых виджетов. */
  static final String MIDNIGHT = "kz.molitvoslov.app.MIDNIGHT";
  abstract int code();

  void render(Context ctx, AppWidgetManager mgr, int id) {
    Bundle o = mgr.getAppWidgetOptions(id);
    int w = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 250), h = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 110);
    try { mgr.updateAppWidget(id, build(ctx, w < 200, LocalDate.now(ZoneId.systemDefault()), w, h)); } catch (Exception e) { }
  }
  @Override public void onUpdate(Context ctx, AppWidgetManager mgr, int[] ids) { for (int id : ids) render(ctx, mgr, id); schedule(ctx); }
  @Override public void onAppWidgetOptionsChanged(Context ctx, AppWidgetManager mgr, int id, Bundle opts) { render(ctx, mgr, id); }
  @Override public void onDisabled(Context ctx) { AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE); if (am != null) am.cancel(tick(ctx)); }
  @Override public void onReceive(Context ctx, Intent intent) {
    super.onReceive(ctx, intent);
    String a = intent.getAction();
    if (TICK.equals(a) || MIDNIGHT.equals(a) || Intent.ACTION_BOOT_COMPLETED.equals(a) || Intent.ACTION_MY_PACKAGE_REPLACED.equals(a) || Intent.ACTION_TIME_CHANGED.equals(a) || Intent.ACTION_TIMEZONE_CHANGED.equals(a) || Intent.ACTION_DATE_CHANGED.equals(a)) {
      if (renderAll(ctx) > 0) schedule(ctx);
    }
  }
  int renderAll(Context ctx) {
    AppWidgetManager mgr = AppWidgetManager.getInstance(ctx);
    int[] ids = mgr.getAppWidgetIds(new ComponentName(ctx, getClass()));
    for (int id : ids) render(ctx, mgr, id);
    return ids.length;
  }
  /** Час для смены по частям дня; в проверках сборки подставляется нужный. */
  static Integer HOUR = null;
  static int hour() { return HOUR != null ? HOUR : java.time.LocalTime.now(ZoneId.systemDefault()).getHour(); }
  static void sp(RemoteViews r, int id, float sp) { r.setTextViewTextSize(id, android.util.TypedValue.COMPLEX_UNIT_SP, sp); }
  PendingIntent tick(Context ctx) {
    return PendingIntent.getBroadcast(ctx, code(), new Intent(ctx, getClass()).setAction(TICK), PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
  }
  /** Будильник на ближайшую смену: 00:01, 11:00 или 17:00. Срабатывает и в режиме сна телефона (может запоздать на несколько минут). */
  void schedule(Context ctx) {
    AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE); if (am == null) return;
    java.time.ZonedDateTime now = java.time.ZonedDateTime.now(ZoneId.systemDefault()), d0 = now.toLocalDate().atStartOfDay(ZoneId.systemDefault());
    java.time.ZonedDateTime[] next = {d0.plusHours(11), d0.plusHours(17), d0.plusDays(1).plusMinutes(1)};
    long at = next[2].toInstant().toEpochMilli();
    for (java.time.ZonedDateTime z : next) if (z.isAfter(now)) { at = z.toInstant().toEpochMilli(); break; }
    am.setAndAllowWhileIdle(AlarmManager.RTC, at, tick(ctx));
  }
  static PendingIntent open(Context ctx, String tab, int req) { return BaseWidget.open(ctx, tab, req); }
}

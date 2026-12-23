package kz.molitvoslov.app;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.RemoteViews;
import java.time.LocalDate;
import java.time.ZoneId;

/** Основа новых виджетов: малый или широкий вид, смена каждый час с 7 до 22 (ночью текст стоит), перерисовка после полуночи,
 *  при смене времени и пояса и после перезагрузки; стрелка «›» сразу показывает следующее; открытие приложения. */
abstract class Wid extends AppWidgetProvider {
  static final String TICK = "kz.molitvoslov.app.WIDGET_TICK";
  abstract RemoteViews build(Context ctx, boolean small, LocalDate today, int w, int h);
  /** Прежний будильник полуночи у старых виджетов. */
  static final String MIDNIGHT = "kz.molitvoslov.app.MIDNIGHT";
  abstract int code();

  static final String NEXT = "kz.molitvoslov.app.WIDGET_NEXT";
  static final String PREV = "kz.molitvoslov.app.WIDGET_PREV";
  /** Есть ли у виджета стрелка «‹» (пока только «Что готовить»). */
  boolean hasPrev() { return false; }
  /** Номер виджета на экране и час, для которых сейчас строится вид. */
  int curId = 0; long curBucket = 0;
  /** Сколько раз нажали «›» в этот час (у этого экземпляра виджета). Ставится перед build. */
  int step = 0;
  /** Есть ли у виджета стрелка (у старых скрытых виджетов нет). */
  boolean hasNext() { return true; }

  void render(Context ctx, AppWidgetManager mgr, int id) {
    Bundle o = mgr.getAppWidgetOptions(id);
    int w = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 250), h = safeH(o);
    try {
      LocalDate d = LocalDate.now(ZoneId.systemDefault());
      curId = id; curBucket = bucket(d);
      step = hasNext() ? Step.get(ctx, id, curBucket) : 0;
      RemoteViews r = build(ctx, w < 200, d, w, h);
      if (hasNext()) r.setOnClickPendingIntent(R.id.w_next, next(ctx, id));
      if (hasPrev()) r.setOnClickPendingIntent(R.id.w_prev, prev(ctx, id));
      mgr.updateAppWidget(id, r);
    } catch (Exception e) { }
  }
  /** Высота поля: меньшая из двух, что сообщает лаунчер (в портрете и альбоме), минус 6dp запаса.
   *  Некоторые лаунчеры сообщают высоту больше настоящей, и тогда текст уходил за край. */
  static int safeH(Bundle o) {
    int a = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0), b = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 110);
    int h = a > 0 ? Math.min(a, b) : b; return Math.max(60, h - 6);
  }
  /** Нажатие на «›»: своё для каждого виджета на экране. */
  PendingIntent next(Context ctx, int id) {
    Intent i = new Intent(ctx, getClass()).setAction(NEXT).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
        .setData(Uri.parse("lampada://next/" + getClass().getSimpleName() + "/" + id));
    return PendingIntent.getBroadcast(ctx, id, i, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
  }
  PendingIntent prev(Context ctx, int id) {
    Intent i = new Intent(ctx, getClass()).setAction(PREV).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
        .setData(Uri.parse("lampada://prev/" + getClass().getSimpleName() + "/" + id));
    return PendingIntent.getBroadcast(ctx, 100000 + id, i, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
  }
  /** Час смены: с 7 до 22 каждый час своё, ночью стоит. Номер часа в дне 0..15. */
  static int hourIndex() { return Math.max(7, Math.min(22, hour())) - 7; }
  /** Отметка «этот час этого дня» для сброса стрелки. */
  static long bucket(LocalDate d) { return d.toEpochDay() * 100 + Math.max(7, Math.min(22, hour())); }
  @Override public void onUpdate(Context ctx, AppWidgetManager mgr, int[] ids) { for (int id : ids) render(ctx, mgr, id); schedule(ctx); }
  @Override public void onAppWidgetOptionsChanged(Context ctx, AppWidgetManager mgr, int id, Bundle opts) { render(ctx, mgr, id); }
  @Override public void onDisabled(Context ctx) { AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE); if (am != null) am.cancel(tick(ctx)); }
  @Override public void onDeleted(Context ctx, int[] ids) { for (int id : ids) Step.drop(ctx, id); }
  @Override public void onReceive(Context ctx, Intent intent) {
    super.onReceive(ctx, intent);
    String a = intent.getAction();
    if (PREV.equals(a)) {
      int id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID);
      if (id != AppWidgetManager.INVALID_APPWIDGET_ID) { Step.dec(ctx, id, bucket(LocalDate.now(ZoneId.systemDefault()))); render(ctx, AppWidgetManager.getInstance(ctx), id); }
      return;
    }
    if (NEXT.equals(a)) {
      int id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID);
      if (id != AppWidgetManager.INVALID_APPWIDGET_ID) { Step.inc(ctx, id, bucket(LocalDate.now(ZoneId.systemDefault()))); render(ctx, AppWidgetManager.getInstance(ctx), id); }
      return;
    }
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
  /** Ближайшая смена после now: начало часа с 7:00 до 22:00, иначе 00:01 следующего дня. */
  static java.time.ZonedDateTime nextChange(java.time.ZonedDateTime now) {
    java.time.ZonedDateTime d0 = now.toLocalDate().atStartOfDay(now.getZone());
    for (int h = 7; h <= 22; h++) { java.time.ZonedDateTime z = d0.plusHours(h); if (z.isAfter(now)) return z; }
    return d0.plusDays(1).plusMinutes(1);
  }
  /** Один неточный будильник на ближайшую смену, без пробуждения телефона и без особых разрешений; в режиме сна может запоздать на несколько минут. */
  void schedule(Context ctx) {
    AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE); if (am == null) return;
    am.setAndAllowWhileIdle(AlarmManager.RTC, nextChange(java.time.ZonedDateTime.now(ZoneId.systemDefault())).toInstant().toEpochMilli() + 3000, tick(ctx));
  }
  static PendingIntent open(Context ctx, String tab, int req) { return BaseWidget.open(ctx, tab, req); }
}

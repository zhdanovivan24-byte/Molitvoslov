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
 * Виджет «Лампада»: короткий стих или молитва по времени суток, смена в начале каждого часа.
 * Тексты и выбор те же, что в виджете на iPhone. Без постоянной работы в фоне: один неточный будильник
 * на начало следующего часа (без пробуждения телефона и без особых разрешений); при включении экрана
 * виджет догоняет. Перерисовка также при смене времени и часового пояса и при обновлении системой.
 */
public class LampadaWidget extends AppWidgetProvider {
  static final String HOUR = "kz.molitvoslov.app.LAMPADA_HOUR";
  static final String NEXT = "kz.molitvoslov.app.LAMPADA_NEXT";
  /** Отметка часа для стрелки «›»: «Лампада» меняется каждый час круглые сутки. */
  static long bucket(ZonedDateTime n) { return n.toLocalDate().toEpochDay() * 100 + n.getHour(); }

  @Override public void onUpdate(Context ctx, AppWidgetManager mgr, int[] ids) {
    for (int id : ids) render(ctx, mgr, id);
    scheduleNextHour(ctx);
  }

  @Override public void onAppWidgetOptionsChanged(Context ctx, AppWidgetManager mgr, int id, Bundle opts) { render(ctx, mgr, id); }

  @Override public void onDisabled(Context ctx) {
    AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
    if (am != null) am.cancel(hourIntent(ctx));
  }

  @Override public void onDeleted(Context ctx, int[] ids) { for (int id : ids) Step.drop(ctx, id); }
  @Override public void onReceive(Context ctx, Intent intent) {
    super.onReceive(ctx, intent);
    String a = intent.getAction();
    if (NEXT.equals(a)) {
      int id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID);
      if (id != AppWidgetManager.INVALID_APPWIDGET_ID) { Step.inc(ctx, id, bucket(ZonedDateTime.now(ZoneId.systemDefault()))); render(ctx, AppWidgetManager.getInstance(ctx), id); }
      return;
    }
    if (HOUR.equals(a) || Intent.ACTION_BOOT_COMPLETED.equals(a) || Intent.ACTION_MY_PACKAGE_REPLACED.equals(a) || Intent.ACTION_TIME_CHANGED.equals(a) || Intent.ACTION_TIMEZONE_CHANGED.equals(a)) {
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
    am.setAndAllowWhileIdle(AlarmManager.RTC, at, hourIntent(ctx));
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

  /** Текст часа: из текстов этой части суток, что целиком помещаются в поле (кегль в ответе, пятым элементом). */
  /** {часть суток, ссылка, текст, кегль, книга, глава, стих}; step — сколько раз нажали «›» в этот час. */
  static String[] pick(Context ctx, ZonedDateTime now, Fit f, float bw, float bh, float mx, float mn, int step) {
    int h = now.getHour();
    String slot = LampadaTexts.slotOf(h);
    java.util.ArrayList<String[]> list = new java.util.ArrayList<>();
    for (String[] x : WText.lampada(ctx, slot)) { float q = f.best(x[1], bw, bh, mx, mn, true, false, 2, 99); if (q > 0) list.add(new String[]{x[0], x[1], String.valueOf(q), x[2], x[3], x[4]}); }
    if (list.isEmpty()) for (String s : LampadaTexts.SLOTS) for (String[] x : WText.lampada(ctx, s)) { float q = f.best(x[1], bw, bh, mx, mn, true, false, 2, 99); if (q > 0) list.add(new String[]{x[0], x[1], String.valueOf(q), x[2], x[3], x[4]}); }
    if (list.isEmpty()) list.add(new String[]{"1 Фес 5:16", "Всегда радуйтесь.", "10", "-1", "1", "1"});
    long d = LocalDate.of(now.getYear(), now.getMonthValue(), now.getDayOfMonth()).toEpochDay();
    int k = (int) Math.floorMod(h + d * 5 + step, (long) list.size());
    String[] x = list.get(k);
    return new String[]{slot, x[0], x[1], x[2], x[3], x[4], x[5]};
  }

  static void render(Context ctx, AppWidgetManager mgr, int id) {
    try {
      android.os.Bundle o = mgr.getAppWidgetOptions(id);
      int w = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 250), hh = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 110);
      ZonedDateTime now = ZonedDateTime.now(ZoneId.systemDefault());
      RemoteViews v = build(ctx, sizeOf(mgr, id), w, hh, now, Step.get(ctx, id, bucket(now)));
      Intent i = new Intent(ctx, LampadaWidget.class).setAction(NEXT).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id).setData(android.net.Uri.parse("lampada://next/LampadaWidget/" + id));
      v.setOnClickPendingIntent(R.id.w_next, PendingIntent.getBroadcast(ctx, id, i, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT));
      mgr.updateAppWidget(id, v);
    } catch (Exception e) { }
  }

  static RemoteViews build(Context ctx, int size, int w, int hh, ZonedDateTime now) { return build(ctx, size, w, hh, now, 0); }
  static RemoteViews build(Context ctx, int size, int w, int hh, ZonedDateTime now, int step) {
      // Текст всегда целиком: подбираем его и кегль по месту на экране
      Fit f = new Fit(ctx);
      float bw = size == 0 ? w - 28 : size == 1 ? w - 18 - 104 : w - 40, bh = size == 0 ? hh - 28 - 16 - 54 : size == 1 ? hh - 36 - 16 - 6 : hh - 40 - 16 - 96;
      String[] x = pick(ctx, now, f, bw, bh, size == 0 ? 17 : size == 1 ? 21 : 24, size == 0 ? 10.5f : 12, step);
      int layout = size == 0 ? R.layout.lampada_small : size == 2 ? R.layout.lampada_large : R.layout.lampada_medium;
      RemoteViews v = new RemoteViews(ctx.getPackageName(), layout);
      v.setTextViewText(R.id.l_ref, size == 0 ? x[0] : x[0] + " · " + x[1]);
      // Свой фон и цвет букв на утро, день, вечер и ночь; ночью звёзды
      int k = java.util.Arrays.asList(LampadaTexts.SLOTS).indexOf(x[0]);
      int[] bg = {R.drawable.bg_l_utro, R.drawable.bg_l_den, R.drawable.bg_l_vecher, R.drawable.bg_l_noch};
      int[] ink = {0xFFF6EAD6, 0xFF33271C, 0xFFF6EAD6, 0xFFE8E6F0}, acc = {0xFFFFE2AA, 0xFF8A2F2B, 0xFFE7C27A, 0xFFE7C27A};
      if (k < 0) k = 2;
      v.setInt(R.id.l_root, "setBackgroundResource", bg[k]);
      v.setTextColor(R.id.l_text, ink[k]); v.setTextColor(R.id.l_ref, acc[k]);
      v.setViewVisibility(R.id.l_stars, k == 3 ? android.view.View.VISIBLE : android.view.View.GONE);
      v.setTextViewText(R.id.l_text, x[2]); v.setTextViewTextSize(R.id.l_text, android.util.TypedValue.COMPLEX_UNIT_SP, Float.parseFloat(x[3]));
      v.setImageViewResource(R.id.w_next, k == 1 ? R.drawable.next_d : R.drawable.next_l);
      v.setOnClickPendingIntent(R.id.l_root, BaseWidget.open(ctx, Integer.parseInt(x[4]) >= 0 ? "stih-" + x[4] + "-" + x[5] + "-" + x[6] : "today", 22));
      return v;
  }
}

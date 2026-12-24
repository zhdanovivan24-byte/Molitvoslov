package kz.molitvoslov.app;

import android.Manifest;
import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;

/** Утреннее уведомление: каждый день в выбранное время «Утренние молитвы готовы» и чтение дня.
 *  Без интернета: текст берётся из календаря внутри приложения. Будильник один, на ближайшее время;
 *  после показа, перезагрузки, смены времени или часового пояса и обновления приложения ставится заново. */
public class Utro extends BroadcastReceiver {
  static final String SHOW = "kz.molitvoslov.app.UTRO";
  static final String CH = "utro";
  static final int NID = 7001;

  static SharedPreferences p(Context ctx) { return ctx.getSharedPreferences("utro", Context.MODE_PRIVATE); }
  static boolean on(Context ctx) { return p(ctx).getBoolean("on", false); }
  static int hour(Context ctx) { return p(ctx).getInt("h", 8); }
  static int minute(Context ctx) { return p(ctx).getInt("m", 0); }

  /** Разрешено ли приложению показывать уведомления (на Android 13+ спрашивается отдельно, и человек может выключить их в настройках телефона). */
  static boolean allowed(Context ctx) {
    NotificationManager nm = ctx.getSystemService(NotificationManager.class);
    if (nm != null && !nm.areNotificationsEnabled()) return false;
    return Build.VERSION.SDK_INT < 33 || ctx.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED;
  }

  /** Ближайший момент h:m после now (сегодня, если ещё не наступил, иначе завтра), в часовом поясе now. */
  static ZonedDateTime nextAt(ZonedDateTime now, int h, int m) {
    ZonedDateTime t = now.toLocalDate().atTime(h, m).atZone(now.getZone());
    if (!t.isAfter(now)) t = now.toLocalDate().plusDays(1).atTime(h, m).atZone(now.getZone());
    return t;
  }

  static PendingIntent alarm(Context ctx) {
    return PendingIntent.getBroadcast(ctx, NID, new Intent(ctx, Utro.class).setAction(SHOW), PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
  }

  /** Поставить (или снять) будильник на ближайшее выбранное время. Точный, если телефон разрешает; иначе обычный, может прийти позже. */
  static void schedule(Context ctx) {
    AlarmManager am = ctx.getSystemService(AlarmManager.class); if (am == null) return;
    PendingIntent pi = alarm(ctx);
    am.cancel(pi);
    if (!on(ctx)) return;
    long t = nextAt(ZonedDateTime.now(ZoneId.systemDefault()), hour(ctx), minute(ctx)).toInstant().toEpochMilli();
    boolean exact = Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms();
    try {
      if (exact) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t, pi);
      else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t, pi);
    } catch (SecurityException e) { am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t, pi); }
    p(ctx).edit().putLong("next", t).apply();
  }

  static void channel(Context ctx) {
    NotificationManager nm = ctx.getSystemService(NotificationManager.class); if (nm == null) return;
    NotificationChannel c = new NotificationChannel(CH, "Утренние молитвы", NotificationManager.IMPORTANCE_DEFAULT);
    c.setDescription("Каждый день в выбранное время: утренние молитвы и чтение дня");
    nm.createNotificationChannel(c);
  }

  static PendingIntent openTab(Context ctx, String tab, int req) {
    Intent i = new Intent(ctx, MainActivity.class).putExtra(MainActivity.EXTRA_TAB, tab)
        .setData(Uri.parse("lampada://utro/" + tab)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
    return PendingIntent.getActivity(ctx, req, i, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
  }

  /** Вторая строка: Евангелие дня из календаря приложения; если чтений на день нет — приглашение к заданиям дня. */
  static String line(Context ctx, LocalDate d) {
    try { Object[] c = Chten.main(ctx, d); if (c != null && c[0] != null && !String.valueOf(c[0]).isEmpty()) return c[0] + ". Задания дня ждут на «Сегодня»."; } catch (Exception e) { }
    return "Задания дня ждут на «Сегодня»: стих, размышление, молитва.";
  }

  static Notification build(Context ctx, LocalDate d) {
    channel(ctx);
    String text = line(ctx, d);
    return new Notification.Builder(ctx, CH)
        .setSmallIcon(R.drawable.ic_utro)
        .setContentTitle("Утренние молитвы готовы")
        .setContentText(text)
        .setStyle(new Notification.BigTextStyle().bigText(text))
        .setContentIntent(openTab(ctx, "m-utro", 7101))
        .addAction(new Notification.Action.Builder(null, "Задания дня", openTab(ctx, "today", 7102)).build())
        .setAutoCancel(true)
        .setColor(0xFF8A2F2B)
        .build();
  }

  /** Показать уведомление сейчас (по будильнику или кнопкой «Показать сейчас»). false — телефон не разрешает. */
  static boolean show(Context ctx) {
    if (!allowed(ctx)) return false;
    NotificationManager nm = ctx.getSystemService(NotificationManager.class); if (nm == null) return false;
    nm.notify(NID, build(ctx, LocalDate.now(ZoneId.systemDefault())));
    return true;
  }

  @Override public void onReceive(Context ctx, Intent intent) {
    String a = intent.getAction();
    if (SHOW.equals(a)) {
      // Один раз в день: если будильник пришёл повторно в тот же день, второй раз не показываем
      String today = LocalDate.now(ZoneId.systemDefault()).toString();
      if (on(ctx) && !today.equals(p(ctx).getString("shown", ""))) { if (show(ctx)) p(ctx).edit().putString("shown", today).apply(); }
    }
    // Любой повод (показ, перезагрузка, смена времени или пояса, обновление приложения): заново поставить ближайший будильник
    schedule(ctx);
  }
}

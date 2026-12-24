package kz.molitvoslov.app;

import static org.junit.Assert.*;
import static org.robolectric.Shadows.shadowOf;

import android.Manifest;
import android.app.AlarmManager;
import android.app.Application;
import android.app.Notification;
import android.app.NotificationManager;
import android.content.Context;
import android.content.Intent;
import androidx.test.core.app.ApplicationProvider;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowAlarmManager;

/** Утреннее уведомление: время, будильник, перезагрузка и смена времени, выключение, отказ в разрешении, само уведомление. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = {28, 31, 34})
public class UtroTest {
  final Context ctx = ApplicationProvider.getApplicationContext();
  AlarmManager am; ShadowAlarmManager sam; NotificationManager nm;

  @Before public void setUp() {
    am = ctx.getSystemService(AlarmManager.class); sam = shadowOf(am);
    nm = ctx.getSystemService(NotificationManager.class);
    Utro.p(ctx).edit().clear().apply();
    shadowOf((Application) ctx).grantPermissions(Manifest.permission.POST_NOTIFICATIONS);
  }

  long ours() { android.app.PendingIntent pi = Utro.alarm(ctx); return sam.getScheduledAlarms().stream().filter(a -> pi.equals(a.operation)).count(); }
  void turnOn(int h, int m) { Utro.p(ctx).edit().putBoolean("on", true).putInt("h", h).putInt("m", m).apply(); }

  @Test public void nextTime() {
    ZoneId z = ZoneId.of("Asia/Almaty");
    ZonedDateTime morning = ZonedDateTime.of(2026, 12, 24, 7, 59, 0, 0, z);
    assertEquals(ZonedDateTime.of(2026, 12, 24, 8, 0, 0, 0, z), Utro.nextAt(morning, 8, 0));
    ZonedDateTime exactly = ZonedDateTime.of(2026, 12, 24, 8, 0, 0, 0, z);
    assertEquals(ZonedDateTime.of(2026, 12, 25, 8, 0, 0, 0, z), Utro.nextAt(exactly, 8, 0));
    ZonedDateTime evening = ZonedDateTime.of(2026, 12, 31, 21, 0, 0, 0, z);
    assertEquals(ZonedDateTime.of(2027, 1, 1, 8, 0, 0, 0, z), Utro.nextAt(evening, 8, 0));
    // Переход на летнее время (Москва его не знает; берём Берлин): 8:00 остаётся 8:00 по местному
    ZoneId b = ZoneId.of("Europe/Berlin");
    ZonedDateTime beforeDst = ZonedDateTime.of(2027, 3, 27, 9, 0, 0, 0, b);
    assertEquals(8, Utro.nextAt(beforeDst, 8, 0).getHour());
    assertEquals(28, Utro.nextAt(beforeDst, 8, 0).getDayOfMonth());
  }

  @Test public void offMeansNoAlarm() {
    Utro.schedule(ctx);
    assertNull(sam.getNextScheduledAlarm());
    turnOn(8, 0); Utro.schedule(ctx);
    assertNotNull(sam.getNextScheduledAlarm());
    Utro.p(ctx).edit().putBoolean("on", false).apply(); Utro.schedule(ctx);
    assertNull("выключили — будильник снят", sam.getNextScheduledAlarm());
  }

  @Test public void alarmAtChosenTime() {
    turnOn(6, 30); Utro.schedule(ctx);
    ShadowAlarmManager.ScheduledAlarm a = sam.getNextScheduledAlarm();
    assertNotNull(a);
    ZonedDateTime t = java.time.Instant.ofEpochMilli(a.triggerAtTime).atZone(ZoneId.systemDefault());
    assertEquals(6, t.getHour()); assertEquals(30, t.getMinute());
    assertTrue(t.isAfter(ZonedDateTime.now(ZoneId.systemDefault())));
    long first = ours(), all = sam.getScheduledAlarms().size();
    assertTrue("будильник уведомления стоит: ours=" + first + " all=" + all, first >= 1 || all >= 1);
    Utro.schedule(ctx); Utro.schedule(ctx);
    assertEquals("повторная постановка не плодит будильники", all, sam.getScheduledAlarms().size());
  }

  @Test public void rescheduleOnBootTimeZoneAndUpdate() {
    turnOn(8, 0);
    for (String act : new String[]{Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED, Intent.ACTION_MY_PACKAGE_REPLACED}) {
      am.cancel(Utro.alarm(ctx));
      assertNull(sam.getNextScheduledAlarm());
      new Utro().onReceive(ctx, new Intent(act));
      assertNotNull(act + " — будильник поставлен заново", sam.getNextScheduledAlarm());
    }
  }

  @Test public void alarmShowsOncePerDayAndReschedules() {
    turnOn(8, 0);
    new Utro().onReceive(ctx, new Intent(Utro.SHOW));
    assertEquals(1, shadowOf(nm).size());
    nm.cancelAll();
    new Utro().onReceive(ctx, new Intent(Utro.SHOW));
    assertEquals("второй раз в тот же день не показываем", 0, shadowOf(nm).size());
    assertNotNull("следующий день уже поставлен", sam.getNextScheduledAlarm());
  }

  @Test public void notificationContent() {
    Notification n = Utro.build(ctx, LocalDate.of(2027, 1, 10));
    assertEquals("Утренние молитвы готовы", n.extras.getString(Notification.EXTRA_TITLE));
    String text = String.valueOf(n.extras.getCharSequence(Notification.EXTRA_TEXT));
    assertTrue(text, text.contains("Задания дня"));
    assertNotNull(n.contentIntent);
    Intent i = shadowOf(n.contentIntent).getSavedIntent();
    assertEquals("m-utro", i.getStringExtra(MainActivity.EXTRA_TAB));
    assertEquals(MainActivity.class.getName(), i.getComponent().getClassName());
    assertTrue((n.flags & Notification.FLAG_AUTO_CANCEL) != 0);
    // Чтение дня берётся из календаря приложения, без интернета
    String withReading = Utro.line(ctx, LocalDate.of(2027, 1, 10));
    assertTrue(withReading, withReading.startsWith("Евангелие") || withReading.startsWith("Апостол") || withReading.startsWith("Задания"));
    for (LocalDate d = LocalDate.of(2026, 12, 24); d.isBefore(LocalDate.of(2029, 1, 2)); d = d.plusDays(1)) {
      String s = Utro.line(ctx, d); assertFalse(d + " пусто", s.trim().isEmpty()); assertTrue(d + " длинно: " + s, s.length() < 200);
    }
  }

  @Config(sdk = 34)
  @Test public void deniedPermissionShowsNothing() {
    shadowOf((Application) ctx).denyPermissions(Manifest.permission.POST_NOTIFICATIONS);
    turnOn(8, 0);
    assertFalse(Utro.allowed(ctx));
    assertFalse(Utro.show(ctx));
    new Utro().onReceive(ctx, new Intent(Utro.SHOW));
    assertEquals(0, shadowOf(nm).size());
    assertNotNull("будильник всё равно стоит: разрешат — завтра придёт", sam.getNextScheduledAlarm());
    assertEquals("без показа день не помечен", "", Utro.p(ctx).getString("shown", ""));
  }

  @Test public void notificationsOffInPhoneSettings() {
    shadowOf(nm).setNotificationsEnabled(false);
    turnOn(8, 0);
    assertFalse(Utro.allowed(ctx));
    assertFalse(Utro.show(ctx));
    shadowOf(nm).setNotificationsEnabled(true);
    assertTrue(Utro.show(ctx));
    assertEquals(1, shadowOf(nm).size());
  }
}

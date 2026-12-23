package kz.molitvoslov.app;

import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import java.time.LocalDate;
import java.time.ZoneId;

/** Общие мелочи виджетов: сегодняшняя дата и открытие нужной вкладки приложения по нажатию. */
final class BaseWidget {
  private BaseWidget() {}
  static LocalDate today() { return LocalDate.now(ZoneId.systemDefault()); }
  static PendingIntent open(Context ctx, String tab, int req) {
    Intent i = new Intent(ctx, MainActivity.class).putExtra(MainActivity.EXTRA_TAB, tab).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
    return PendingIntent.getActivity(ctx, req, i, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
  }
  static int pick(LocalDate d, int n) { return (int) Math.floorMod(d.toEpochDay(), (long) n); }
}

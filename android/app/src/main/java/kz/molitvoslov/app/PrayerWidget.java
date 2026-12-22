package kz.molitvoslov.app;

import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.view.View;
import android.widget.RemoteViews;
import java.time.LocalDate;

/** Виджет «Молитва дня» с кнопкой «Аминь»: отметка, что молитва сегодня прочитана. */
public class PrayerWidget extends BaseWidget {
  static final String AMEN = "kz.molitvoslov.app.AMEN";
  static final String PREFS = "widgets", KEY = "amen_day";

  static boolean prayedToday(Context ctx, LocalDate d) {
    return ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getLong(KEY, Long.MIN_VALUE) == d.toEpochDay();
  }

  @Override public void onReceive(Context ctx, Intent intent) {
    if (AMEN.equals(intent.getAction())) {
      LocalDate d = today();
      boolean was = prayedToday(ctx, d);
      ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putLong(KEY, was ? Long.MIN_VALUE : d.toEpochDay()).apply();
      updateAll(ctx);
      return;
    }
    super.onReceive(ctx, intent);
  }

  @Override RemoteViews build(Context ctx, int size, LocalDate d, int w, int h) {
    String[] p = Texts.PRAYERS[pick(d, Texts.PRAYERS.length)];
    boolean done = prayedToday(ctx, d);
    RemoteViews v = new RemoteViews(ctx.getPackageName(), layout(size));
    v.setInt(R.id.root, "setBackgroundResource", R.drawable.bg_prayer);
    v.setTextViewText(R.id.label, "МОЛИТВА ДНЯ · " + Cal.dm(d).toUpperCase());
    int cap = capacity(textW(size, w), textH(size, h, true), size == LARGE ? 14 : size == MEDIUM ? 12 : 11);
    String text = p[1].length() <= cap ? p[1] : cap >= 30 ? cut(p[1], cap) : p[0];
    boolean titleOnly = text.equals(p[0]);
    v.setTextViewText(R.id.text, text);
    v.setTextViewText(R.id.src, p[0]);
    v.setViewVisibility(R.id.src, size == SMALL || titleOnly ? View.GONE : View.VISIBLE);
    v.setViewVisibility(R.id.amen, View.VISIBLE);
    v.setTextViewText(R.id.amen, done ? "✓ Аминь" : "✦ Аминь");
    v.setTextColor(R.id.amen, done ? 0xFF1A120A : 0xFFF3EADC);
    v.setInt(R.id.amen, "setBackgroundResource", done ? R.drawable.pill_done : R.drawable.pill);
    v.setContentDescription(R.id.amen, done ? "Молитва прочитана сегодня. Нажмите, чтобы снять отметку" : "Аминь: отметить, что молитва прочитана");
    Intent amen = new Intent(ctx, PrayerWidget.class).setAction(AMEN);
    v.setOnClickPendingIntent(R.id.amen, PendingIntent.getBroadcast(ctx, 2, amen, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT));
    v.setOnClickPendingIntent(R.id.root, open(ctx, "prayers", 10));
    return v;
  }
}

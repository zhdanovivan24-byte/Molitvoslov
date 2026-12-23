package kz.molitvoslov.app;

import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.graphics.Typeface;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.text.style.RelativeSizeSpan;
import android.text.style.StyleSpan;
import android.widget.RemoteViews;
import java.time.LocalDate;

/** Виджет «Молитва дня» в виде страницы старого молитвослова: заставка, красная буквица, кнопка «Аминь» с отметкой за день. */
public class PrayerWidget extends TxtWidget {
  static final String AMEN = "kz.molitvoslov.app.AMEN";
  static final String PREFS = "widgets", KEY = "amen_day";

  static boolean prayedToday(Context ctx, LocalDate d) {
    return ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getLong(KEY, Long.MIN_VALUE) == d.toEpochDay();
  }
  @Override public void onReceive(Context ctx, Intent intent) {
    if (AMEN.equals(intent.getAction())) {
      LocalDate d = BaseWidget.today(); boolean was = prayedToday(ctx, d);
      ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putLong(KEY, was ? Long.MIN_VALUE : d.toEpochDay()).apply();
      renderAll(ctx); return;
    }
    super.onReceive(ctx, intent);
  }
  @Override int code() { return 45; }
  @Override boolean amen() { return true; }
  @Override Look look() { Look k = new Look(); k.bg = R.drawable.bg_prayer; k.ink = 0xFF33271C; k.acc = 0xFF8A2F2B; k.art = 0; k.label = "Молитва дня"; k.tab = "prayers"; return k; }
  @Override String[][] items(boolean small) { String[][] r = new String[Texts.PRAYERS.length][]; for (int i = 0; i < r.length; i++) r[i] = new String[]{Texts.PRAYERS[i][1], Texts.PRAYERS[i][0]}; return r; }
  /** Красная буквица, как в молитвослове. */
  @Override CharSequence styled(String t) {
    SpannableString s = new SpannableString(t);
    s.setSpan(new ForegroundColorSpan(0xFFB0302A), 0, 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
    s.setSpan(new RelativeSizeSpan(1.45f), 0, 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
    s.setSpan(new StyleSpan(Typeface.BOLD), 0, 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
    return s;
  }
  @Override void extra(Context ctx, RemoteViews r, LocalDate d) {
    boolean done = prayedToday(ctx, d);
    r.setTextViewText(R.id.x_amen, done ? "✓ Аминь" : "✦ Аминь");
    r.setTextColor(R.id.x_amen, done ? 0xFFFFFFFF : 0xFF8A2F2B);
    r.setInt(R.id.x_amen, "setBackgroundResource", done ? R.drawable.pill_done : R.drawable.pill);
    r.setContentDescription(R.id.x_amen, done ? "Молитва прочитана сегодня. Нажмите, чтобы снять отметку" : "Аминь: отметить, что молитва прочитана");
    Intent amen = new Intent(ctx, PrayerWidget.class).setAction(AMEN);
    r.setOnClickPendingIntent(R.id.x_amen, PendingIntent.getBroadcast(ctx, 2, amen, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT));
  }
}

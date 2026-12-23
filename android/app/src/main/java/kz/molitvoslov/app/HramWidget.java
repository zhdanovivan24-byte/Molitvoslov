package kz.molitvoslov.app;

import android.content.Context;
import android.view.View;
import android.widget.RemoteViews;
import java.time.LocalDate;

/** Виджет «Храм»: храм по временам года (зимой ночь, снег и свет в окнах) и стих о доме Божием, новый каждый день. */
public class HramWidget extends Wid {
  /** Стихи дословно из Библии приложения (Синодальный перевод). */
  static final String[][] VERSES = {
    {"Пс 121:1", "Возрадовался я, когда сказали мне: «пойдем в дом Господень»."},
    {"Пс 83:2", "Как вожделенны жилища Твои, Господи сил!"},
    {"Пс 25:8", "Господи! возлюбил я обитель дома Твоего и место жилища славы Твоей."},
    {"Пс 92:5", "Откровения Твои несомненно верны. Дому Твоему, Господи, принадлежит святость на долгие дни."},
  };
  /** Время года по месяцу: 0 зима, 1 весна, 2 лето, 3 осень. */
  static int season(LocalDate d) { int m = d.getMonthValue(); return m == 12 || m <= 2 ? 0 : m <= 5 ? 1 : m <= 8 ? 2 : 3; }
  static final String[] NAME = {"Зима", "Весна", "Лето", "Осень"};
  static final int[] BG = {R.drawable.bg_h_zima, R.drawable.bg_h_vesna, R.drawable.bg_h_leto, R.drawable.bg_h_osen};
  static final int[] ART = {R.drawable.hram_zima, R.drawable.hram_vesna, R.drawable.hram_leto, R.drawable.hram_osen};
  static final int[] GROUND = {0xFFECF0FA, 0xFF84B25C, 0xFF969648, 0xFFB0703A};
  static final int[] INK = {0xFFF6EAD6, 0xFF33271C, 0xFF33271C, 0xFFF6EAD6};
  static final int[] ACC = {0xFFE7C27A, 0xFF8A2F2B, 0xFF8A2F2B, 0xFFFFDCA0};

  @Override int code() { return 31; }
  @Override RemoteViews build(Context ctx, boolean small, LocalDate d, int w, int h) {
    int s = season(d); String[] v = VERSES[(int) Math.floorMod(d.toEpochDay(), (long) VERSES.length)];
    RemoteViews r = new RemoteViews(ctx.getPackageName(), small ? R.layout.hram_small : R.layout.hram_wide);
    r.setInt(R.id.h_root, "setBackgroundResource", BG[s]);
    r.setImageViewResource(R.id.h_church, ART[s]);
    r.setInt(R.id.h_ground, "setBackgroundColor", GROUND[s]);
    r.setViewVisibility(R.id.h_stars, s == 0 ? View.VISIBLE : View.GONE);
    r.setTextViewText(R.id.h_label, small ? "Храм · " + NAME[s].toLowerCase() : "Лампада · храм");
    r.setTextViewText(R.id.h_text, v[1]); r.setTextViewText(R.id.h_ref, v[0]);
    r.setTextColor(R.id.h_text, INK[s]); r.setTextColor(R.id.h_label, ACC[s]); r.setTextColor(R.id.h_ref, ACC[s]);
    r.setOnClickPendingIntent(R.id.h_root, open(ctx, "bible", 32));
    return r;
  }
}

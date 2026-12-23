package kz.molitvoslov.app;

import android.content.Context;
import android.view.View;
import android.widget.RemoteViews;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Основа виджетов с текстом дня: «Молитва дня», «Стих дня», «Слово святых отцов». Текст всегда целиком: берём тот, что помещается. */
abstract class TxtWidget extends Wid {
  @Override boolean hasNext() { return false; }
  /** Вид: фон, цвета, рисунок (0 — заставка сверху, 1 — перо в углу, 2 — книга внизу). */
  static final class Look { int bg, ink, acc, art; String label, tab; }
  abstract Look look();
  /** Тексты: {текст, подпись внизу}. */
  /** Контекст текущей отрисовки: из него тексты читаются из файла данных. */
  Context ctx0;
  abstract String[][] items(boolean small);
  boolean amen() { return false; }
  CharSequence styled(String t) { return t; }
  void extra(Context ctx, RemoteViews r, LocalDate d) {}

  @Override RemoteViews build(Context ctx, boolean small, LocalDate d, int w, int h) {
    ctx0 = ctx;
    Look k = look(); Fit f = new Fit(ctx);
    RemoteViews r = new RemoteViews(ctx.getPackageName(), small ? R.layout.txt_small : R.layout.txt_wide);
    r.setInt(R.id.x_root, "setBackgroundResource", k.bg);
    r.setTextViewText(R.id.x_label, k.label);
    r.setTextColor(R.id.x_label, k.acc); r.setTextColor(R.id.x_text, k.ink); r.setTextColor(R.id.x_src, k.acc);
    int pl = small ? 14 : 18, pt = small ? 14 : 16, pb = small ? 12 : 14, top = 0, corner = small ? 34 : 44, book = small ? 40 : 52;
    r.setViewVisibility(R.id.x_top, k.art == 0 ? View.VISIBLE : View.GONE);
    r.setViewVisibility(R.id.x_corner, k.art == 1 ? View.VISIBLE : View.GONE);
    r.setViewVisibility(R.id.x_book, k.art == 2 ? View.VISIBLE : View.GONE);
    if (k.art == 0) top = small ? 18 : 20;
    r.setViewPadding(R.id.x_col, (int) f.px(pl), (int) f.px(pt + top), (int) f.px(pl), (int) f.px(pb));
    r.setViewPadding(R.id.x_label, 0, 0, k.art == 1 ? (int) f.px(corner - 4) : 0, 0);
    r.setViewPadding(R.id.x_src, 0, 0, k.art == 2 ? (int) f.px(book + 4) : 0, 0);
    // Поле текста: ширина без отступов, высота без подписи сверху и строки снизу (30dp)
    float bw = w - 2 * pl, bh = h - pt - top - pb - 16 - 4 - 4 - 30;
    float mx = small ? 15 : h >= 250 ? 24 : 20, mn = small ? 10.5f : 12;
    String[][] all = items(small); List<String[]> ok = new ArrayList<>(); List<Float> sz = new ArrayList<>();
    for (String[] x : all) { float s = f.best(styled(x[0]), bw, bh, mx, mn, true, false, 2, 99); if (s > 0) { ok.add(x); sz.add(s); } }
    String[] x; float s;
    if (ok.isEmpty()) { // ни один не помещается целиком на таком малом месте: самый короткий самым мелким кеглем
      x = all[0]; for (String[] y : all) if (y[0].length() < x[0].length()) x = y; s = 9;
    } else { int i = BaseWidget.pick(d, ok.size()); x = ok.get(i); s = sz.get(i); }
    r.setTextViewText(R.id.x_text, styled(x[0])); sp(r, R.id.x_text, s);
    r.setTextViewText(R.id.x_src, x[1]);
    r.setViewVisibility(R.id.x_amen, amen() ? View.VISIBLE : View.GONE);
    r.setViewVisibility(R.id.x_src, amen() && small ? View.INVISIBLE : View.VISIBLE);
    extra(ctx, r, d);
    r.setOnClickPendingIntent(R.id.x_root, open(ctx, k.tab, code() + 1));
    return r;
  }
}

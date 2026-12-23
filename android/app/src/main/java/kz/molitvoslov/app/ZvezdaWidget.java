package kz.molitvoslov.app;

import android.content.Context;
import android.view.View;
import android.widget.RemoteViews;
import java.time.LocalDate;

/** Виджет «До праздника»: сколько дней до ближайшего великого праздника и какой идёт день поста. */
public class ZvezdaWidget extends Wid {
  @Override int code() { return 33; }
  @Override RemoteViews build(Context ctx, boolean small, LocalDate d, int w, int h) {
    Object[] c = WidgetLogic.countdown(d); String name = (String) c[0]; LocalDate at = (LocalDate) c[1]; long n = (Long) c[2];
    RemoteViews r = new RemoteViews(ctx.getPackageName(), small ? R.layout.zvezda_small : R.layout.zvezda_wide);
    if (n == 0) {
      r.setTextViewText(R.id.c_label, "Праздник");
      r.setViewVisibility(R.id.c_num, View.GONE);
      r.setTextViewText(R.id.c_word, "Сегодня");
      r.setTextViewText(R.id.c_name, WidgetLogic.nom(name));
    } else {
      r.setTextViewText(R.id.c_label, small ? "Скоро праздник" : "Лампада · скоро праздник");
      r.setViewVisibility(R.id.c_num, View.VISIBLE);
      r.setTextViewText(R.id.c_num, String.valueOf(n));
      r.setTextViewText(R.id.c_word, WidgetLogic.dayWord(n) + " до");
      r.setTextViewText(R.id.c_name, WidgetLogic.gen(name));
    }
    r.setTextViewText(R.id.c_date, Cal.dm(at));
    // Название праздника целиком: подбираем кегль под оставшееся место
    Fit f = new Fit(ctx); String nm = n == 0 ? WidgetLogic.nom(name) : WidgetLogic.gen(name); boolean fast = !small && WidgetLogic.fastDay(d) != null;
    float bw, bh;
    if (small) { float row = n == 0 ? 22 : f.measure(String.valueOf(n), 400, 40, true, false, 0)[0]; bw = w - 28; bh = h - 28 - 16 - row - 2 - 16; }
    else { float nw = n == 0 ? 0 : f.width(String.valueOf(n), 52, true, false); bw = w - 32 - nw - 12 - 46; bh = h - 30 - 16 - 4 - (fast ? 28 : 0) - 18 - 16; }
    float q = f.best(nm, bw, bh, small ? 14 : 17, 9.5f, false, false, 0, small ? 3 : 2);
    sp(r, R.id.c_name, q > 0 ? q : 9.5f);
    if (!small) {
      Object[] f = WidgetLogic.fastDay(d);
      if (f == null) { r.setViewVisibility(R.id.c_fast, View.GONE); r.setViewVisibility(R.id.c_bar, View.GONE); }
      else {
        long k = (Long) f[1], all = (Long) f[2];
        r.setViewVisibility(R.id.c_fast, View.VISIBLE); r.setViewVisibility(R.id.c_bar, View.VISIBLE);
        r.setTextViewText(R.id.c_fast, f[0] + ": " + k + "-й день из " + all);
        r.setProgressBar(R.id.c_bar, (int) all, (int) k, false);
      }
    }
    r.setOnClickPendingIntent(R.id.c_root, open(ctx, "calendar", 34));
    return r;
  }
}

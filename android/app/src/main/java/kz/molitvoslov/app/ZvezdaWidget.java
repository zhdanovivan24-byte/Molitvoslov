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

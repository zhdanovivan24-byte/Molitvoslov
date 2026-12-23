package kz.molitvoslov.app;

import android.content.Context;
import android.widget.RemoteViews;
import java.time.LocalDate;

/** Виджет «Сегодня»: число, день недели, старый стиль, праздник и память святых по календарю приложения, пост. */
public class SegodnyaWidget extends Wid {
  @Override int code() { return 35; }
  @Override RemoteViews build(Context ctx, boolean small, LocalDate d, int w, int h) {
    LocalDate old = d.minusDays(13);
    RemoteViews r = new RemoteViews(ctx.getPackageName(), small ? R.layout.segodnya_small : R.layout.segodnya_wide);
    String wd = Cal.WD[d.getDayOfWeek().getValue() - 1];
    r.setTextViewText(R.id.t_num, String.valueOf(d.getDayOfMonth()));
    r.setTextViewText(R.id.t_wd, wd);
    r.setTextViewText(R.id.t_mon, Cal.MON[d.getMonthValue() - 1]);
    r.setTextViewText(R.id.t_old, small ? "ст. ст. " + old.getDayOfMonth() + " " + Cal.MON[old.getMonthValue() - 1] : "По старому стилю " + Cal.dm(old));
    Fit f = new Fit(ctx); String fast = (String) Cal.fast(d)[1];
    // Пост: строка под памятью; память дня целиком, кегль по месту. Не помещается вся — берём первую память дня.
    float bw = small ? w - 28 : w - 96 - 1 - 30;
    float fastH = f.measure(fast, bw, small ? 10 : 12, false, true, 0)[0];
    float row = small ? Math.max(45, f.measure(String.valueOf(d.getDayOfMonth()), 400, 36, true, false, 0)[0]) : 0;
    float bh = small ? h - 24 - row - 4 - 4 - fastH : h - 28 - 16 - 4 - 4 - fastH;
    float mx = small ? 14 : h >= 250 ? 22 : 17, mn = 9.5f;
    String all = WidgetLogic.saints(d); if (all.isEmpty()) all = "Памяти дня — в календаре приложения";
    String first = all.split("; ")[0];
    float q = f.best(all, bw, bh, mx, mn, true, false, 2, 99); String text = all;
    if (q < 0) { q = f.best(first, bw, bh, mx, 9, true, false, 2, 99); text = first; }
    boolean showFast = true;
    // Совсем тесно (узкий экран, длинная память): строку поста убираем, память остаётся целиком
    if (q < 0) { showFast = false; q = f.best(first, bw, bh + fastH + 4, mx, 8.5f, true, false, 2, 99); }
    if (q < 0) q = 8.5f;
    r.setTextViewText(R.id.t_saint, text); sp(r, R.id.t_saint, q);
    r.setTextViewText(R.id.t_fast, fast); r.setViewVisibility(R.id.t_fast, showFast ? android.view.View.VISIBLE : android.view.View.GONE);
    r.setOnClickPendingIntent(R.id.t_root, open(ctx, "calendar", 36));
    return r;
  }
}

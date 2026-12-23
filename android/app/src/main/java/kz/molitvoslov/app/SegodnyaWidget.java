package kz.molitvoslov.app;

import android.content.Context;
import android.view.View;
import android.widget.RemoteViews;
import java.time.LocalDate;

/** Виджет «Сегодня»: число, день недели и старый стиль всегда; утром память святых дня, днём чтение дня,
 *  вечером чья память завтра или праздник. Нет данных на день — память святых. Нажатие открывает то, что видно. */
public class SegodnyaWidget extends Wid {
  @Override int code() { return 35; }
  /** Куда ведёт нажатие в последней отрисовке (для проверки в сборке). */
  static String LAST_TAB;
  /** Память дня: по календарю приложения, иначе по встроенному месяцеслову; null — нет ничего. */
  static java.util.List<String> mem(Context ctx, LocalDate d) {
    java.util.List<String> a = Chten.saints(ctx, d); if (a != null) return a;
    String s = WidgetLogic.saints(d); return s.isEmpty() ? null : new java.util.ArrayList<>(java.util.Arrays.asList(s.split("; ")));
  }
  static String ymd(LocalDate d) { return d.toString().replace("-", ""); }
  @Override RemoteViews build(Context ctx, boolean small, LocalDate d, int w, int h) {
    LocalDate old = d.minusDays(13);
    RemoteViews r = new RemoteViews(ctx.getPackageName(), small ? R.layout.segodnya_small : R.layout.segodnya_wide);
    String wd = Cal.WD[d.getDayOfWeek().getValue() - 1];
    r.setTextViewText(R.id.t_num, String.valueOf(d.getDayOfMonth()));
    r.setTextViewText(R.id.t_wd, wd);
    r.setTextViewText(R.id.t_mon, Cal.MON[d.getMonthValue() - 1]);
    r.setTextViewText(R.id.t_old, small ? "ст. ст. " + old.getDayOfMonth() + " " + Cal.MON[old.getMonthValue() - 1] : "По старому стилю " + Cal.dm(old));
    Fit f = new Fit(ctx); String fast = (String) Cal.fast(d)[1];
    int slot = WidgetLogic.slot(hour());
    // Что показать: 0 святые дня, 1 чтение дня, 2 завтра. Список частей: текст берём из первых, сколько поместится.
    String lab = null, tab = "calendar"; java.util.List<String> parts = null;
    if (slot == 1) {
      Object[] c = Chten.main(ctx, d);
      if (c != null) {
        lab = "Чтение дня"; parts = new java.util.ArrayList<>(); parts.add((String) c[0]); if (!((String) c[1]).isEmpty()) parts.add((String) c[1]);
        tab = (int) c[3] >= 0 ? "chtenie-" + ymd(d) + "-" + c[2] + "-" + c[3] : "calendar-" + ymd(d);
      }
    } else if (slot == 2) {
      LocalDate t = d.plusDays(1); java.util.List<String> z = mem(ctx, t);
      if (z != null) { lab = "Завтра, " + Cal.dm(t); parts = z; tab = "calendar-" + ymd(t); }
    }
    if (parts == null) { parts = mem(ctx, d); if (parts == null) { parts = new java.util.ArrayList<>(); parts.add("Памяти дня — в календаре приложения"); } }
    String sep = slot == 1 && lab != null ? "\n" : "; ";
    // Пост: строка под текстом; кегль по месту.
    float bw = small ? w - 28 : w - 96 - 1 - 30;
    float fastH = f.measure(fast, bw, small ? 10 : 12, false, true, 0)[0];
    float labH = lab == null ? 0 : (small ? 14 : 16) + 4;
    float row = small ? Math.max(45, f.measure(String.valueOf(d.getDayOfMonth()), 400, 36, true, false, 0)[0]) : 0;
    float bh = (small ? h - 24 - row - 4 - 4 - fastH : h - 28 - 16 - 4 - 4 - fastH) - labH;
    float mx = small ? 14 : h >= 250 ? 22 : 17, mn = 9.5f;
    float q = -1; String text = parts.get(0);
    for (int k = parts.size(); k >= 1 && q < 0; k--) { String t = String.join(sep, parts.subList(0, k)); q = f.best(t, bw, bh, mx, k == 1 ? 9 : mn, true, false, 2, 99); if (q > 0) text = t; }
    boolean showFast = true;
    // Совсем тесно (узкий экран, длинное имя): строку поста убираем, первая часть остаётся целиком
    if (q < 0) { showFast = false; q = f.best(text, bw, bh + fastH + 4, mx, 8.5f, true, false, 2, 99); }
    if (q < 0) q = 8.5f;
    r.setTextViewText(R.id.t_lab, lab == null ? "" : lab); r.setViewVisibility(R.id.t_lab, lab == null ? View.GONE : View.VISIBLE);
    r.setTextViewText(R.id.t_saint, text); sp(r, R.id.t_saint, q);
    r.setTextViewText(R.id.t_fast, fast); r.setViewVisibility(R.id.t_fast, showFast ? View.VISIBLE : View.GONE);
    LAST_TAB = tab; r.setOnClickPendingIntent(R.id.t_root, open(ctx, tab, 36));
    return r;
  }
}

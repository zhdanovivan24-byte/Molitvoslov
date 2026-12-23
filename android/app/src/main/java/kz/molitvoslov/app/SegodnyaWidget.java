package kz.molitvoslov.app;

import android.content.Context;
import android.view.View;
import android.widget.RemoteViews;
import java.time.LocalDate;

/** Виджет «Сегодня»: число, день недели и старый стиль всегда; каждый час по очереди память святых дня, чтение дня,
 *  мера поста (в постные дни) и чья память завтра. Чего нет на день, то пропускается. «›» — сразу следующее; нажатие открывает то, что видно. */
public class SegodnyaWidget extends Wid {
  @Override int code() { return 35; }
  /** Куда ведёт нажатие в последней отрисовке (для проверки в сборке). */
  static String LAST_TAB;
  /** Память дня: по календарю приложения, иначе по краткому месяцеслову из data/vidzhety.json, иначе по встроенному; null — нет ничего. */
  static java.util.List<String> mem(Context ctx, LocalDate d) {
    java.util.List<String> a = Chten.saints(ctx, d); if (a != null) return a;
    java.util.List<String[]> b = WText.svyatye(ctx, d); // данные календаря кончились — краткий месяцеслов на любой год
    if (b != null) { java.util.List<String> o = new java.util.ArrayList<>(); for (String[] x : b) o.add(x[0]); return o; }
    String s = WidgetLogic.saints(d); return s.isEmpty() ? null : new java.util.ArrayList<>(java.util.Arrays.asList(s.split("; ")));
  }
  /** Мера поста на день из раздела «Пост»: {мера, пояснение} или null (не постный день или данных нет). */
  static String[] mera(Context ctx, LocalDate d) {
    try { org.json.JSONObject x = Post.read(ctx, "post-dni").getJSONObject("days").optJSONObject(d.toString());
      if (x == null || Post.str(x, "m").isEmpty()) return null;
      return new String[]{Post.str(x, "m"), Post.str(x, "mt")};
    } catch (Exception e) { return null; }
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
    // Очередь: святые, чтение дня, мера поста, завтра. Номер — час дня плюс нажатия «›».
    java.util.List<Object[]> Q = new java.util.ArrayList<>();
    java.util.List<String> sv = mem(ctx, d);
    if (sv == null) { sv = new java.util.ArrayList<>(); sv.add("Памяти дня — в календаре приложения"); }
    Q.add(new Object[]{null, sv, "calendar", "; "});
    Object[] c = Chten.main(ctx, d);
    if (c != null) { java.util.List<String> p = new java.util.ArrayList<>(); p.add((String) c[0]); if (!((String) c[1]).isEmpty()) p.add((String) c[1]);
      Q.add(new Object[]{"Чтение дня", p, (int) c[3] >= 0 ? "chtenie-" + ymd(d) + "-" + c[2] + "-" + c[3] : "calendar-" + ymd(d), "\n"}); }
    String[] me = mera(ctx, d);
    if (me != null) { java.util.List<String> p = new java.util.ArrayList<>(); p.add(me[0]); if (!me[1].isEmpty()) p.add(me[1]); Q.add(new Object[]{"Пища сегодня", p, "post", "\n"}); }
    LocalDate tm = d.plusDays(1); java.util.List<String> z = mem(ctx, tm);
    if (z != null) Q.add(new Object[]{"Завтра, " + Cal.dm(tm), z, "calendar-" + ymd(tm), "; "});
    Object[] cur = Q.get(Math.floorMod(hourIndex() + step, Q.size()));
    String lab = (String) cur[0], tab = (String) cur[2];
    @SuppressWarnings("unchecked") java.util.List<String> parts = (java.util.List<String>) cur[1];
    String sep = (String) cur[3];
    // Пост: строка под текстом; кегль по месту.
    float bw = small ? w - 28 : w - 96 - 1 - 30;
    float fastH = Math.max(small ? 34 : 36, f.measure(fast, bw - 42, small ? 10 : 12, false, true, 0)[0]);
    float labH = lab == null ? 0 : (small ? 14 : 16) + 4;
    float row = small ? Math.max(45, f.measure(String.valueOf(d.getDayOfMonth()), 400, 36, true, false, 0)[0]) : 0;
    float bh = (small ? h - 24 - row - 4 - 4 - fastH : h - 28 - 16 - 4 - 4 - fastH) - labH;
    float mx = small ? 14 : h >= 250 ? 22 : 17, mn = 9.5f;
    float q = -1; String text = parts.get(0);
    for (int k = parts.size(); k >= 1 && q < 0; k--) { String t = String.join(sep, parts.subList(0, k)); q = f.best(t, bw, bh, mx, k == 1 ? 9 : mn, true, false, 2, 99); if (q > 0) text = t; }
    boolean showFast = true;
    // Совсем тесно (узкий экран, длинное имя): строку поста убираем, первая часть остаётся целиком
    if (q < 0) { showFast = false; q = f.best(text, bw, bh + fastH - (small ? 34 : 36), mx, 8.5f, true, false, 2, 99); }
    if (q < 0) q = 8.5f;
    r.setTextViewText(R.id.t_lab, lab == null ? "" : lab); r.setViewVisibility(R.id.t_lab, lab == null ? View.GONE : View.VISIBLE);
    r.setTextViewText(R.id.t_saint, text); sp(r, R.id.t_saint, q);
    r.setTextViewText(R.id.t_fast, fast); r.setViewVisibility(R.id.t_fast, showFast ? View.VISIBLE : View.INVISIBLE);
    LAST_TAB = tab; r.setOnClickPendingIntent(R.id.t_root, open(ctx, tab, 36));
    return r;
  }
}

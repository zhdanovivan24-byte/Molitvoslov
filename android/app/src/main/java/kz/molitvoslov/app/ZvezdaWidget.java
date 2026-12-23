package kz.molitvoslov.app;

import android.content.Context;
import android.view.View;
import android.widget.RemoteViews;
import java.time.LocalDate;
import java.time.LocalTime;
import org.json.JSONArray;
import org.json.JSONObject;

/** Виджет «До праздника»: сколько дней до ближайшего великого праздника. Нижняя строка (широкий): утром день поста, днём факт о празднике, вечером стих. */
public class ZvezdaWidget extends Wid {
  @Override int code() { return 33; }

  /** Строка дня: {текст, источник или null}. Нет данных к празднику — null. */
  static String[] about(Context ctx, String feast, LocalDate d, int slot) {
    try {
      JSONObject p = Post.read(ctx, "post-prazdniki").getJSONObject("items").optJSONObject(feast);
      if (p == null) return null;
      JSONArray a = p.getJSONArray(slot == 1 ? "fakty" : "stihi");
      if (a.length() == 0) return null;
      JSONObject x = a.getJSONObject((int) Math.floorMod(d.toEpochDay(), (long) a.length()));
      if (slot == 1) return new String[]{x.getString("x"), null};
      String r = x.optString("r", ""); if (r.isEmpty()) return null; // стих без подписи не показываем
      String t = x.getString("x");
      if (x.optBoolean("chast")) { // приведена часть стиха: многоточие на месте пропуска
        if (Character.isLowerCase(t.charAt(0))) t = "…" + t;
        if (!t.matches(".*[.!?…»]$")) t = t + "…";
      }
      return new String[]{t, r};
    } catch (Exception e) { return null; }
  }

  @Override RemoteViews build(Context ctx, boolean small, LocalDate d, int w, int h) {
    Object[] c = WidgetLogic.countdown(d); String name = (String) c[0]; LocalDate at = (LocalDate) c[1]; long n = (Long) c[2];
    RemoteViews r = new RemoteViews(ctx.getPackageName(), small ? R.layout.zvezda_small : R.layout.zvezda_wide);
    if (n == 0) {
      r.setTextViewText(R.id.c_label, "Праздник");
      r.setViewVisibility(R.id.c_num, View.GONE);
      r.setTextViewText(R.id.c_word, "Сегодня");
    } else {
      r.setTextViewText(R.id.c_label, small ? "Скоро праздник" : "Лампада · скоро праздник");
      r.setViewVisibility(R.id.c_num, View.VISIBLE);
      r.setTextViewText(R.id.c_num, String.valueOf(n));
      r.setTextViewText(R.id.c_word, WidgetLogic.dayWord(n) + " до");
    }
    String nm = n == 0 ? WidgetLogic.nom(name) : WidgetLogic.gen(name);
    r.setTextViewText(R.id.c_name, nm);
    r.setTextViewText(R.id.c_date, Cal.dm(at));
    Fit ft = new Fit(ctx);
    float bottom = 0;
    if (!small) {
      // Нижняя строка: утром день поста с полоской, днём факт о празднике, вечером стих. Нет данных — день поста, как раньше.
      int slot = WidgetLogic.slot(LocalTime.now().getHour());
      Object[] f = WidgetLogic.fastDay(d);
      String[] ab = slot == 0 ? null : about(ctx, name, d, slot);
      float bw = w - 32;
      if (ab != null) {
        String t = ab[1] == null ? ab[0] : ab[0] + " — " + ab[1];
        float q = ft.best(t, bw, 34, 12, 9.5f, false, false, 0, 2);
        if (q < 0) { ab = null; }
        else {
          r.setViewVisibility(R.id.c_fast, View.VISIBLE); r.setViewVisibility(R.id.c_bar, View.GONE);
          r.setTextViewText(R.id.c_fast, t); sp(r, R.id.c_fast, q); r.setInt(R.id.c_fast, "setMaxLines", 2);
          bottom = ft.measure(t, bw, q, false, false, 0)[0] + 4;
        }
      }
      if (ab == null) {
        if (f == null) { r.setViewVisibility(R.id.c_fast, View.GONE); r.setViewVisibility(R.id.c_bar, View.GONE); }
        else {
          long k = (Long) f[1], all = (Long) f[2];
          r.setViewVisibility(R.id.c_fast, View.VISIBLE); r.setViewVisibility(R.id.c_bar, View.VISIBLE);
          r.setTextViewText(R.id.c_fast, f[0] + ": " + k + "-й день из " + all); sp(r, R.id.c_fast, 11); r.setInt(R.id.c_fast, "setMaxLines", 1);
          r.setProgressBar(R.id.c_bar, (int) all, (int) k, false);
          bottom = 28;
        }
      }
    }
    // Название праздника целиком: кегль по оставшемуся месту
    float bw, bh;
    if (small) { float row = n == 0 ? 22 : ft.measure(String.valueOf(n), 400, 40, true, false, 0)[0]; bw = w - 28; bh = h - 28 - 16 - row - 2 - 16; }
    else { float nw = n == 0 ? 0 : ft.width(String.valueOf(n), 52, true, false); bw = w - 32 - nw - 12 - 46; bh = h - 30 - 16 - 4 - bottom - 18 - 16; }
    float q = ft.best(nm, bw, bh, small ? 14 : 17, 9.5f, false, false, 0, small ? 3 : 2);
    sp(r, R.id.c_name, q > 0 ? q : 9.5f);
    r.setOnClickPendingIntent(R.id.c_root, open(ctx, "calendar", 34));
    return r;
  }
}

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

  /** Нижняя строка: всё к празднику из post-prazdniki.json — факты, затем стихи (с подписью). Нет данных — пусто. */
  static java.util.List<String> about(Context ctx, String feast) {
    java.util.List<String> out = new java.util.ArrayList<>();
    try {
      JSONObject p = Post.read(ctx, "post-prazdniki").getJSONObject("items").optJSONObject(feast);
      if (p == null) return out;
      JSONArray a = p.optJSONArray("fakty");
      for (int i = 0; a != null && i < a.length(); i++) out.add(a.getJSONObject(i).getString("x"));
      a = p.optJSONArray("stihi");
      for (int i = 0; a != null && i < a.length(); i++) {
        JSONObject x = a.getJSONObject(i); String r = x.optString("r", ""); if (r.isEmpty()) continue; // стих без подписи не показываем
        String t = x.getString("x");
        if (x.optBoolean("chast")) { // приведена часть стиха: многоточие на месте пропуска
          if (Character.isLowerCase(t.charAt(0))) t = "…" + t;
          if (!t.matches(".*[.!?…»]$")) t = t + "…";
        }
        out.add(t + " — " + r);
      }
    } catch (Exception e) { }
    return out;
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
        Fit ft = new Fit(ctx);
    float bottom = 0;
    Object[] f = WidgetLogic.fastDay(d);
    if (small) {
      // Малый: дата праздника; «›» показывает день поста (если пост идёт)
      String[] Q = f == null ? new String[]{Cal.dm(at)} : new String[]{Cal.dm(at), f[0] + ": " + f[1] + "-й день из " + f[2]};
      String t = Q[Math.floorMod(step, Q.length)];
      float q = ft.best(t, w - 28 - 52, 38, 11, 8.5f, false, true, 0, 2);
      r.setTextViewText(R.id.c_date, t); sp(r, R.id.c_date, q > 0 ? q : 8.5f);
    } else {
      // Широкий: счёт одним блоком сверху, главное — факт, стих или день поста крупно (каждый час и по стрелке «›»)
      // Шапка одной строкой-блоком: «15 | дней до Рождества Христова, 7 января»; подпись сверху не нужна
      r.setViewVisibility(R.id.c_label, View.GONE); r.setViewVisibility(R.id.c_word, View.GONE); r.setViewVisibility(R.id.c_date, View.GONE);
      String hd = (n == 0 ? "Сегодня " + nm : WidgetLogic.dayWord(n) + " до " + nm) + ", " + Cal.dm(at);
      r.setTextViewText(R.id.c_name, hd);
      float nw = n == 0 ? 0 : ft.width(String.valueOf(n), 36, true, false);
      float hb = w - 32 - nw - 10 - 64;
      float nq = ft.best(hd, hb, 44, 15, 10, false, true, 0, 2); if (nq < 0) nq = 10;
      sp(r, R.id.c_name, nq);
      float head = Math.max(n == 0 ? 0 : ft.line(36, true, false), ft.measure(hd, hb, nq, false, true, 0)[0]) + 2;
      float bw = w - 32 - 50, room = h - 12 - 12 - head - 6;
      java.util.List<Object[]> Q = new java.util.ArrayList<>();
      if (f != null) { String t = f[0] + ": " + f[1] + "-й день из " + f[2]; float q = ft.best(t, bw, room - 10, 16, 10, true, false, 2, 3); if (q > 0) Q.add(new Object[]{t, q, true}); }
      for (String t : about(ctx, name)) { float q = ft.best(t, bw, room, 17, 11, true, false, 2, 99); if (q > 0) Q.add(new Object[]{t, q, false}); }
      if (Q.isEmpty()) { r.setViewVisibility(R.id.c_fast, View.INVISIBLE); r.setViewVisibility(R.id.c_bar, View.GONE); }
      else {
        Object[] c0 = Q.get(Math.floorMod(hourIndex() + step, Q.size())); String t = (String) c0[0];
        r.setViewVisibility(R.id.c_fast, View.VISIBLE); r.setTextViewText(R.id.c_fast, t); sp(r, R.id.c_fast, (Float) c0[1]);
        if ((Boolean) c0[2]) { long k = (Long) f[1], all = (Long) f[2]; r.setViewVisibility(R.id.c_bar, View.VISIBLE); r.setProgressBar(R.id.c_bar, (int) all, (int) k, false); }
        else r.setViewVisibility(R.id.c_bar, View.GONE);
      }
      r.setOnClickPendingIntent(R.id.c_root, open(ctx, "calendar", 34));
      return r;
    }
    // Название праздника целиком: кегль по оставшемуся месту
    float bw, bh;
    if (small) { float row = n == 0 ? 22 : ft.measure(String.valueOf(n), 400, 40, true, false, 0)[0]; bw = w - 28; bh = h - 28 - 16 - row - 2 - 38 - 8; }
    else { float nw = n == 0 ? 0 : ft.width(String.valueOf(n), 52, true, false); bw = w - 32 - nw - 12 - 46; bh = h - 16 - 14 - 16 - 4 - bottom - 40; }
    float q = ft.best(nm, bw, bh, small ? 14 : 17, 9.5f, false, false, 0, small ? 3 : 2);
    sp(r, R.id.c_name, q > 0 ? q : 9.5f);
    r.setOnClickPendingIntent(R.id.c_root, open(ctx, "calendar", 34));
    return r;
  }
}

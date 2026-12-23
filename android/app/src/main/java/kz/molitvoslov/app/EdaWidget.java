package kz.molitvoslov.app;

import android.content.Context;
import android.view.View;
import android.widget.RemoteViews;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.Iterator;
import org.json.JSONArray;
import org.json.JSONObject;

/** Виджет «Что готовить»: в пост утром завтрак, днём обед, вечером ужин по мере дня; нажатие открывает видимый рецепт. Без поста — факт о посте и сколько дней до него. */
public class EdaWidget extends Wid {
  static final String[] MEAL = {"Завтрак", "Обед", "Ужин"};
  static final String[] KEY = {"z", "o", "u"};
  @Override int code() { return 49; }
  @Override RemoteViews build(Context ctx, boolean small, LocalDate d, int w, int h) {
    RemoteViews r = new RemoteViews(ctx.getPackageName(), small ? R.layout.eda_small : R.layout.eda_wide);
    Fit f = new Fit(ctx);
    try {
      JSONObject days = Post.read(ctx, "post-dni").getJSONObject("days");
      JSONObject x = days.optJSONObject(d.toString());
      int slot = WidgetLogic.slot(hour()), hr = Math.max(7, Math.min(22, hour()));
      String label, title, note = "", post = "", go, tab; JSONArray facts = null; int fi = 0;
      if (x != null) {
        JSONObject rec = Post.read(ctx, "post-recepty"), menu = x.optJSONObject("menu");
        JSONObject dish = x.optJSONObject("dish");
        // Трапеза по части дня; «›» листает блюда дня (завтрак, обед, ужин). Нет своей трапезы — блюдо дня и мера подробно.
        int m = Math.floorMod(slot + step, 3);
        String id = menu == null ? "" : Post.str(menu, KEY[m]);
        JSONObject rr = Post.recipe(rec, id);
        boolean own = rr != null;
        if (!own) rr = Post.recipe(rec, dish == null ? "" : Post.str(dish, "id"));
        String dname = rr == null ? Post.str(dish, "t") : small ? rr.optString("short", rr.getString("t")) : rr.getString("t");
        tab = rr == null ? "post-menu" : "post-" + rr.getString("id");
        post = Post.str(x, "name") + (x.isNull("n") || x.isNull("of") ? "" : ": " + x.getInt("n") + "-й день из " + x.getInt("of"));
        // Один час в каждой части дня (9, 14 и 20 часов) — факт о посте; блюдо остаётся в нижней строке и открывается нажатием
        if (step == 0 && (hr == 9 || hr == 14 || hr == 20)) {
          JSONArray fk = Post.read(ctx, "post-fakty").getJSONArray("items");
          facts = fk; fi = (int) Math.floorMod(d.toEpochDay() * 3 + slot, (long) fk.length());
          label = "Знаете ли вы"; title = fk.getJSONObject(fi).getString("x");
          go = (own ? MEAL[m] : "Блюдо дня") + ": " + dname + " ›";
        } else {
          label = (own ? MEAL[m] : "Блюдо дня") + " · " + Post.str(x, "m");
          title = dname;
          if (!x.isNull("zam")) note = Post.str(x, "zam"); else if (!own) note = Post.str(x, "mt");
          go = "Рецепт ›";
        }
      } else {
        // Поста нет: факт о посте каждый час и сколько дней до ближайшего постного дня
        JSONArray fk = Post.read(ctx, "post-fakty").getJSONArray("items");
        facts = fk; fi = (int) Math.floorMod(d.toEpochDay() * 16 + hourIndex() + step, (long) fk.length());
        JSONObject fx = fk.getJSONObject(fi);
        LocalDate next = null;
        for (Iterator<String> it = days.keys(); it.hasNext(); ) { LocalDate t = LocalDate.parse(it.next()); if (t.isAfter(d) && (next == null || t.isBefore(next))) next = t; }
        label = "Поста нет"; title = fx.getString("x");
        long n = next == null ? -1 : ChronoUnit.DAYS.between(d, next);
        post = next == null ? "" : "Ближайший постный день: " + Cal.dm(next);
        go = n > 0 ? "До поста " + n + " " + WidgetLogic.dayWord(n) : "О посте ›"; tab = "post";
      }
      r.setTextViewText(R.id.e_label, label); r.setTextViewText(R.id.e_title, title); r.setTextViewText(R.id.e_go, go);
      { float gw = small ? w - 28 - 44 : w - 36 - 84, gq = f.best(go, gw, small ? 22 : 20, 12, 8.5f, false, true, 0, 1); sp(r, R.id.e_go, gq > 0 ? gq : 8.5f); }
      if (!small) r.setTextViewText(R.id.e_post, post);
      // Место под название и приписку: приписку меряем, остальное — названию (целиком, кегль по месту)
      float bw = small ? w - 28 : w - 36 - 80, nw = small ? w - 28 : w - 36 - 84;
      if (!small) bw = Math.min(bw, w - 36 - 44); // стрелка сверху справа: название ниже неё, но подпись трапезы — короче
      float noteH = note.isEmpty() ? 0 : f.measure(note, nw, small ? 10 : 11, false, false, 0)[0] + 2;
      float bh = small ? h - 26 - 16 - 4 - 32 - noteH : h - 30 - 16 - 16 - 4 - 20 - noteH;
      float q = f.best(title, bw, bh, small ? 16 : 20, 10, true, false, 2, 99);
      // Факт не помещается целиком — берём следующий, который помещается
      if (facts != null) for (int j = 1; j < facts.length() && q < 0; j++) {
        String t2 = facts.getJSONObject((fi + j) % facts.length()).getString("x"); float q2 = f.best(t2, bw, bh, small ? 16 : 20, 10, true, false, 2, 99);
        if (q2 > 0) { title = t2; q = q2; r.setTextViewText(R.id.e_title, title); }
      }
      if (q < 0 && !note.isEmpty()) { note = ""; noteH = 0; bh = small ? h - 78 : h - 86; q = f.best(title, bw, bh, small ? 16 : 20, 9.5f, true, false, 2, 99); }
      sp(r, R.id.e_title, q > 0 ? q : 9.5f);
      r.setTextViewText(R.id.e_note, note); r.setViewVisibility(R.id.e_note, note.isEmpty() ? View.GONE : View.VISIBLE);
      r.setOnClickPendingIntent(R.id.e_root, open(ctx, tab, 50));
    } catch (Exception e) {
      r.setTextViewText(R.id.e_label, "Пост"); r.setTextViewText(R.id.e_title, "Откройте раздел «Пост»"); r.setTextViewText(R.id.e_go, "");
      r.setOnClickPendingIntent(R.id.e_root, open(ctx, "post", 50));
    }
    return r;
  }
}

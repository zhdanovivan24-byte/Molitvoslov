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
  /** Факты о посте и советы для постной кухни по очереди: {подпись, текст}. В непостный день советы без замен. */
  static java.util.List<String[]> facts(Context ctx, boolean fast) throws Exception {
    JSONArray fk = Post.read(ctx, "post-fakty").getJSONArray("items"); java.util.List<String[]> k = WText.kuhnya(ctx, fast), out = new java.util.ArrayList<>();
    for (int i = 0; i < Math.max(fk.length(), k.size()); i++) {
      if (i < fk.length()) out.add(new String[]{"Знаете ли вы", fk.getJSONObject(i).getString("x")});
      if (i < k.size()) out.add(new String[]{"Совет для кухни", k.get(i)[0]});
    }
    return out;
  }
  static final String[] WDN = {"Понедельник", "Вторник", "Среда", "Четверг", "Пятница", "Суббота", "Воскресенье"};
  static final String[] WDS = {"Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс"};
  static String dayName(LocalDate today, LocalDate t, boolean small) {
    long k = ChronoUnit.DAYS.between(today, t); String dm = Cal.dm(t);
    if (small) dm = t.getDayOfMonth() + " " + dm.substring(dm.indexOf(' ') + 1, Math.min(dm.length(), dm.indexOf(' ') + 4));
    return (k == 0 ? "Сегодня" : k == 1 ? "Завтра" : small ? WDS[t.getDayOfWeek().getValue() - 1] : WDN[t.getDayOfWeek().getValue() - 1]) + ", " + dm;
  }
  /** Стрелка «›» листает вперёд: оставшиеся сегодня трапезы, затем обед и ужин на 6 дней вперёд, затем снова сейчас.
   *  День без поста — одна строка «Поста нет». Нет данных о дне — день пропускается. {день от сегодня, трапеза или −1}. */
  static java.util.List<int[]> ahead(JSONObject days, LocalDate d, int slot) {
    java.util.List<int[]> q = new java.util.ArrayList<>();
    JSONObject x0 = days.optJSONObject(d.toString());
    if (x0 != null) for (int m = slot + 1; m < 3; m++) q.add(new int[]{0, m});
    for (int k = 1; k <= 6; k++) {
      JSONObject x = days.optJSONObject(d.plusDays(k).toString());
      if (x != null) { q.add(new int[]{k, 1}); q.add(new int[]{k, 2}); }
      else q.add(new int[]{k, -1});
    }
    return q;
  }
  static String LAST_TAB; // для проверок
  static int LAST_IMG; static boolean LAST_PREV_ON; // для проверок
  @Override boolean hasPrev() { return true; }
  /** Посуда под блюдо: глубокая тарелка с паром (первое), без пара (окрошка), плоская с гарниром (второе, тарелка без варки),
   *  миска (каши, сочиво), тарелка с рыбой, салатник (салаты, закуски, оливье), пирог, оладьи, кувшин с кружкой (узвар), печёное яблоко. */
  static int dishImg(JSONObject rr) {
    if (rr == null) return R.drawable.miska;
    String id = rr.optString("id"), vid = rr.optString("vid");
    switch (id) {
      case "r-uha": return R.drawable.eda_sup;
      case "r-okroshka": return R.drawable.eda_holod;
      case "r-oladi": return R.drawable.eda_oladi;
      case "r-yabloki-pech": return R.drawable.eda_yabloko;
      case "r-tarelka": return R.drawable.eda_vtoroe;
      case "r-sochivo": return R.drawable.miska;
    }
    switch (vid) {
      case "Первое": return R.drawable.eda_sup;
      case "Второе": return R.drawable.eda_vtoroe;
      case "Рыбное": return R.drawable.eda_ryba;
      case "Салат": case "Закуска": case "Праздничное": return R.drawable.eda_salat;
      case "Выпечка": return R.drawable.eda_pirog;
      case "Напиток": return R.drawable.eda_uzvar;
      default: return R.drawable.miska; // каши, завтраки
    }
  }
  @Override RemoteViews build(Context ctx, boolean small, LocalDate d, int w, int h) {
    RemoteViews r = new RemoteViews(ctx.getPackageName(), small ? R.layout.eda_small : R.layout.eda_wide);
    Fit f = new Fit(ctx);
    try {
      JSONObject days = Post.read(ctx, "post-dni").getJSONObject("days");
      JSONObject x = days.optJSONObject(d.toString());
      int slot = WidgetLogic.slot(hour()), hr = Math.max(7, Math.min(22, hour()));
      String label, title, note = "", post = "", go, tab; java.util.List<String[]> facts = null; int fi = 0;
      java.util.List<int[]> aq = ahead(days, d, slot); int pos = aq.isEmpty() ? 0 : Math.floorMod(step, aq.size() + 1);
      // По кругу вернулись к текущей трапезе: счёт с нуля, чтобы «‹» не уходила назад раньше неё
      if (pos == 0 && step != 0 && curId != 0) Step.put(ctx, curId, curBucket, 0);
      JSONObject shown = null; // рецепт, который виден: по нему рисуется посуда
      if (pos > 0) {
        // Будущая трапеза: день и мера того самого дня; нажатие открывает рецепт показанного блюда
        int[] a = aq.get(pos - 1); LocalDate td = d.plusDays(a[0]); JSONObject tx = days.optJSONObject(td.toString());
        String dn = dayName(d, td, small);
        if (tx == null) {
          Object[] fz = Cal.fast(td); boolean isF = (Boolean) fz[0]; String ft = String.valueOf(fz[1]);
          if (isF) { label = dn; title = ft; post = "Постные блюда — в разделе «Пост»"; go = "О посте ›"; }
          else { label = small ? dn : dn + " · Поста нет"; title = ft.equals("Поста нет") ? "Поста нет, можно есть всё" : ft; post = "Можно есть всё"; go = "О посте ›"; }
          tab = "post";
        } else {
          JSONObject rec = Post.read(ctx, "post-recepty"), menu = tx.optJSONObject("menu"), dish = tx.optJSONObject("dish");
          String id = menu == null ? "" : Post.str(menu, KEY[a[1]]); JSONObject rr = Post.recipe(rec, id); boolean own = rr != null;
          if (!own) rr = Post.recipe(rec, dish == null ? "" : Post.str(dish, "id"));
          String dname = rr == null ? Post.str(dish, "t") : small ? rr.optString("short", rr.getString("t")) : rr.getString("t");
          String meal = own ? MEAL[a[1]] : "Блюдо дня";
          tab = rr == null ? "post-menu" : "post-" + rr.getString("id"); shown = rr;
          label = small ? dn + " · " + meal : dn + " · " + Post.str(tx, "m");
          post = meal + " · " + Post.str(tx, "name") + (tx.isNull("n") || tx.isNull("of") ? "" : ": " + tx.getInt("n") + "-й день из " + tx.getInt("of"));
          title = dname; go = "Рецепт ›";
          if (small) note = Post.str(tx, "m"); else if (!tx.isNull("zam")) note = Post.str(tx, "zam"); else if (!own) note = Post.str(tx, "mt");
        }
      } else if (x != null) {
        JSONObject rec = Post.read(ctx, "post-recepty"), menu = x.optJSONObject("menu");
        JSONObject dish = x.optJSONObject("dish");
        // Трапеза по части дня; «›» листает блюда дня (завтрак, обед, ужин). Нет своей трапезы — блюдо дня и мера подробно.
        int m = slot; // «›» теперь листает вперёд по дням (ahead), здесь всегда текущая трапеза
        String id = menu == null ? "" : Post.str(menu, KEY[m]);
        JSONObject rr = Post.recipe(rec, id);
        boolean own = rr != null;
        if (!own) rr = Post.recipe(rec, dish == null ? "" : Post.str(dish, "id"));
        String dname = rr == null ? Post.str(dish, "t") : small ? rr.optString("short", rr.getString("t")) : rr.getString("t");
        tab = rr == null ? "post-menu" : "post-" + rr.getString("id"); shown = rr;
        post = Post.str(x, "name") + (x.isNull("n") || x.isNull("of") ? "" : ": " + x.getInt("n") + "-й день из " + x.getInt("of"));
        // Один час в каждой части дня (9, 14 и 20 часов) — факт о посте; блюдо остаётся в нижней строке и открывается нажатием
        if (hr == 9 || hr == 14 || hr == 20) {
          facts = facts(ctx, true); fi = (int) Math.floorMod(d.toEpochDay() * 3 + slot, (long) facts.size());
          label = facts.get(fi)[0]; title = facts.get(fi)[1];
          go = (own ? MEAL[m] : "Блюдо дня") + ": " + dname + " ›";
        } else {
          label = (own ? MEAL[m] : "Блюдо дня") + " · " + Post.str(x, "m");
          title = dname;
          if (!x.isNull("zam")) note = Post.str(x, "zam"); else if (!own) note = Post.str(x, "mt");
          go = "Рецепт ›";
        }
      } else {
        // Поста нет: факт о посте каждый час и сколько дней до ближайшего постного дня
        facts = facts(ctx, false); fi = (int) Math.floorMod(d.toEpochDay() * 16 + hourIndex(), (long) facts.size());
        LocalDate next = null;
        for (Iterator<String> it = days.keys(); it.hasNext(); ) { LocalDate t = LocalDate.parse(it.next()); if (t.isAfter(d) && (next == null || t.isBefore(next))) next = t; }
        label = "Поста нет"; title = facts.get(fi)[1];
        long n = next == null ? -1 : ChronoUnit.DAYS.between(d, next);
        post = next == null ? "" : "Ближайший постный день: " + Cal.dm(next);
        go = n > 0 ? "До поста " + n + " " + WidgetLogic.dayWord(n) : "О посте ›"; tab = "post";
        // Меню по дням внесено по 31 декабря 2028 года (post-dni и post-dni2028); дальше пост считается по календарю, а блюда — в разделе «Пост»
        Object[] fz = Cal.fast(d);
        if ((Boolean) fz[0]) { label = String.valueOf(fz[1]); post = "Постные блюда — в разделе «Пост»"; go = "Рецепты ›"; tab = "post"; }
      }
      r.setTextViewText(R.id.e_label, label); r.setTextViewText(R.id.e_title, title); r.setTextViewText(R.id.e_go, go);
      { float lw = small ? w - 28 : w - 36 - 62, lq = f.best(label, lw, 19, small ? 11 : 12, 8, false, true, 0, 1); sp(r, R.id.e_label, lq > 0 ? lq : 8);
        if (!small) { float pq = f.best(post, w - 36, 19, 11, 8, false, false, 0, 1); sp(r, R.id.e_post, pq > 0 ? pq : 8); } }
      { float gw = small ? w - 28 - 52 : w - 36 - 84, gq = f.best(go, gw, small ? 22 : 20, 12, 8.5f, false, true, 0, 1); sp(r, R.id.e_go, gq > 0 ? gq : 8.5f); }
      if (!small) r.setTextViewText(R.id.e_post, post);
      // Место под название и приписку: приписку меряем, остальное — названию (целиком, кегль по месту)
      float bw = small ? w - 28 : w - 36 - 80, nw = small ? w - 28 : w - 36 - 84;
      if (!small) bw = Math.min(bw, w - 36 - 44); // стрелка сверху справа: название ниже неё, но подпись трапезы — короче
      float noteH = note.isEmpty() ? 0 : f.measure(note, nw, small ? 10 : 11, false, false, 0)[0] + 2;
      float bh = small ? h - 26 - 16 - 4 - 40 - noteH : h - 30 - 16 - 16 - 4 - 20 - noteH;
      float q = f.best(title, bw, bh, small ? 16 : 20, 10, true, false, 2, 99);
      // Факт не помещается целиком — берём следующий, который помещается
      if (facts != null) for (int j = 1; j < facts.size() && q < 0; j++) {
        String[] e2 = facts.get((fi + j) % facts.size()); float q2 = f.best(e2[1], bw, bh, small ? 16 : 20, 10, true, false, 2, 99);
        if (q2 > 0) { title = e2[1]; q = q2; r.setTextViewText(R.id.e_title, title); if (!label.equals("Поста нет")) r.setTextViewText(R.id.e_label, e2[0]); }
      }
      if (q < 0 && !note.isEmpty()) { note = ""; noteH = 0; bh = small ? h - 86 : h - 86; q = f.best(title, bw, bh, small ? 16 : 20, 9.5f, true, false, 2, 99); }
      sp(r, R.id.e_title, q > 0 ? q : 9.5f);
      r.setTextViewText(R.id.e_note, note); r.setViewVisibility(R.id.e_note, note.isEmpty() ? View.GONE : View.VISIBLE);
      r.setOnClickPendingIntent(R.id.e_root, open(ctx, tab, 50)); LAST_TAB = tab;
      int img = dishImg(shown); LAST_IMG = img; if (!small) r.setImageViewResource(R.id.e_img, img);
      boolean prevOn = pos > 0; LAST_PREV_ON = prevOn; r.setInt(R.id.w_prev, "setImageAlpha", prevOn ? 255 : 70);
    } catch (Exception e) {
      r.setTextViewText(R.id.e_label, "Пост"); r.setTextViewText(R.id.e_title, "Откройте раздел «Пост»"); r.setTextViewText(R.id.e_go, "");
      r.setOnClickPendingIntent(R.id.e_root, open(ctx, "post", 50));
    }
    return r;
  }
}

package kz.molitvoslov.app;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.View;
import android.widget.RemoteViews;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;

/** «Викторина»: вопросы подряд, без пауз. Нажали вариант — верный зелёным, ошибочный красным, внизу пояснение и ссылка.
 *  Стрелка «›» даёт следующий вопрос. Ход и счёт у каждого виджета свои, хранятся на телефоне и переживают
 *  перезагрузку и обновление. Вопросы из data/viktorina.json: их число берётся из файла, новые вопросы
 *  войдут в текущий круг, пройденные останутся пройденными. В малом размере — только короткие вопросы. */
public class QuizWidget extends AppWidgetProvider {
  static final String ANSWER = "kz.molitvoslov.app.QUIZ_ANSWER", NEXT = "kz.molitvoslov.app.QUIZ_NEXT";
  static final int[] OPT = {R.id.v_o0, R.id.v_o1, R.id.v_o2, R.id.v_o3};

  // ---------- вопросы ----------
  static final class Q { String q, ref, ex; String[] o; int b, c, v; boolean shortQ; }
  private static List<Q> ALL;
  static synchronized void ALL_RESET() { ALL = null; }
  static synchronized List<Q> all(Context ctx) {
    if (ALL != null) return ALL;
    List<Q> out = new ArrayList<>();
    try (InputStream in = ctx.getAssets().open("www/data/viktorina.json")) {
      ByteArrayOutputStream b = new ByteArrayOutputStream(); byte[] buf = new byte[16384]; int n;
      while ((n = in.read(buf)) > 0) b.write(buf, 0, n);
      JSONArray a = new JSONObject(new String(b.toByteArray(), StandardCharsets.UTF_8)).getJSONArray("q");
      for (int i = 0; i < a.length(); i++) {
        JSONArray x = a.getJSONArray(i); Q q = new Q(); q.q = x.getString(0); JSONArray o = x.getJSONArray(1);
        q.o = new String[o.length()]; for (int k = 0; k < o.length(); k++) q.o[k] = o.getString(k);
        q.ref = x.optString(2, ""); q.b = x.optInt(3, -1); q.c = x.optInt(4, 0); q.v = x.optInt(5, 0); q.shortQ = x.optInt(6, 0) == 1; q.ex = x.optString(7, "");
        out.add(q);
      }
    } catch (Exception e) { out.clear(); }
    ALL = out; return out;
  }

  // ---------- ход у каждого виджета ----------
  static final class S { long seed; StringBuilder done = new StringBuilder(); int cur = -1, ans = -1, ok, n; String ord = "0123"; boolean end; }
  static SharedPreferences p(Context ctx) { return ctx.getSharedPreferences("quiz", Context.MODE_PRIVATE); }
  static S load(Context ctx, int id) {
    S s = new S();
    try { JSONObject j = new JSONObject(p(ctx).getString("q_" + id, "{}"));
      s.seed = j.optLong("s", 0); s.done.append(j.optString("d", "")); s.cur = j.optInt("c", -1); s.ans = j.optInt("a", -1);
      s.ok = j.optInt("ok", 0); s.n = j.optInt("n", 0); s.ord = j.optString("o", "0123"); s.end = j.optBoolean("e", false);
    } catch (Exception e) { s = new S(); }
    if (s.seed == 0) s.seed = (System.nanoTime() ^ (id * 2654435761L)) & 0x7fffffffL | 1;
    return s;
  }
  static void save(Context ctx, int id, S s) {
    try { JSONObject j = new JSONObject().put("s", s.seed).put("d", s.done.toString()).put("c", s.cur).put("a", s.ans)
        .put("ok", s.ok).put("n", s.n).put("o", s.ord).put("e", s.end);
      p(ctx).edit().putString("q_" + id, j.toString()).apply(); } catch (Exception e) {}
  }
  static boolean done(S s, int i) { return i < s.done.length() && s.done.charAt(i) == '1'; }
  static void mark(S s, int i) { while (s.done.length() <= i) s.done.append('0'); s.done.setCharAt(i, '1'); }

  /** Порядок вопросов круга: перестановка всех N по зерну. Новые вопросы в конце базы тоже займут в ней место. */
  static int[] perm(long seed, int n) {
    int[] a = new int[n]; for (int i = 0; i < n; i++) a[i] = i; long r = seed;
    for (int i = n - 1; i > 0; i--) { r = (r * 16807L) % 2147483647L; int j = (int) (r % (i + 1)); int t = a[i]; a[i] = a[j]; a[j] = t; }
    return a;
  }
  static boolean inPool(Q q, boolean roomy) { return roomy || q.shortQ; }
  /** Следующий непройденный вопрос после текущего (по кругу); −1 — в этом размере все пройдены. */
  static int nextQ(List<Q> qs, S s, boolean roomy) {
    int n = qs.size(); if (n == 0) return -1; int[] pm = perm(s.seed, n); int at = -1;
    for (int i = 0; i < n; i++) if (pm[i] == s.cur) { at = i; break; }
    for (int k = 1; k <= n; k++) { int q = pm[Math.floorMod(at + k, n)]; if ((q != s.cur || k == n) && !done(s, q) && inPool(qs.get(q), roomy)) return q; }
    return -1;
  }
  static String shuffleOrder(long seed, int q, int n) {
    int[] a = perm((seed ^ (q * 7919L)) & 0x7fffffffL | 1, n); StringBuilder b = new StringBuilder(); for (int x : a) b.append(x); return b.toString();
  }
  static int poolSize(List<Q> qs, boolean roomy) { int c = 0; for (Q q : qs) if (inPool(q, roomy)) c++; return c; }
  static int doneIn(List<Q> qs, S s, boolean roomy) { int c = 0; for (int i = 0; i < qs.size(); i++) if (done(s, i) && inPool(qs.get(i), roomy)) c++; return c; }

  static void go(List<Q> qs, S s, boolean roomy) {
    int q = nextQ(qs, s, roomy);
    if (q < 0) { s.end = true; s.ans = -1; return; }
    s.cur = q; s.ans = -1; s.end = false; s.ord = shuffleOrder(s.seed, q, qs.get(q).o.length);
  }
  /** Нажатие стрелки: следующий вопрос; после итога круга — новый круг в другом порядке. */
  static void next(Context ctx, int id, boolean roomy) {
    List<Q> qs = all(ctx); S s = load(ctx, id);
    if (s.end) { long seed = s.seed; s = new S(); s.seed = (seed * 48271L + 11) % 2147483647L | 1; }
    go(qs, s, roomy); save(ctx, id, s);
  }
  /** Ответ: засчитывается один раз; повторное нажатие и нажатие по старому вопросу ничего не меняют. */
  static void answer(Context ctx, int id, int q, int slot) {
    List<Q> qs = all(ctx); S s = load(ctx, id);
    if (s.end || s.cur != q || s.ans >= 0 || q < 0 || q >= qs.size() || slot < 0 || slot >= s.ord.length()) return;
    s.ans = slot; s.n++; if (s.ord.charAt(slot) == '0') s.ok++; mark(s, q); save(ctx, id, s);
  }

  // ---------- рисунок ----------
  static boolean roomy(float w, float h) { return w >= 300 && h >= 300; }

  RemoteViews build(Context ctx, int id, float w, float h) {
    Fit ft = new Fit(ctx); List<Q> qs = all(ctx); boolean roomy = roomy(w, h), grid = true;
    S s = load(ctx, id);
    if (!s.end && (s.cur < 0 || s.cur >= qs.size() || (s.ans < 0 && !inPool(qs.get(s.cur), roomy)))) { go(qs, s, roomy); save(ctx, id, s); }
    int pool = poolSize(qs, roomy), dn = doneIn(qs, s, roomy);
    if (qs.isEmpty() || s.end) {
      RemoteViews r = head(ctx, id, R.layout.viktorina_grid, s, roomy);
      r.setTextViewText(R.id.v_num, qs.isEmpty() ? "ВИКТОРИНА" : "ВИКТОРИНА · КРУГ ПРОЙДЕН");
      r.setTextViewText(R.id.v_q, qs.isEmpty() ? "Вопросы не загрузились." : "Все " + pool + " вопросов пройдены: верно " + s.ok + " из " + s.n + ".");
      sp(r, R.id.v_q, 17);
      r.setViewVisibility(R.id.v_opts, View.GONE);
      r.setTextViewText(R.id.v_fb, qs.isEmpty() ? "" : "Стрелка «›» начнёт новый круг: те же вопросы в другом порядке.");
      r.setTextColor(R.id.v_fb, 0xFF33271C);
      r.setOnClickPendingIntent(R.id.v_fb, BaseWidget.open(ctx, "quiz", 700000 + id));
      r.setOnClickPendingIntent(R.id.v_q, BaseWidget.open(ctx, "quiz", 700000 + id));
      return r;
    }
    Q q = qs.get(s.cur); boolean answered = s.ans >= 0;
    // Подбор размеров: вопрос и варианты целиком (сначала 2×2, не влезло — столбиком), внизу место на строку ответа
    float W = w - 32, H = h - 10 - 10 - 18 - 6 - 8 - 6 - 22;
    float qsz = -1, osz = 11, oh = 0;
    String[] shown = new String[OPT.length];
    for (int k = 0; k < OPT.length; k++) {
      int src = k < s.ord.length() ? s.ord.charAt(k) - '0' : k; String t = src < q.o.length ? q.o[src] : "";
      if (answered && src == 0) t = "✓ " + t; else if (answered && k == s.ans) t = "✗ " + t;
      shown[k] = t;
    }
    search:
    for (int mode = 0; mode < 2; mode++) { grid = mode == 0; float colW = grid ? (W - 6) / 2 : W;
    for (float os = 14; os >= 9f; os -= 0.5f) {
      float sum = 0;
      for (int k = 0; k < OPT.length; k += grid ? 2 : 1) {
        float a = Math.max(36, ft.measure(shown[k], colW - 16, os, false, false, 1)[0] + 12);
        if (grid) a = Math.max(a, Math.max(36, ft.measure(shown[k + 1], colW - 16, os, false, false, 1)[0] + 12));
        sum += a + 6;
      }
      sum -= 6;
      for (float qz = Math.min(18, os + 4); qz >= Math.max(10, os); qz -= 0.5f) {
        float hq = ft.measure(q.q, W, qz, true, true, 1)[0];
        if (hq + sum <= H) { qsz = qz; osz = os; oh = hq + sum; break search; }
      }
    }}
    FIT = qsz >= 0; if (qsz < 0) { grid = false; qsz = 10; osz = 9; oh = H; }
    RemoteViews r = head(ctx, id, grid ? R.layout.viktorina_grid : R.layout.viktorina_list, s, roomy);
    r.setTextViewText(R.id.v_num, "ВОПРОС " + (answered ? dn : dn + 1) + " ИЗ " + pool);
    r.setTextViewText(R.id.v_q, q.q);
    r.setOnClickPendingIntent(R.id.v_q, BaseWidget.open(ctx, "quiz", 700000 + id));
    sp(r, R.id.v_q, qsz);
    for (int k = 0; k < OPT.length; k++) {
      int src = k < s.ord.length() ? s.ord.charAt(k) - '0' : k;
      r.setTextViewText(OPT[k], shown[k]); sp(r, OPT[k], osz);
      int bg = R.drawable.bg_q_o, col = 0xFF33271C;
      if (answered) {
        if (src == 0) { bg = R.drawable.bg_q_ok; col = 0xFFFFFFFF; }
        else if (k == s.ans) { bg = R.drawable.bg_q_bad; col = 0xFFFFFFFF; }
        else { bg = R.drawable.bg_q_dim; col = 0xFF8C7B66; }
      }
      r.setInt(OPT[k], "setBackgroundResource", bg); r.setTextColor(OPT[k], col);
      String desc = (char) ('А' + k) + ". " + (src < q.o.length ? q.o[src] : "") + (answered ? (src == 0 ? ". Верный ответ" : k == s.ans ? ". Ваш ответ, неверно" : "") : "");
      r.setContentDescription(OPT[k], desc);
      r.setOnClickPendingIntent(OPT[k], bc(ctx, id, ANSWER, k, s.cur, k, roomy));
    }
    // Ответ и пояснение
    if (!answered) {
      r.setTextViewText(R.id.v_fb, ""); r.setOnClickPendingIntent(R.id.v_fb, BaseWidget.open(ctx, "quiz", 700000 + id));
    } else {
      boolean ok = s.ord.charAt(s.ans) == '0';
      String head = ok ? "✓ Верно! " : "✗ Неверно. ";
      String link = q.b >= 0 && !q.ref.isEmpty() ? q.ref + "\u00A0›" : "";
      float fbW = W - 44, fbH = h - 10 - 10 - 18 - 6 - 8 - 6 - oh - 2;
      String full = head + q.ex + (link.isEmpty() ? "" : " " + link), shortT = head + (link.isEmpty() ? q.ex : link);
      String t = full; float fz = ft.best(full, fbW, fbH, 12, 10, false, false, 1, 9);
      if (fz < 0) { t = shortT; fz = ft.best(shortT, fbW, fbH, 12, 10, false, false, 1, 9); }
      if (fz < 0) { t = head + (link.isEmpty() ? "" : link); fz = 10; }
      r.setTextViewText(R.id.v_fb, t); sp(r, R.id.v_fb, fz);
      r.setTextColor(R.id.v_fb, ok ? 0xFF1F6B40 : 0xFF8A2F2B);
      r.setOnClickPendingIntent(R.id.v_fb, q.b >= 0 ? BaseWidget.open(ctx, "stih-" + q.b + "-" + q.c + "-" + Math.max(1, q.v), 710000 + id)
          : BaseWidget.open(ctx, "quiz", 700000 + id));
    }
    LAST = s; return r;
  }
  RemoteViews head(Context ctx, int id, int layout, S s, boolean roomy) {
    RemoteViews r = new RemoteViews(ctx.getPackageName(), layout);
    r.setOnClickPendingIntent(R.id.w_next, bc(ctx, id, NEXT, 9, -1, -1, roomy));
    r.setTextViewText(R.id.v_score, s.n == 0 ? "" : "Верно " + s.ok + " из " + s.n);
    return r;
  }
  static S LAST; static boolean FIT = true; // для проверок

  static void sp(RemoteViews r, int v, float s) { r.setTextViewTextSize(v, TypedValue.COMPLEX_UNIT_SP, s); }
  PendingIntent bc(Context ctx, int id, String action, int k, int q, int slot, boolean roomy) {
    Intent i = new Intent(ctx, getClass()).setAction(action).setData(Uri.parse("lampada://quiz/" + id + "/" + action.substring(action.length() - 4) + "/" + k))
        .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id).putExtra("q", q).putExtra("slot", slot).putExtra("roomy", roomy);
    return PendingIntent.getBroadcast(ctx, id * 16 + k, i, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
  }

  static float[] size(AppWidgetManager m, int id) {
    Bundle o = m.getAppWidgetOptions(id);
    float w = o == null ? 0 : o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0);
    float h = o == null ? 0 : Math.min(o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0), o.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 9999));
    if (w < 100) w = 320; if (h < 100) h = 280;
    return new float[]{w, h - 6};
  }
  void draw(Context ctx, AppWidgetManager m, int id) {
    float[] z = size(m, id);
    try { m.updateAppWidget(id, build(ctx, id, z[0], z[1])); } catch (Exception e) {}
  }
  @Override public void onUpdate(Context ctx, AppWidgetManager m, int[] ids) { for (int id : ids) draw(ctx, m, id); }
  @Override public void onAppWidgetOptionsChanged(Context ctx, AppWidgetManager m, int id, Bundle b) { draw(ctx, m, id); }
  @Override public void onDeleted(Context ctx, int[] ids) { SharedPreferences.Editor e = p(ctx).edit(); for (int id : ids) e.remove("q_" + id); e.apply(); }
  @Override public void onReceive(Context ctx, Intent i) {
    String a = i.getAction();
    if (ANSWER.equals(a) || NEXT.equals(a)) {
      int id = i.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, -1); if (id < 0) return;
      AppWidgetManager m = AppWidgetManager.getInstance(ctx); float[] z = size(m, id);
      if (ANSWER.equals(a)) answer(ctx, id, i.getIntExtra("q", -1), i.getIntExtra("slot", -1));
      else next(ctx, id, roomy(z[0], z[1]));
      draw(ctx, m, id); return;
    }
    if (Intent.ACTION_BOOT_COMPLETED.equals(a) || Intent.ACTION_MY_PACKAGE_REPLACED.equals(a)) {
      AppWidgetManager m = AppWidgetManager.getInstance(ctx);
      for (int id : m.getAppWidgetIds(new ComponentName(ctx, getClass()))) draw(ctx, m, id); return;
    }
    super.onReceive(ctx, i);
  }
}

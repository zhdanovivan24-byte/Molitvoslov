package kz.molitvoslov.app;

import android.content.Context;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import org.json.JSONArray;
import org.json.JSONObject;

/** Чтения дня из календаря приложения: data/kalendar-2026-12.json (до 1 января 2027), data/readings2027.json и data/readings2028.json.
 *  День: [дата, службы, сверить, примечание]; служба: [название, чтения, текст, …]; чтение: [вид a/g/…, книга, глава, стих, глава2, стих2, «Лк. 21:37-22:8», …]. */
final class Chten {
  private Chten() {}
  private static final java.util.Map<Integer, JSONArray> YR = new java.util.HashMap<>(), YS = new java.util.HashMap<>(); private static JSONObject x26, xs26;
  private static JSONArray year(Context ctx, java.util.Map<Integer, JSONArray> m, String kind, int y) throws Exception {
    JSONArray a = m.get(y); if (a == null) { a = new JSONArray(read(ctx, kind + y)); m.put(y, a); } return a;
  }
  private static String read(Context ctx, String name) throws Exception {
    try (InputStream in = ctx.getAssets().open("www/data/" + name + ".json")) {
      ByteArrayOutputStream b = new ByteArrayOutputStream(); byte[] buf = new byte[16384]; int n;
      while ((n = in.read(buf)) > 0) b.write(buf, 0, n);
      return new String(b.toByteArray(), StandardCharsets.UTF_8);
    }
  }
  /** Запись дня или null, если на этот день чтений в приложении нет. */
  static synchronized JSONArray day(Context ctx, LocalDate d) {
    try {
      String k = d.toString();
      if (d.getYear() == 2026) {
        if (x26 == null) x26 = new JSONObject(read(ctx, "kalendar-2026-12")).getJSONObject("readings");
        return x26.optJSONArray(k);
      }
      if (d.getYear() != 2027 && d.getYear() != 2028) return null;
      JSONArray yy = year(ctx, YR, "readings", d.getYear());
      int i = d.getDayOfYear() - 1; JSONArray e = i < yy.length() ? yy.getJSONArray(i) : null;
      return e != null && k.equals(e.getString(0)) && e.getJSONArray(1).length() > 0 ? e : null;
    } catch (Exception e) { }
    return null;
  }
  /** Праздники и память святых дня по календарю приложения (как в карточке дня), без годов в скобках; null — данных нет. */
  static synchronized java.util.List<String> saints(Context ctx, LocalDate d) {
    try {
      JSONArray e;
      if (d.getYear() == 2026) {
        if (xs26 == null) xs26 = new JSONObject(read(ctx, "kalendar-2026-12")).getJSONObject("saints");
        e = xs26.optJSONArray(d.toString());
      } else if (d.getYear() == 2027 || d.getYear() == 2028) {
        JSONArray ss = year(ctx, YS, "saints", d.getYear());
        int i = d.getDayOfYear() - 1; e = i < ss.length() ? ss.getJSONArray(i) : null;
        if (e != null && !e.getString(0).equals(d.minusDays(13).toString())) e = null;
      } else e = null;
      if (e == null) return null;
      java.util.List<String> out = new java.util.ArrayList<>();
      for (int part : new int[]{2, 1}) { JSONArray a = e.getJSONArray(part);
        for (int i = 0; i < a.length(); i++) { String n = a.getString(i).replaceAll("\\s*\\([^()]*\\)\\s*$", "").trim();
          if (!n.isEmpty()) out.add(Character.toUpperCase(n.charAt(0)) + n.substring(1)); } }
      return out.isEmpty() ? null : out;
    } catch (Exception ex) { return null; }
  }
  static final String[] GOSPEL = {"от Матфея", "от Марка", "от Луки", "от Иоанна"};
  /** Главное чтение дня для виджета: {строка Евангелия, строка Апостола или "", номер службы, номер чтения для перехода} или null. */
  static Object[] main(Context ctx, LocalDate d) {
    JSONArray e = day(ctx, d); if (e == null) return null;
    try {
      JSONArray sv = e.getJSONArray(1); int si = -1;
      for (int i = 0; i < sv.length() && si < 0; i++) if ("Лит.".equals(sv.getJSONArray(i).getString(0))) si = i;
      if (si < 0) si = 0;
      if (sv.length() == 0) return null;
      JSONArray rs = sv.getJSONArray(si).getJSONArray(1); String g = "", a = ""; int gi = -1, ai = -1;
      for (int i = 0; i < rs.length(); i++) {
        JSONArray x = rs.getJSONArray(i); String kind = x.getString(0), lab = x.getString(6).replace("-", "–");
        String place = lab.contains(" ") ? lab.substring(lab.indexOf(' ') + 1) : lab;
        if ("g".equals(kind) && gi < 0) { int b = x.getInt(1); g = b >= 0 && b < 4 ? "Евангелие " + GOSPEL[b] + ", " + place : "Евангелие: " + lab; gi = i; }
        else if ("a".equals(kind) && ai < 0) { a = "Апостол: " + lab; ai = i; }
      }
      if (gi < 0 && ai < 0) { if (rs.length() == 0) return null; g = rs.getJSONArray(0).getString(6).replace("-", "–"); gi = 0; }
      int open = gi >= 0 ? gi : ai;
      if (gi < 0) { g = a; a = ""; }
      boolean has = rs.getJSONArray(open).getInt(1) >= 0;
      return new Object[]{g, a, si, has ? open : -1};
    } catch (Exception ex) { return null; }
  }
}

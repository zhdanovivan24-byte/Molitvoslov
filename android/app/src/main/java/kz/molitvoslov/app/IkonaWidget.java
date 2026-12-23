package kz.molitvoslov.app;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.widget.RemoteViews;
import java.io.InputStream;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;

/** Виджет «Икона дня»: та же икона, что на вкладке «Сегодня», картинка целиком, название и день памяти под ней. */
public class IkonaWidget extends Wid {
  static JSONArray items(Context ctx) throws Exception {
    try (InputStream in = ctx.getAssets().open("www/data/icons.json")) {
      byte[] b = new byte[in.available()]; int k = 0; while (k < b.length) { int n = in.read(b, k, b.length - k); if (n < 0) break; k += n; }
      JSONArray all = new JSONObject(new String(b, 0, k, "UTF-8")).getJSONArray("items"), out = new JSONArray();
      for (int i = 0; i < all.length(); i++) if (!all.getJSONObject(i).optString("img").isEmpty()) out.put(all.getJSONObject(i));
      return out;
    }
  }
  static List<WidgetLogic.Ic> list(JSONArray a) throws Exception {
    List<WidgetLogic.Ic> L = new ArrayList<>();
    for (int i = 0; i < a.length(); i++) {
      JSONObject x = a.getJSONObject(i); JSONArray d = x.getJSONArray("d"); String[] ds = new String[d.length()], why = new String[d.length()];
      for (int j = 0; j < d.length(); j++) { ds[j] = d.getJSONArray(j).getString(0); why[j] = d.getJSONArray(j).optString(1); }
      L.add(new WidgetLogic.Ic(x.getInt("n"), ds, why));
    }
    return L;
  }
  static Bitmap image(Context ctx, String path, int max) throws Exception {
    BitmapFactory.Options o = new BitmapFactory.Options(); o.inJustDecodeBounds = true;
    try (InputStream in = ctx.getAssets().open("www/" + path)) { BitmapFactory.decodeStream(in, null, o); }
    int s = 1; while (Math.max(o.outWidth, o.outHeight) / (s * 2) >= max) s *= 2;
    BitmapFactory.Options p = new BitmapFactory.Options(); p.inSampleSize = s;
    try (InputStream in = ctx.getAssets().open("www/" + path)) { return BitmapFactory.decodeStream(in, null, p); }
  }
  /** Строка под названием: «Сегодня: …», иначе первая постоянная дата памяти, иначе кто изображён. */
  static String why(JSONObject x, WidgetLogic.Ic ic, LocalDate t) throws Exception {
    int h = WidgetLogic.hit(ic, t);
    if (h >= 0) return "Сегодня: " + ic.why[h];
    for (int j = 0; j < ic.d.length; j++) if (ic.d[j].matches("\\d{2}-\\d{2}")) return "Память: " + Cal.dm(WidgetLogic.icDate(ic.d[j], t.getYear()));
    return x.optString("who");
  }
  @Override int code() { return 37; }
  /** Подпись, которая целиком помещается в строку: «Тропарь, глас 2», иначе до запятой, иначе первое слово. */
  static String shortLabel(String h, int max) {
    if (h == null || h.isEmpty()) return "Икона дня";
    if (h.length() <= max) return h;
    String a = h.split(",")[0].trim(); if (a.length() <= max) return a;
    return h.split(" ")[0];
  }
  /** Первое предложение текста (без сокращений вида «св.» в конце). */
  static String sentence(String t) {
    if (t == null) return "";
    java.util.regex.Matcher m = java.util.regex.Pattern.compile("^(.{20,}?[.!?])(\\s|$)").matcher(t.trim());
    return m.find() ? m.group(1) : t.trim();
  }
  /** Начало тропаря: первые строки до знака конца мысли; оборванная мысль — с многоточием. */
  static String[] troparion(JSONObject x) {
    try {
      JSONArray a = x.optJSONArray("tk"); if (a == null || a.length() == 0) a = x.optJSONArray("pray");
      if (a == null || a.length() == 0) return null;
      JSONObject b = a.getJSONObject(0); String[] L = b.getJSONArray("p").getJSONObject(0).getString("x").split("\n");
      StringBuilder t = new StringBuilder();
      for (String l : L) { if (t.length() > 0) t.append(' '); t.append(l.trim()); if (l.trim().matches(".*[.!;]$") || t.length() > 70) break; }
      String r = t.toString().replaceAll("[,:;]$", "");
      if (!r.matches(".*[.!?]$")) r += "…";
      return new String[]{r, b.optString("h", "Тропарь")};
    } catch (Exception e) { return null; }
  }
  @Override RemoteViews build(Context ctx, boolean small, LocalDate d, int w, int h) {
    RemoteViews r = new RemoteViews(ctx.getPackageName(), small ? R.layout.ikona_small : R.layout.ikona_wide);
    try {
      JSONArray a = items(ctx); List<WidgetLogic.Ic> L = list(a);
      // Икона: своя на утро, день и вечер (в праздник — праздничная весь день); «›» листает дальше по кругу
      int i0 = WidgetLogic.iconOfDay(L, d, WidgetLogic.slot(hour())), i = Math.floorMod(i0 + step, a.length()); JSONObject x = a.getJSONObject(i);
      r.setImageViewBitmap(R.id.i_img, image(ctx, x.getString("img"), small ? 360 : 420));
      String t = x.getString("t"); Fit f = new Fit(ctx);
      // Подпись каждый час по очереди: название, что изображено, история, тропарь. Только то, что целиком помещается.
      java.util.List<String[]> Q = new java.util.ArrayList<>();
      Q.add(new String[]{"Икона дня", t, "t"});
      // Строки из data/vidzhety.json (на что посмотреть, история, тропарь, о чём икона); нет их — из описания иконы
      java.util.List<String[]> T = WText.ikona(ctx, x.getInt("n"));
      if (!T.isEmpty()) for (String[] e : T) Q.add(new String[]{shortLabel(e[0], small ? 17 : 22), e[1], "x"});
      else {
        String lk = sentence(x.optString("look")); if (!lk.isEmpty()) Q.add(new String[]{"Что на иконе", lk, "x"});
        String hs = sentence(x.optString("hist")); if (!hs.isEmpty()) Q.add(new String[]{"История иконы", hs, "x"});
        String[] tr = troparion(x); if (tr != null) Q.add(new String[]{shortLabel(tr[1], small ? 17 : 22), tr[0], "x"});
      }
      float bw = small ? w - 24 : w * 0.6f - 24;
      String why = small ? "" : why(x, L.get(i), d);
      float whyH = small ? 0 : Math.min(f.measure(t, bw, 11, false, false, 0)[0], 34);
      java.util.List<String[]> ok = new java.util.ArrayList<>(); java.util.List<Float> qs = new java.util.ArrayList<>();
      for (String[] c : Q) {
        float q = small ? f.best(c[1], bw, 46, 13, 9, true, false, 1, 3)
                        : f.best(c[1], bw, h - 30 - 16 - 4 - 24 - (c[2].equals("t") ? Math.min(f.measure(why, bw, 11, false, false, 0)[0], 34) : whyH) - 18, h >= 250 ? 22 : 18, c[2].equals("t") ? 10 : 11, true, false, 2, 99);
        if (q > 0 || c[2].equals("t")) { ok.add(c); qs.add(q > 0 ? q : (small ? 9f : 10f)); }
      }
      int k = Math.floorMod(hourIndex(), ok.size()); String[] c = ok.get(k);
      r.setTextViewText(R.id.i_label, c[0]); r.setTextViewText(R.id.i_title, c[1]); sp(r, R.id.i_title, qs.get(k));
      r.setContentDescription(R.id.i_img, t);
      // Широкий: под подписью название иконы (если сверху не оно), иначе причина дня
      if (!small) r.setTextViewText(R.id.i_why, c[2].equals("t") ? why : t);
      r.setOnClickPendingIntent(R.id.i_root, open(ctx, "icons-" + x.getInt("n"), 38));
    } catch (Exception e) { r.setTextViewText(R.id.i_title, "Откройте раздел «Иконы»"); r.setOnClickPendingIntent(R.id.i_root, open(ctx, "icons", 38)); }
    return r;
  }
}

package kz.molitvoslov.app;

import android.content.Context;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import org.json.JSONObject;

/** Данные раздела «Пост» из приложения (assets/www/data/post-*.json): дни, рецепты, факты, праздники. Новые посты приходят заменой файлов. */
final class Post {
  private Post() {}
  /** post-dni: меню 2026–2027 (posty/) и продолжение на 2028 год (post-dni2028) одной таблицей дней. */
  static JSONObject read(Context ctx, String name) throws Exception {
    JSONObject o = raw(ctx, name);
    if ("post-dni".equals(name)) try {
      JSONObject y = raw(ctx, "post-dni2028");
      for (String part : new String[]{"days", "osobye"}) { JSONObject to = o.optJSONObject(part), from = y.optJSONObject(part);
        if (to == null || from == null) continue;
        for (java.util.Iterator<String> it = from.keys(); it.hasNext(); ) { String k = it.next(); if (!to.has(k)) to.put(k, from.get(k)); } }
    } catch (Exception e) { }
    return o;
  }
  private static JSONObject raw(Context ctx, String name) throws Exception {
    try (InputStream in = ctx.getAssets().open("www/data/" + name + ".json")) {
      ByteArrayOutputStream b = new ByteArrayOutputStream(); byte[] buf = new byte[16384]; int n;
      while ((n = in.read(buf)) > 0) b.write(buf, 0, n);
      return new JSONObject(new String(b.toByteArray(), StandardCharsets.UTF_8));
    }
  }
  /** Рецепт по id или null. */
  static JSONObject recipe(JSONObject rec, String id) throws Exception {
    if (id == null || id.isEmpty()) return null;
    org.json.JSONArray a = rec.getJSONArray("items");
    for (int i = 0; i < a.length(); i++) if (id.equals(a.getJSONObject(i).getString("id"))) return a.getJSONObject(i);
    return null;
  }
  static String str(JSONObject o, String k) { return o == null || o.isNull(k) ? "" : o.optString(k, ""); }
}

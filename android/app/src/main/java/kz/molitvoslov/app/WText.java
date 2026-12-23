package kz.molitvoslov.app;

import android.content.Context;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;

/** Тексты виджетов из файла данных приложения data/vidzhety.json. Файл можно заменить новым, без переделки кода.
 *  Нет файла или он испорчен — тексты, вшитые в код (те же, что были в первом выпуске). */
final class WText {
  private WText() {}
  private static JSONObject J; private static boolean tried;
  static synchronized JSONObject all(Context ctx) {
    if (!tried) {
      tried = true;
      try (InputStream in = ctx.getAssets().open("www/data/vidzhety.json")) {
        ByteArrayOutputStream b = new ByteArrayOutputStream(); byte[] buf = new byte[16384]; int n;
        while ((n = in.read(buf)) > 0) b.write(buf, 0, n);
        J = new JSONObject(new String(b.toByteArray(), StandardCharsets.UTF_8));
      } catch (Exception e) { J = null; }
    }
    return J;
  }
  /** Стихи «Храма»: {ссылка, текст, книга, глава, стих}; книга −1 — открыть Библию. */
  static List<String[]> hram(Context ctx) {
    List<String[]> out = new ArrayList<>();
    try { JSONArray a = all(ctx).getJSONArray("hram");
      for (int i = 0; i < a.length(); i++) { JSONArray x = a.getJSONArray(i); if (x.getString(1).isEmpty()) continue;
        out.add(new String[]{x.getString(0), x.getString(1), String.valueOf(x.optInt(2, -1)), String.valueOf(x.optInt(3, 1)), String.valueOf(x.optInt(4, 1))}); }
    } catch (Exception e) { out.clear(); }
    if (out.isEmpty()) for (String[] x : HramWidget.VERSES) out.add(new String[]{x[0], x[1], "-1", "1", "1"});
    return out;
  }
  /** Тексты «Лампады» для части суток: {ссылка или название, текст, книга, глава, стих}; книга −1 — открыть «Сегодня». */
  static String[][] lampada(Context ctx, String slot) {
    try { JSONArray a = all(ctx).getJSONObject("lampada").getJSONArray(slot); String[][] out = new String[a.length()][];
      for (int i = 0; i < a.length(); i++) { JSONArray x = a.getJSONArray(i);
        out[i] = new String[]{x.getString(0), x.getString(1), String.valueOf(x.optInt(2, -1)), String.valueOf(x.optInt(3, 1)), String.valueOf(x.optInt(4, 1))}; }
      if (out.length > 0) return out;
    } catch (Exception e) { }
    String[][] b = LampadaTexts.of(slot), out = new String[b.length][];
    for (int i = 0; i < b.length; i++) out[i] = new String[]{b[i][0], b[i][1], "-1", "1", "1"};
    return out;
  }
}

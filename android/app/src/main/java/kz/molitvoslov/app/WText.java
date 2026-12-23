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

  private static List<String[]> rows(Context ctx, String key, int n) {
    List<String[]> out = new ArrayList<>();
    try { JSONArray a = all(ctx).getJSONArray(key);
      for (int i = 0; i < a.length(); i++) { JSONArray x = a.getJSONArray(i); String[] r = new String[n]; for (int j = 0; j < n; j++) r[j] = x.optString(j, ""); if (!r[0].isEmpty()) out.add(r); }
    } catch (Exception e) { out.clear(); }
    return out;
  }
  /** Строки иконы на день (по номеру n из icons.json): {подпись, текст} — на что посмотреть, история, строка тропаря, о чём икона. */
  static List<String[]> ikona(Context ctx, int n) {
    List<String[]> out = new ArrayList<>();
    try { JSONArray a = all(ctx).getJSONObject("ikony").getJSONArray(String.valueOf(n));
      for (int i = 0; i < a.length(); i++) { JSONArray x = a.getJSONArray(i); if (!x.optString(1).isEmpty()) out.add(new String[]{x.optString(0), x.getString(1)}); }
    } catch (Exception e) { out.clear(); }
    return out;
  }
  /** Изречения святых отцов: {текст, автор}. */
  static List<String[]> otcy(Context ctx) { return rows(ctx, "otcy", 2); }
  /** Советы для постной кухни: {текст, тема}; в непостный день без замен. */
  static List<String[]> kuhnya(Context ctx, boolean fast) {
    List<String[]> out = new ArrayList<>(); for (String[] x : rows(ctx, "kuhnya", 2)) if (fast || !"zameny".equals(x[1])) out.add(x); return out;
  }
  /** Святые дня из краткого месяцеслова (любой год): {имя, короткая строка, одна-две фразы}; подвижный день от Пасхи — первым. null — нет записей. */
  static List<String[]> svyatye(Context ctx, java.time.LocalDate d) {
    List<String[]> out = new ArrayList<>();
    try { JSONObject S = all(ctx).getJSONObject("svyatye");
      long off = java.time.temporal.ChronoUnit.DAYS.between(Cal.pascha(d.getYear()), d);
      JSONArray p = S.getJSONObject("pasha").optJSONArray(String.valueOf(off));
      java.time.LocalDate o = d.minusDays(13);
      JSONArray a = S.getJSONObject("dni").optJSONArray(String.format("%02d-%02d", o.getMonthValue(), o.getDayOfMonth()));
      // 29 февраля старого стиля (прп. Кассиан) в невисокосный год вспоминают 28 февраля
      JSONArray k29 = o.getMonthValue() == 2 && o.getDayOfMonth() == 28 && !o.isLeapYear() ? S.getJSONObject("dni").optJSONArray("02-29") : null;
      for (JSONArray z : new JSONArray[]{p, a, k29}) for (int i = 0; z != null && i < z.length(); i++) { JSONArray x = z.getJSONArray(i); out.add(new String[]{x.getString(0), x.optString(1), x.optString(2)}); }
    } catch (Exception e) { out.clear(); }
    return out.isEmpty() ? null : out;
  }
}

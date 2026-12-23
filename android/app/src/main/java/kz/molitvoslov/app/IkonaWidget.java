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
  @Override RemoteViews build(Context ctx, boolean small, LocalDate d, int w, int h) {
    RemoteViews r = new RemoteViews(ctx.getPackageName(), small ? R.layout.ikona_small : R.layout.ikona_wide);
    try {
      JSONArray a = items(ctx); List<WidgetLogic.Ic> L = list(a); int i = WidgetLogic.iconOfDay(L, d, WidgetLogic.slot(java.time.LocalTime.now().getHour())); JSONObject x = a.getJSONObject(i);
      r.setImageViewBitmap(R.id.i_img, image(ctx, x.getString("img"), small ? 360 : 420));
      String t = x.getString("t"); Fit f = new Fit(ctx);
      r.setTextViewText(R.id.i_title, t);
      if (small) { float q = f.best(t, w - 24, 46, 13, 9, true, false, 1, 3); sp(r, R.id.i_title, q > 0 ? q : 9); }
      else {
        String why = why(x, L.get(i), d); float bw = w * 0.6f - 24, whyH = f.measure(why, bw, 11, false, false, 0)[0];
        float q = f.best(t, bw, h - 30 - 16 - 4 - Math.min(whyH, 34) - 18, h >= 250 ? 22 : 18, 10, true, false, 2, 99); sp(r, R.id.i_title, q > 0 ? q : 10);
      }
      r.setContentDescription(R.id.i_img, x.getString("t"));
      if (!small) r.setTextViewText(R.id.i_why, why(x, L.get(i), d));
      r.setOnClickPendingIntent(R.id.i_root, open(ctx, "icons-" + x.getInt("n"), 38));
    } catch (Exception e) { r.setTextViewText(R.id.i_title, "Откройте раздел «Иконы»"); r.setOnClickPendingIntent(R.id.i_root, open(ctx, "icons", 38)); }
    return r;
  }
}

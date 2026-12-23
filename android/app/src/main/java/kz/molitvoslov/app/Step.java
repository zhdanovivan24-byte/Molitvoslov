package kz.molitvoslov.app;

import android.content.Context;
import android.content.SharedPreferences;

/** Стрелка «›» на виджете: сколько раз её нажали в этот час. Свой счёт у каждого виджета на экране;
 *  в следующий час (плановая смена) счёт сбрасывается и виджет возвращается к обычному порядку. */
final class Step {
  private Step() {}
  static SharedPreferences p(Context ctx) { return ctx.getSharedPreferences("widgets", Context.MODE_PRIVATE); }
  static int get(Context ctx, int id, long bucket) {
    String v = p(ctx).getString("st_" + id, "");
    int k = v.indexOf(':'); if (k < 0) return 0;
    try { return Long.parseLong(v.substring(0, k)) == bucket ? Integer.parseInt(v.substring(k + 1)) : 0; } catch (Exception e) { return 0; }
  }
  static void inc(Context ctx, int id, long bucket) { p(ctx).edit().putString("st_" + id, bucket + ":" + (get(ctx, id, bucket) + 1)).apply(); }
  /** Стрелка «‹»: шаг назад, но не раньше текущего (0). */
  static void dec(Context ctx, int id, long bucket) { int v = get(ctx, id, bucket); if (v > 0) put(ctx, id, bucket, v - 1); }
  static void put(Context ctx, int id, long bucket, int v) { p(ctx).edit().putString("st_" + id, bucket + ":" + v).apply(); }
  static void drop(Context ctx, int id) { p(ctx).edit().remove("st_" + id).apply(); }
}

package kz.molitvoslov.app;

import android.content.Context;
import android.graphics.Typeface;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.util.DisplayMetrics;
import android.util.TypedValue;

/** Подбор размера шрифта по мерке самого телефона: текст целиком, без обрезки и многоточия. */
final class Fit {
  final DisplayMetrics dm;
  Fit(Context ctx) { dm = ctx.getResources().getDisplayMetrics(); }
  float px(float dp) { return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, dp, dm); }
  float spx(float sp) { return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, sp, dm); }

  /** Высота текста в dp при ширине wDp и размере sp, и число строк. */
  float[] measure(CharSequence t, float wDp, float sp, boolean serif, boolean bold, float extraDp) {
    TextPaint p = new TextPaint(TextPaint.ANTI_ALIAS_FLAG);
    p.setTextSize(spx(sp));
    p.setTypeface(Typeface.create(serif ? Typeface.SERIF : Typeface.SANS_SERIF, bold ? Typeface.BOLD : Typeface.NORMAL));
    int w = Math.max(1, (int) px(wDp));
    StaticLayout l = StaticLayout.Builder.obtain(t, 0, t.length(), p, w)
        .setAlignment(Layout.Alignment.ALIGN_NORMAL).setLineSpacing(px(extraDp), 1f).setIncludePad(true)
        .setBreakStrategy(Layout.BREAK_STRATEGY_HIGH_QUALITY).setHyphenationFrequency(Layout.HYPHENATION_FREQUENCY_NONE).build();
    // Слово шире строки — не годится: оно разорвётся посреди слова
    for (int i = 0; i < l.getLineCount(); i++) if (l.getLineWidth(i) > w + 1) return new float[]{Float.MAX_VALUE, 99};
    return new float[]{l.getHeight() / dm.density, l.getLineCount()};
  }

  /** Ширина строки в dp. */
  float width(String t, float sp, boolean serif, boolean bold) {
    TextPaint p = new TextPaint(TextPaint.ANTI_ALIAS_FLAG); p.setTextSize(spx(sp));
    p.setTypeface(Typeface.create(serif ? Typeface.SERIF : Typeface.SANS_SERIF, bold ? Typeface.BOLD : Typeface.NORMAL));
    return p.measureText(t) / dm.density;
  }
  /** Высота одной строки в dp. */
  float line(float sp, boolean serif, boolean bold) { return measure("Ж", 1000, sp, serif, bold, 0)[0]; }

  /** Самый крупный размер от mx до mn (шаг 0,5), при котором текст целиком помещается в поле; -1, если не помещается. */
  float best(CharSequence t, float wDp, float hDp, float mx, float mn, boolean serif, boolean bold, float extraDp, int maxLines) {
    for (float sp = mx; sp >= mn - 0.01f; sp -= 0.5f) {
      float[] m = measure(t, wDp, sp, serif, bold, extraDp);
      if (m[0] <= hDp - 1 && m[1] <= maxLines) return sp;
    }
    return -1;
  }
}

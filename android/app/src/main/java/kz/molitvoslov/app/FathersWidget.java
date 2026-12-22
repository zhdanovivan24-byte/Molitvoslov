package kz.molitvoslov.app;

import android.content.Context;
import android.widget.RemoteViews;
import java.time.LocalDate;

/** Виджет «Слово святых отцов»: короткое изречение и источник. */
public class FathersWidget extends BaseWidget {
  @Override RemoteViews build(Context ctx, int size, LocalDate d, int w, int h) {
    String[] s = Texts.SAYINGS[pick(d, Texts.SAYINGS.length)];
    RemoteViews v = new RemoteViews(ctx.getPackageName(), layout(size));
    v.setInt(R.id.root, "setBackgroundResource", R.drawable.bg_fathers);
    v.setTextViewText(R.id.label, "СЛОВО СВЯТЫХ ОТЦОВ");
    v.setTextViewText(R.id.text, fit(s[0], size, w, h, false));
    String who = s[1].contains(",") ? s[1].substring(0, s[1].indexOf(',')) : s[1];
    v.setTextViewText(R.id.src, size == LARGE ? s[1] : who);
    v.setOnClickPendingIntent(R.id.root, open(ctx, "today", 12));
    return v;
  }
}

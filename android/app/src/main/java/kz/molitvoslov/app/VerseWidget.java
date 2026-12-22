package kz.molitvoslov.app;

import android.content.Context;
import android.widget.RemoteViews;
import java.time.LocalDate;

/** Виджет «Стих дня»: стих из Синодального перевода. */
public class VerseWidget extends BaseWidget {
  @Override RemoteViews build(Context ctx, int size, LocalDate d, int w, int h) {
    String[] s = Texts.VERSES[pick(d, Texts.VERSES.length)];
    RemoteViews v = new RemoteViews(ctx.getPackageName(), layout(size));
    v.setInt(R.id.root, "setBackgroundResource", R.drawable.bg_verse);
    v.setTextViewText(R.id.label, "СТИХ ДНЯ · " + Cal.dm(d).toUpperCase());
    v.setTextViewText(R.id.text, fit(s[1], size, w, h, false));
    v.setTextViewText(R.id.src, s[0]);
    v.setOnClickPendingIntent(R.id.root, open(ctx, "bible", 11));
    return v;
  }
}

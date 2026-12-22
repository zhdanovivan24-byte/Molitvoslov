package kz.molitvoslov.app;

import android.content.Context;
import android.widget.RemoteViews;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

/** Виджет «Православный календарь»: дата по новому и старому стилю, праздник или память, пост. */
public class CalendarWidget extends BaseWidget {
  @Override RemoteViews build(Context ctx, int size, LocalDate d, int w, int h) {
    int lay = size == SMALL ? R.layout.cal_small : size == LARGE ? R.layout.cal_large : R.layout.cal_medium;
    RemoteViews v = new RemoteViews(ctx.getPackageName(), lay);
    LocalDate old = d.minusDays(13);
    String wd = Cal.WD[d.getDayOfWeek().getValue() - 1];
    v.setTextViewText(R.id.wday, wd.toUpperCase());
    v.setTextViewText(R.id.day, String.valueOf(d.getDayOfMonth()));
    v.setTextViewText(R.id.month, Cal.MON[d.getMonthValue() - 1] + (size == LARGE ? " " + d.getYear() : ""));
    v.setTextViewText(R.id.old, (size == SMALL ? "ст. ст. " : "по старому стилю ") + Cal.dm(old));
    Object[] f = Cal.fast(d);
    String fast = (String) f[1];
    v.setTextViewText(R.id.fast, size == SMALL ? ((Boolean) f[0] ? (fast.length() <= 20 ? fast : "Постный день") : "Поста нет") : fast);
    if (size != SMALL) {
      List<Cal.Item> items = Cal.day(d);
      StringBuilder b = new StringBuilder();
      int max = size == LARGE ? 4 : 2;
      for (int k = 0; k < items.size() && k < max; k++) { if (b.length() > 0) b.append(size == LARGE ? "\n" : ". "); b.append(items.get(k).n); }
      if (b.length() == 0) b.append(d.getDayOfWeek().getValue() == 7 ? "Воскресный день" : Character.toUpperCase(wd.charAt(0)) + wd.substring(1));
      v.setTextViewText(R.id.feast, b.toString());
    }
    if (size == SMALL && h < 140) v.setViewVisibility(R.id.wday, android.view.View.GONE);
    if (size == MEDIUM) v.setInt(R.id.feast, "setMaxLines", h < 140 ? 2 : 3);
    if (size == LARGE) v.setInt(R.id.feast, "setMaxLines", Math.max(1, (h - 40 - 80 - 60) / 26));
    if (size == LARGE) {
      Cal.Item nx = Cal.nextGreat(d);
      v.setTextViewText(R.id.next, nx == null ? "" : "До праздника «" + nx.n + "» " + Cal.days(ChronoUnit.DAYS.between(d, nx.d)) + ", " + Cal.dm(nx.d));
    }
    v.setOnClickPendingIntent(R.id.root, open(ctx, "calendar", 13));
    return v;
  }
}

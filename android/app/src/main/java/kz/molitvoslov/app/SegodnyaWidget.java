package kz.molitvoslov.app;

import android.content.Context;
import android.widget.RemoteViews;
import java.time.LocalDate;

/** Виджет «Сегодня»: число, день недели, старый стиль, праздник и память святых по календарю приложения, пост. */
public class SegodnyaWidget extends Wid {
  @Override int code() { return 35; }
  @Override RemoteViews build(Context ctx, boolean small, LocalDate d, int w, int h) {
    LocalDate old = d.minusDays(13);
    RemoteViews r = new RemoteViews(ctx.getPackageName(), small ? R.layout.segodnya_small : R.layout.segodnya_wide);
    String wd = Cal.WD[d.getDayOfWeek().getValue() - 1];
    r.setTextViewText(R.id.t_num, String.valueOf(d.getDayOfMonth()));
    r.setTextViewText(R.id.t_wd, wd);
    if (small) r.setTextViewText(R.id.t_mon, Cal.MON[d.getMonthValue() - 1] + "\nст. ст. " + old.getDayOfMonth());
    else { r.setTextViewText(R.id.t_mon, Cal.MON[d.getMonthValue() - 1]); r.setTextViewText(R.id.t_old, "По старому стилю " + Cal.dm(old)); }
    String s = WidgetLogic.saints(d); r.setTextViewText(R.id.t_saint, s.isEmpty() ? "Памяти дня — в календаре приложения" : s);
    r.setTextViewText(R.id.t_fast, (String) Cal.fast(d)[1]);
    r.setOnClickPendingIntent(R.id.t_root, open(ctx, "calendar", 36));
    return r;
  }
}

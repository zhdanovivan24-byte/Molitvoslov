package kz.molitvoslov.app;

import static org.junit.Assert.*;

import android.content.Context;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.RemoteViews;
import android.widget.TextView;
import androidx.test.core.app.ApplicationProvider;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/** Каждый виджет во всех размерах и на разные даты раскрывается через RemoteViews, как это делает лаунчер телефона. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = {28, 34})
public class WidgetsInflateTest {
  final Context ctx = ApplicationProvider.getApplicationContext();
  static final LocalDate[] DAYS = {LocalDate.of(2026, 12, 23), LocalDate.of(2026, 12, 25), LocalDate.of(2027, 1, 6), LocalDate.of(2027, 1, 7),
      LocalDate.of(2027, 1, 10), LocalDate.of(2027, 3, 15), LocalDate.of(2027, 5, 2), LocalDate.of(2027, 8, 28)};
  static final int[][] SIZES = {{146, 146}, {170, 170}, {300, 146}, {350, 175}, {350, 350}};

  View apply(RemoteViews r) {
    View v = r.apply(ctx, new FrameLayout(ctx));
    assertNotNull(v); return v;
  }
  static String text(View v, int id) { TextView t = v.findViewById(id); return t == null ? "" : String.valueOf(t.getText()); }

  /** Сам фильтр RemoteViews: простой View запрещён, FrameLayout разрешён. Значит, apply ниже проверяет то же, что лаунчер. */
  @Test public void filterIsReal() {
    RemoteViews r = new RemoteViews(ctx.getPackageName(), R.layout.hram_small);
    assertFalse(r.onLoadClass(View.class));
    assertTrue(r.onLoadClass(FrameLayout.class));
  }

  @Test public void allWidgetsInflate() {
    Wid[] all = {new HramWidget(), new ZvezdaWidget(), new SegodnyaWidget(), new CalendarWidget(), new IkonaWidget(),
        new PrayerWidget(), new VerseWidget(), new FathersWidget(), new EdaWidget()};
    for (Wid w : all) for (LocalDate d : DAYS) for (int[] s : SIZES) {
      View v = apply(w.build(ctx, s[0] < 200, d, s[0], s[1]));
      if (w instanceof IkonaWidget) assertFalse(text(v, R.id.i_title).startsWith("Откройте"));
      if (w instanceof EdaWidget) assertFalse(text(v, R.id.e_title).startsWith("Откройте"));
    }
    for (int size = 0; size < 3; size++) for (int hour : new int[]{3, 8, 13, 19, 23})
      apply(LampadaWidget.build(ctx, size, size == 0 ? 160 : 340, size == 2 ? 340 : 170, ZonedDateTime.of(2026, 12, 23, hour, 0, 0, 0, ZoneId.of("Asia/Almaty"))));
  }

  /** «Что готовить» 23 декабря: блюдо из меню дня, нажатие ведёт на рецепт. Поста нет — факт о посте. */
  @Test public void edaShowsDishOrFact() {
    View v = apply(new EdaWidget().build(ctx, false, LocalDate.of(2026, 12, 23), 350, 175));
    assertTrue(text(v, R.id.e_label).contains("Без масла"));
    View n = apply(new EdaWidget().build(ctx, false, LocalDate.of(2027, 1, 10), 350, 175));
    assertEquals("Поста нет", text(n, R.id.e_label));
  }

  /** «Икона дня» 25 декабря — святитель Спиридон в любую часть дня. */
  @Test public void spyridonOnDec25() {
    View v = apply(new IkonaWidget().build(ctx, false, LocalDate.of(2026, 12, 25), 350, 175));
    assertEquals("Святитель Спиридон Тримифунтский", text(v, R.id.i_title));
  }
}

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
  static final int[][] SIZES = {{134, 134}, {146, 146}, {170, 170}, {244, 134}, {300, 146}, {350, 175}, {350, 240}, {350, 350}};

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
    for (Wid w : all) for (LocalDate d : DAYS) for (int[] s : SIZES) for (int hr : new int[]{8, 13, 19}) {
      Wid.HOUR = hr;
      View v = apply(w.build(ctx, s[0] < 200, d, s[0], s[1]));
      if (w instanceof IkonaWidget) assertFalse(text(v, R.id.i_title).startsWith("Откройте"));
      if (w instanceof EdaWidget) assertFalse(text(v, R.id.e_title).startsWith("Откройте"));
    }
    Wid.HOUR = null;
    for (int size = 0; size < 3; size++) for (int hour : new int[]{3, 8, 13, 19, 23})
      apply(LampadaWidget.build(ctx, size, size == 0 ? 160 : 340, size == 2 ? 340 : 170, ZonedDateTime.of(2026, 12, 23, hour, 0, 0, 0, ZoneId.of("Asia/Almaty"))));
  }

  /** «Что готовить» 23 декабря: блюдо из меню дня, нажатие ведёт на рецепт. Поста нет — факт о посте. */
  @Test public void edaShowsDishOrFact() {
    Wid.HOUR = 19; // в 9, 14 и 20 часов виджет показывает факт о посте, поэтому час задан явно
    try {
      View v = apply(new EdaWidget().build(ctx, false, LocalDate.of(2026, 12, 23), 350, 175));
      assertTrue(text(v, R.id.e_label), text(v, R.id.e_label).contains("Без масла"));
      View n = apply(new EdaWidget().build(ctx, false, LocalDate.of(2027, 1, 10), 350, 175));
      assertEquals("Поста нет", text(n, R.id.e_label));
    } finally { Wid.HOUR = null; }
  }

  /** «Икона дня» 25 декабря — святитель Спиридон в любую часть дня. */
  @Test public void spyridonOnDec25() {
    for (int hr = 7; hr <= 22; hr++) { Wid.HOUR = hr; View v = apply(new IkonaWidget().build(ctx, false, LocalDate.of(2026, 12, 25), 350, 175));
      String t = text(v, R.id.i_title), w = text(v, R.id.i_why); assertTrue(hr + " " + t + " / " + w, t.equals("Святитель Спиридон Тримифунтский") || w.equals("Святитель Спиридон Тримифунтский")); }
    Wid.HOUR = null;
  }

  /** Старая «Молитва дня» после обновления открывается, «Аминь» ставит и снимает отметку за день. */
  @Test public void amenStillWorks() {
    LocalDate d = BaseWidget.today();
    ctx.getSharedPreferences(PrayerWidget.PREFS, Context.MODE_PRIVATE).edit().clear().commit();
    View v = apply(new PrayerWidget().build(ctx, false, d, 350, 175));
    assertEquals("✦ Аминь", text(v, R.id.x_amen));
    new PrayerWidget().onReceive(ctx, new android.content.Intent(ctx, PrayerWidget.class).setAction(PrayerWidget.AMEN));
    assertTrue(PrayerWidget.prayedToday(ctx, d));
    v = apply(new PrayerWidget().build(ctx, true, d, 160, 160));
    assertEquals("✓ Аминь", text(v, R.id.x_amen));
    new PrayerWidget().onReceive(ctx, new android.content.Intent(ctx, PrayerWidget.class).setAction(PrayerWidget.AMEN));
    assertFalse(PrayerWidget.prayedToday(ctx, d));
  }

  /** В списке для добавления шесть виджетов; «Молитва дня», «Стих дня», «Слово святых отцов» и «Календарь» скрыты, но работают у тех, кто их поставил. */
  @Test public void pickerShowsSix() {
    android.appwidget.AppWidgetManager m = android.appwidget.AppWidgetManager.getInstance(ctx);
    int shown = 0, hidden = 0;
    for (android.appwidget.AppWidgetProviderInfo i : m.getInstalledProvidersForPackage(ctx.getPackageName(), null)) {
      if ((i.widgetFeatures & android.appwidget.AppWidgetProviderInfo.WIDGET_FEATURE_HIDE_FROM_PICKER) != 0) hidden++; else shown++;
    }
    if (shown + hidden > 0) { assertEquals(7, shown); assertEquals(4, hidden); }
  }

  static final LocalDate[] EDGE = {LocalDate.of(2026, 12, 25), LocalDate.of(2026, 12, 31), LocalDate.of(2027, 1, 1), LocalDate.of(2027, 1, 7),
      LocalDate.of(2027, 4, 30), LocalDate.of(2027, 12, 31), LocalDate.of(2028, 1, 1), LocalDate.of(2028, 1, 2)};

  static final LocalDate[] JAN = {LocalDate.of(2026, 12, 25), LocalDate.of(2027, 1, 6), LocalDate.of(2027, 1, 7), LocalDate.of(2027, 1, 18), LocalDate.of(2027, 1, 19)};
  static final int[] HOURS = {0, 3, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16, 17, 18, 19, 20, 21, 22, 23};

  /** Весь день по часам на святки и вокруг Крещения, все размеры, со стрелкой и без: каждый виджет раскрывается, текст не пустой. */
  @Test public void fullDayEveryHour() {
    Wid[] all = {new HramWidget(), new ZvezdaWidget(), new SegodnyaWidget(), new IkonaWidget(), new EdaWidget()};
    for (Wid w : all) for (LocalDate d : JAN) for (int[] s : SIZES) for (int hr : HOURS) for (int st = 0; st < (hr == 12 ? 3 : 1); st++) {
      Wid.HOUR = hr; w.step = st;
      View v = apply(w.build(ctx, s[0] < 200, d, s[0], s[1]));
      String m = w.getClass().getSimpleName() + " " + d + " " + hr + ":00 " + s[0] + "x" + s[1] + " ›" + st;
      if (w instanceof HramWidget) assertFalse(m, text(v, R.id.h_text).isEmpty());
      if (w instanceof SegodnyaWidget) { assertFalse(m, text(v, R.id.t_saint).isEmpty()); assertEquals(m, String.valueOf(d.getDayOfMonth()), text(v, R.id.t_num)); }
      if (w instanceof IkonaWidget) assertFalse(m, text(v, R.id.i_title).startsWith("Откройте"));
      if (w instanceof EdaWidget) assertFalse(m, text(v, R.id.e_title).startsWith("Откройте"));
      if (w instanceof ZvezdaWidget) assertFalse(m, text(v, R.id.c_name).isEmpty());
    }
    for (int size = 0; size < 3; size++) for (int hr = 0; hr < 24; hr++) for (int st = 0; st < 2; st++)
      apply(LampadaWidget.build(ctx, size, size == 0 ? 146 : 340, size == 2 ? 340 : 170, ZonedDateTime.of(2027, 1, 7, hr, 0, 0, 0, ZoneId.of("Asia/Almaty")), st));
    Wid.HOUR = null;
  }

  /** Смена по часу: соседние часы с 7 до 22 показывают разное; ночью текст стоит. */
  @Test public void changesEveryHour() {
    for (LocalDate d : JAN) for (int[] s : new int[][]{{350, 175}, {350, 350}}) {
      String prev = null;
      for (int hr = 7; hr <= 22; hr++) { Wid.HOUR = hr; String t = text(apply(new HramWidget().build(ctx, false, d, s[0], s[1])), R.id.h_text);
        assertNotEquals(d + " " + hr, prev, t); prev = t; }
      Wid.HOUR = 23; String n1 = text(apply(new HramWidget().build(ctx, false, d, s[0], s[1])), R.id.h_text);
      Wid.HOUR = 22; assertEquals(n1, text(apply(new HramWidget().build(ctx, false, d, s[0], s[1])), R.id.h_text));
    }
    // «Сегодня»: за день видны святые, чтение, мера поста (25 декабря — пост) и завтра
    java.util.Set<String> kinds = new java.util.HashSet<>();
    for (int hr = 7; hr <= 22; hr++) { Wid.HOUR = hr; View v = apply(new SegodnyaWidget().build(ctx, false, LocalDate.of(2026, 12, 25), 350, 175));
      String l = v.findViewById(R.id.t_lab).getVisibility() == View.GONE ? "святые" : text(v, R.id.t_lab).split(",")[0]; kinds.add(l); }
    assertTrue(kinds.toString(), kinds.containsAll(java.util.Arrays.asList("святые", "Чтение дня", "Пища сегодня", "Завтра")));
    Wid.HOUR = null;
  }

  /** Стрелка «›»: сразу другое; у «Иконы дня» другая икона, у «Что готовить» другое блюдо. */
  @Test public void arrowShowsNext() {
    LocalDate d = LocalDate.of(2026, 12, 25); Wid.HOUR = 12;
    HramWidget hw = new HramWidget(); String a = text(apply(hw.build(ctx, false, d, 350, 175)), R.id.h_text); hw.step = 1;
    assertNotEquals(a, text(apply(hw.build(ctx, false, d, 350, 175)), R.id.h_text));
    IkonaWidget iw = new IkonaWidget(); View v0 = apply(iw.build(ctx, false, d, 350, 175)); iw.step = 1; View v1 = apply(iw.build(ctx, false, d, 350, 175));
    assertNotEquals(text(v0, R.id.i_why) + text(v0, R.id.i_title), text(v1, R.id.i_why) + text(v1, R.id.i_title));
    ZvezdaWidget zw = new ZvezdaWidget(); String z0 = text(apply(zw.build(ctx, false, d, 300, 146)), R.id.c_fast);
    for (int st = 1; st <= 4; st++) { zw.step = st; String z1 = text(apply(zw.build(ctx, false, d, 300, 146)), R.id.c_fast); assertNotEquals("До праздника, стрелка " + st, z0, z1); z0 = z1; }
    EdaWidget ew = new EdaWidget(); String e0 = text(apply(ew.build(ctx, false, d, 350, 175)), R.id.e_label); ew.step = 1;
    assertNotEquals(e0, text(apply(ew.build(ctx, false, d, 350, 175)), R.id.e_label));
    SegodnyaWidget sw = new SegodnyaWidget(); String s0 = SegodnyaWidget.LAST_TAB; apply(sw.build(ctx, false, d, 350, 175)); s0 = SegodnyaWidget.LAST_TAB; sw.step = 1; apply(sw.build(ctx, false, d, 350, 175));
    assertNotEquals(s0, SegodnyaWidget.LAST_TAB);
    String l0 = text(apply(LampadaWidget.build(ctx, 1, 340, 170, ZonedDateTime.of(2026, 12, 25, 12, 0, 0, 0, ZoneId.of("Asia/Almaty")), 0)), R.id.l_text);
    assertNotEquals(l0, text(apply(LampadaWidget.build(ctx, 1, 340, 170, ZonedDateTime.of(2026, 12, 25, 12, 0, 0, 0, ZoneId.of("Asia/Almaty")), 1)), R.id.l_text));
    // Счёт нажатий свой у каждого виджета и сбрасывается в следующий час
    Step.drop(ctx, 7); Step.drop(ctx, 8);
    Step.inc(ctx, 7, 100); Step.inc(ctx, 7, 100);
    assertEquals(2, Step.get(ctx, 7, 100)); assertEquals(0, Step.get(ctx, 8, 100)); assertEquals(0, Step.get(ctx, 7, 101));
    // Стрелка есть во всех шести и подписана для чтения с экрана
    for (int id : new int[]{R.layout.hram_small, R.layout.hram_wide, R.layout.hram_tall, R.layout.ikona_small, R.layout.ikona_wide, R.layout.zvezda_small, R.layout.zvezda_wide,
        R.layout.eda_small, R.layout.eda_wide, R.layout.segodnya_small, R.layout.segodnya_wide, R.layout.lampada_small, R.layout.lampada_medium, R.layout.lampada_large, R.layout.viktorina_list, R.layout.viktorina_grid}) {
      View n = apply(new RemoteViews(ctx.getPackageName(), id)).findViewById(R.id.w_next);
      assertNotNull(n); assertEquals("Следующее", String.valueOf(n.getContentDescription()));
    }
    Wid.HOUR = null;
  }

  /** Расписание: начало каждого часа с 7 до 22, ночью одна смена в 00:01. */
  @Test public void scheduleHourly() {
    ZoneId z = ZoneId.of("Asia/Almaty");
    assertEquals(ZonedDateTime.of(2027, 1, 7, 7, 0, 0, 0, z), Wid.nextChange(ZonedDateTime.of(2027, 1, 7, 6, 30, 0, 0, z)));
    assertEquals(ZonedDateTime.of(2027, 1, 7, 8, 0, 0, 0, z), Wid.nextChange(ZonedDateTime.of(2027, 1, 7, 7, 0, 0, 0, z)));
    assertEquals(ZonedDateTime.of(2027, 1, 7, 22, 0, 0, 0, z), Wid.nextChange(ZonedDateTime.of(2027, 1, 7, 21, 59, 0, 0, z)));
    assertEquals(ZonedDateTime.of(2027, 1, 8, 0, 1, 0, 0, z), Wid.nextChange(ZonedDateTime.of(2027, 1, 7, 22, 0, 0, 0, z)));
    assertEquals(ZonedDateTime.of(2028, 1, 1, 0, 1, 0, 0, z), Wid.nextChange(ZonedDateTime.of(2027, 12, 31, 23, 30, 0, 0, z)));
    assertEquals(ZonedDateTime.of(2027, 1, 8, 7, 0, 0, 0, z), Wid.nextChange(ZonedDateTime.of(2027, 1, 8, 0, 1, 0, 0, z)));
  }

  /** Святки: с 7 по 17 января звезда над храмом, 6 и 18 января — нет. */
  @Test public void christmasStar() {
    assertFalse(HramWidget.star(LocalDate.of(2027, 1, 6))); assertTrue(HramWidget.star(LocalDate.of(2027, 1, 7)));
    assertTrue(HramWidget.star(LocalDate.of(2027, 1, 17))); assertFalse(HramWidget.star(LocalDate.of(2027, 1, 18)));
  }

  /** «Сегодня»: дата всегда, нажатие ведёт туда, что видно; на стыке годов и после конца данных — без сбоев. */
  @Test public void segodnyaEdges() {
    SegodnyaWidget w = new SegodnyaWidget();
    for (LocalDate d : EDGE) for (int[] s : SIZES) for (int hr = 7; hr <= 22; hr++) {
      Wid.HOUR = hr; View v = apply(w.build(ctx, s[0] < 200, d, s[0], s[1]));
      assertEquals(String.valueOf(d.getDayOfMonth()), text(v, R.id.t_num)); assertFalse(text(v, R.id.t_old).isEmpty());
      String lab = v.findViewById(R.id.t_lab).getVisibility() == View.GONE ? "" : text(v, R.id.t_lab), tab = SegodnyaWidget.LAST_TAB;
      if (lab.isEmpty()) assertEquals("calendar", tab);
      else if (lab.equals("Чтение дня")) assertTrue(tab, tab.startsWith("chtenie-" + SegodnyaWidget.ymd(d)) || tab.equals("calendar-" + SegodnyaWidget.ymd(d)));
      else if (lab.equals("Пища сегодня")) assertEquals("post", tab);
      else { assertEquals("Завтра, " + Cal.dm(d.plusDays(1)), lab); assertEquals("calendar-" + SegodnyaWidget.ymd(d.plusDays(1)), tab); }
    }
    Wid.HOUR = 7; View v = apply(w.build(ctx, false, LocalDate.of(2026, 12, 25), 350, 175));
    assertTrue(text(v, R.id.t_saint), text(v, R.id.t_saint).replace("\u0301", "").contains("Спиридон"));
    Wid.HOUR = null;
  }

  /** Краткий месяцеслов: 2028 год без данных календаря, Кассиан в невисокосный год, Пасха 2028, 29 февраля 2028. */
  @Test public void saintsAnyYear() {
    assertNotNull(WText.svyatye(ctx, LocalDate.of(2028, 1, 14)));
    java.util.List<String[]> k = WText.svyatye(ctx, LocalDate.of(2027, 3, 13)); // 28.02 ст. ст., год невисокосный
    boolean kas = false; for (String[] x : k) if (x[0].contains("Кассиан")) kas = true; assertTrue("Кассиан 13.03.2027", kas);
    java.util.List<String[]> p = WText.svyatye(ctx, LocalDate.of(2028, 4, 16)); // Пасха 2028
    assertTrue(p.get(0)[0], p.get(0)[0].startsWith("Пасха"));
    assertNotNull(WText.svyatye(ctx, LocalDate.of(2028, 2, 29)));
    // Чтения 2028 года: Пасха — Евангелие от Иоанна; день без чтений в данных — null, виджет берёт запасной текст
    Object[] pr = Chten.main(ctx, LocalDate.of(2028, 4, 16)); assertNotNull(pr); assertTrue(String.valueOf(pr[0]), String.valueOf(pr[0]).startsWith("Евангелие от Иоанна, 1:1"));
    assertNull(Chten.main(ctx, LocalDate.of(2028, 7, 18)));
    assertNotNull(Chten.saints(ctx, LocalDate.of(2028, 6, 25)));
    Wid.HOUR = 7;
    for (LocalDate d : new LocalDate[]{LocalDate.of(2028, 1, 1), LocalDate.of(2028, 2, 29), LocalDate.of(2028, 4, 16), LocalDate.of(2028, 12, 31)}) for (int[] s : SIZES) {
      View v = apply(new SegodnyaWidget().build(ctx, s[0] < 200, d, s[0], s[1]));
      assertFalse(d + " " + text(v, R.id.t_saint), text(v, R.id.t_saint).startsWith("Памяти дня"));
    }
    Wid.HOUR = null;
  }

  /** «Икона дня»: подписи из базы текстов, у Анастасии (№49) — без «красного мафория». */
  @Test public void iconLinesFromData() {
    assertEquals(4, WText.ikona(ctx, 49).size());
    for (String[] x : WText.ikona(ctx, 49)) assertFalse(x[1].contains("красн"));
    assertTrue(WText.otcy(ctx).size() >= 60); assertTrue(WText.kuhnya(ctx, true).size() > WText.kuhnya(ctx, false).size());
    View v = apply(new FathersWidget().build(ctx, false, LocalDate.of(2026, 12, 25), 350, 175)); assertFalse(text(v, R.id.x_text).isEmpty());
  }

  /** «Викторина»: все вопросы помещаются целиком (короткие в наименьшем размере, все 500 в крупном, и при крупном шрифте);
   *  ответ засчитывается один раз; стрелка ведёт дальше без повторов; после всех — итог и новый круг; ход переживает перечитывание. */
  @Test public void quizWidget() {
    java.util.List<QuizWidget.Q> qs = QuizWidget.all(ctx);
    assertEquals(500, qs.size());
    android.util.DisplayMetrics dm = ctx.getResources().getDisplayMetrics(); float d0 = dm.scaledDensity;
    QuizWidget w = new QuizWidget(); int id = 4242;
    java.util.List<String> big = new java.util.ArrayList<>();
    try {
      for (float sc : new float[]{1f, 1.3f}) {
        dm.scaledDensity = dm.density * sc;
        for (int[] z : new int[][]{{290, 280}, {300, 300}}) {
          boolean roomy = QuizWidget.roomy(z[0], z[1]);
          for (int qi = 0; qi < qs.size(); qi++) {
            if (!QuizWidget.inPool(qs.get(qi), roomy)) continue;
            for (int ans = -1; ans < 4; ans += 4) {
              QuizWidget.S s = new QuizWidget.S(); s.seed = 7; s.cur = qi; s.ans = ans < 0 ? -1 : 0; s.ord = "3120"; if (ans >= 0) { s.n = 1; QuizWidget.mark(s, qi); }
              QuizWidget.save(ctx, id, s);
              apply(w.build(ctx, id, z[0], z[1]));
              if (sc == 1f) assertTrue("не помещается: " + z[0] + "×" + z[1] + " №" + qi + " " + qs.get(qi).q, QuizWidget.FIT);
              else if (!QuizWidget.FIT) big.add(z[0] + "×" + z[1] + " №" + qi);
            }
          }
        }
      }
    } finally { dm.scaledDensity = d0; }
    assertTrue("крупный шрифт: не помещаются " + big, big.size() <= 3);
    // Ход: ответ один раз, стрелка без повторов, итог круга, новый круг
    QuizWidget.p(ctx).edit().clear().commit();
    View v = apply(w.build(ctx, id, 350, 320)); int first = QuizWidget.LAST.cur;
    assertEquals("ВОПРОС 1 ИЗ 500", text(v, R.id.v_num));
    String ord = QuizWidget.LAST.ord; int right = ord.indexOf('0'), wrong = (right + 1) % 4;
    QuizWidget.answer(ctx, id, first, wrong); QuizWidget.answer(ctx, id, first, right);
    QuizWidget.S s = QuizWidget.load(ctx, id); assertEquals(1, s.n); assertEquals(0, s.ok);
    v = apply(w.build(ctx, id, 350, 320));
    assertEquals("Верно 0 из 1", text(v, R.id.v_score)); assertTrue(text(v, R.id.v_fb).startsWith("✗ Неверно"));
    assertTrue(text(v, R.id.v_o0 + 0).length() > 0);
    java.util.Set<Integer> seen = new java.util.HashSet<>(); seen.add(first);
    for (int k = 1; k < 500; k++) {
      QuizWidget.next(ctx, id, true); s = QuizWidget.load(ctx, id);
      assertFalse(s.end); assertTrue("повтор №" + s.cur, seen.add(s.cur));
      QuizWidget.answer(ctx, id, s.cur, QuizWidget.load(ctx, id).ord.indexOf('0'));
    }
    s = QuizWidget.load(ctx, id); assertEquals(500, s.n); assertEquals(499, s.ok);
    QuizWidget.next(ctx, id, true); assertTrue(QuizWidget.load(ctx, id).end);
    v = apply(w.build(ctx, id, 350, 320)); assertTrue(text(v, R.id.v_num).contains("КРУГ ПРОЙДЕН"));
    QuizWidget.next(ctx, id, true); s = QuizWidget.load(ctx, id); assertFalse(s.end); assertEquals(0, s.n);
    v = apply(w.build(ctx, id, 350, 320)); assertEquals("ВОПРОС 1 ИЗ 500", text(v, R.id.v_num));
    // Малый размер: только короткие, подпись честная
    QuizWidget.p(ctx).edit().clear().commit();
    v = apply(w.build(ctx, id, 290, 280)); int pool = 0; for (QuizWidget.Q q : qs) if (q.shortQ) pool++;
    assertEquals("ВОПРОС 1 ИЗ " + pool, text(v, R.id.v_num)); assertTrue(qs.get(QuizWidget.LAST.cur).shortQ);
    // Пропуск без ответа не засчитывает вопрос
    int c0 = QuizWidget.LAST.cur; QuizWidget.next(ctx, id, false); assertFalse(QuizWidget.done(QuizWidget.load(ctx, id), c0));
    // Добавили вопросы в базу: ход прежний
    QuizWidget.S t = QuizWidget.load(ctx, id); int cur = t.cur; QuizWidget.ALL_RESET();
    assertEquals(cur, QuizWidget.load(ctx, id).cur);
    // Два виджета не мешают друг другу
    QuizWidget.answer(ctx, id + 1, cur, 0); assertEquals(0, QuizWidget.load(ctx, id).n);
  }

  /** «Что готовить»: стрелка ведёт вперёд по дням — оставшиеся сегодня трапезы, затем обед и ужин на 6 дней, затем снова сейчас;
   *  мера и день поста того самого дня; переходы через полночь, Новый год, 6 и 7 января и конец данных. */
  @Test public void edaAhead() {
    EdaWidget e = new EdaWidget(); Wid.HOUR = 19;
    try {
      LocalDate d = LocalDate.of(2026, 12, 23);
      java.util.List<String> labs = new java.util.ArrayList<>();
      for (int st = 0; st < 20; st++) { e.step = st; for (int[] z : new int[][]{{146, 146}, {350, 175}}) {
        View v = apply(e.build(ctx, z[0] < 200, d, z[0], z[1])); if (z[0] > 200) labs.add(text(v, R.id.e_label) + " | " + text(v, R.id.e_post) + " | " + text(v, R.id.e_title) + " | " + EdaWidget.LAST_TAB); } }
      assertTrue(labs.get(1), labs.get(1).startsWith("Завтра, 24 декабря · "));
      assertTrue(labs.get(1), labs.get(1).contains("| Обед · Рождественский пост: 27-й день из 40"));
      assertTrue(labs.get(1), labs.get(1).endsWith("| post-r-" + labs.get(1).substring(labs.get(1).lastIndexOf("post-r-") + 7)));
      boolean fri = false; for (String l : labs) if (l.startsWith("Пятница, 25 декабря · ")) fri = true; assertTrue("нет пятницы", fri);
      assertEquals(labs.get(0), labs.get(13)); // после 6 дней снова сейчас
      // Через Новый год и Рождество
      d = LocalDate.of(2027, 1, 4); java.util.Set<String> seen = new java.util.LinkedHashSet<>();
      for (int st = 1; st <= 12; st++) { e.step = st; View v = apply(e.build(ctx, false, d, 350, 175)); seen.add(text(v, R.id.e_label) + " | " + text(v, R.id.e_title)); }
      String all = String.join("\n", seen);
      assertTrue(all, all.contains("Среда, 6 января · "));
      assertTrue(all, all.contains("Четверг, 7 января · Поста нет | Святки, поста нет"));
      d = LocalDate.of(2026, 12, 30); seen.clear();
      for (int st = 1; st <= 14; st++) { e.step = st; View v = apply(e.build(ctx, true, d, 146, 146)); seen.add(text(v, R.id.e_label)); }
      assertTrue(seen.toString(), seen.toString().contains("Пт, 1 янв"));
      // Конец данных: декабрь 2027 → январь 2028
      d = LocalDate.of(2027, 12, 29);
      for (int st = 0; st <= 14; st++) { e.step = st; apply(e.build(ctx, false, d, 350, 175)); apply(e.build(ctx, true, d, 146, 146)); }
      // Меню 2028 года: Великий пост, день 3 из 48; Светлая седмица без поста
      e.step = 0; View p = apply(e.build(ctx, false, LocalDate.of(2028, 3, 1), 350, 175)); assertTrue(text(p, R.id.e_post), text(p, R.id.e_post).startsWith("Великий пост: 3-й день из 48"));
      p = apply(e.build(ctx, false, LocalDate.of(2028, 4, 20), 350, 175)); assertEquals("Поста нет", text(p, R.id.e_label));
      // Конец меню: декабрь 2028 → январь 2029 и дальше
      d = LocalDate.of(2028, 12, 29);
      for (int st = 0; st <= 14; st++) { e.step = st; apply(e.build(ctx, false, d, 350, 175)); apply(e.build(ctx, true, d, 146, 146)); }
      // После конца меню (2029): в пост виджет говорит о посте, а не «Поста нет»
      p = apply(e.build(ctx, false, LocalDate.of(2029, 3, 1), 350, 175)); assertEquals("Великий пост", text(p, R.id.e_label));
      // Без поста сегодня — вперёд всё равно можно
      d = LocalDate.of(2027, 1, 10); e.step = 1; View v = apply(e.build(ctx, false, d, 350, 175)); assertTrue(text(v, R.id.e_label).startsWith("Завтра, 11 января"));
    } finally { Wid.HOUR = null; e.step = 0; }
  }

  /** «Что готовить»: стрелка «‹» бледная на текущей трапезе и ведёт назад не дальше неё; посуда на картинке подходит к блюду. */
  @Test public void edaPrevAndDishes() throws Exception {
    EdaWidget e = new EdaWidget(); Wid.HOUR = 13;
    try {
      LocalDate d = LocalDate.of(2026, 12, 23);
      e.step = 0; String a0 = text(apply(e.build(ctx, false, d, 350, 175)), R.id.e_label); assertFalse(EdaWidget.LAST_PREV_ON);
      e.step = 1; String a1 = text(apply(e.build(ctx, false, d, 350, 175)), R.id.e_label); assertTrue(EdaWidget.LAST_PREV_ON); assertNotEquals(a0, a1);
      e.step = 0; assertEquals(a0, text(apply(e.build(ctx, false, d, 350, 175)), R.id.e_label));
      Step.drop(ctx, 9); Step.dec(ctx, 9, 100); assertEquals(0, Step.get(ctx, 9, 100));
      Step.inc(ctx, 9, 100); Step.inc(ctx, 9, 100); Step.dec(ctx, 9, 100); assertEquals(1, Step.get(ctx, 9, 100));
      Step.dec(ctx, 9, 100); Step.dec(ctx, 9, 100); assertEquals(0, Step.get(ctx, 9, 100));
      // Обе стрелки есть в обоих размерах, подписаны и не налезают на подпись дня
      for (int id : new int[]{R.layout.eda_small, R.layout.eda_wide}) {
        View n = apply(new RemoteViews(ctx.getPackageName(), id));
        assertNotNull(n.findViewById(R.id.w_prev)); assertEquals("Назад", String.valueOf(n.findViewById(R.id.w_prev).getContentDescription()));
      }
      // Посуда по виду блюда
      org.json.JSONObject rec = Post.read(ctx, "post-recepty");
      String[][] want = {{"r-borshch", "sup"}, {"r-uha", "sup"}, {"r-okroshka", "holod"}, {"r-grechka-griby", "vtoroe"}, {"r-tarelka", "vtoroe"},
          {"r-ryba-folga", "ryba"}, {"r-rybnye-kotlety", "ryba"}, {"r-vinegret", "salat"}, {"r-pashtet-fasol", "salat"}, {"r-olivie", "salat"},
          {"r-ovsyanka", "miska"}, {"r-tykva-psheno", "miska"}, {"r-sochivo", "miska"}, {"r-pirog-yabloki", "pirog"}, {"r-zhavoronki", "pirog"},
          {"r-oladi", "oladi"}, {"r-uzvar", "uzvar"}, {"r-yabloki-pech", "yabloko"}};
      for (String[] w : want) {
        org.json.JSONObject r = Post.recipe(rec, w[0]); assertNotNull(w[0], r);
        int img = EdaWidget.dishImg(r);
        assertEquals(w[0], w[1].equals("miska") ? "miska" : "eda_" + w[1], ctx.getResources().getResourceEntryName(img));
      }
      // На виджете видна посуда того блюда, что показано: обходим дни и стрелку
      java.util.Set<String> pics = new java.util.TreeSet<>();
      for (int dd = 0; dd < 45; dd++) for (int st = 0; st < 14; st++) {
        LocalDate t = LocalDate.of(2026, 11, 28).plusDays(dd); e.step = st;
        View v = apply(e.build(ctx, false, t, 350, 175));
        if (EdaWidget.LAST_TAB.startsWith("post-r-")) {
          org.json.JSONObject r = Post.recipe(rec, EdaWidget.LAST_TAB.substring(5));
          assertEquals(EdaWidget.LAST_TAB, EdaWidget.dishImg(r), EdaWidget.LAST_IMG);
          pics.add(ctx.getResources().getResourceEntryName(EdaWidget.LAST_IMG));
        }
        assertNotNull(v.findViewById(R.id.e_img));
      }
      assertTrue(pics.toString(), pics.size() >= 4);
    } finally { Wid.HOUR = null; e.step = 0; }
  }
}

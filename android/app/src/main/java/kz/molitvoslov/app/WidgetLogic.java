package kz.molitvoslov.app;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

/** Расчёты виджетов без Android: икона дня (как на вкладке «Сегодня»), отсчёт до праздника, день поста. */
final class WidgetLogic {
  /** Карточка иконы: номер, даты ("MM-DD", "P+N", "YYYY-MM-DD", "S<MM-DD") и подписи к ним. */
  static final class Ic { final int n; final String[] d, why; Ic(int n, String[] d, String[] why) { this.n = n; this.d = d; this.why = why; } }

  /** Дата карточки в году y, так же, как icDate() на странице (29 февраля в обычный год — 1 марта). */
  static LocalDate icDate(String d, int y) {
    if (d.startsWith("P")) return Cal.pascha(y).plusDays(Integer.parseInt(d.substring(1).replace("+", "")));
    if (d.startsWith("S<")) { LocalDate t = icDate(d.substring(2), y); int w = t.getDayOfWeek().getValue() % 7; return t.minusDays(w == 0 ? 7 : w); }
    if (d.matches("\\d{4}-\\d{2}-\\d{2}")) return LocalDate.parse(d);
    String[] p = d.split("-"); return LocalDate.of(y, 1, 1).plusMonths(Integer.parseInt(p[0]) - 1).plusDays(Integer.parseInt(p[1]) - 1);
  }
  static int hit(Ic x, LocalDate t) { for (int i = 0; i < x.d.length; i++) if (icDate(x.d[i], t.getYear()).equals(t)) return i; return -1; }

  /** Индекс иконы дня в списке карточек с картинкой: сначала праздник этого дня, иначе по кругу от номера дня в году. */
  /** Часть дня для смены иконы: 0 — до 11 часов, 1 — с 11 до 17, 2 — с 17 до полуночи. Как на «Сегодня» в приложении. */
  static int slot(int hour) { return hour < 11 ? 0 : hour < 17 ? 1 : 2; }
  static int iconOfDay(List<Ic> L, LocalDate t) { return iconOfDay(L, t, 0); }
  /** В день памяти — её икона весь день; иначе три разные подряд по кругу: утром, днём и вечером. */
  static int iconOfDay(List<Ic> L, LocalDate t, int slot) {
    int best = -1;
    for (int i = 0; i < L.size(); i++) {
      int h = hit(L.get(i), t); if (h < 0) continue;
      if (best < 0) { best = i; continue; }
      int hb = hit(L.get(best), t);
      if (h < hb || (h == hb && L.get(i).n < L.get(best).n)) best = i;
    }
    return best >= 0 ? best : (t.getDayOfYear() * 3 + slot) % L.size();
  }

  /** Великие праздники в родительном падеже для «… дней до …». */
  static String gen(String n) {
    switch (n) {
      case "Рождество Христово": return "Рождества Христова";
      case "Крещение Господне": return "Крещения Господня";
      case "Сретение Господне": return "Сретения Господня";
      case "Благовещение Пресвятой Богородицы": return "Благовещения Пресвятой Богородицы";
      case "Преображение Господне": return "Преображения Господня";
      case "Успение Пресвятой Богородицы": return "Успения Пресвятой Богородицы";
      case "Рождество Пресвятой Богородицы": return "Рождества Пресвятой Богородицы";
      case "Воздвижение Креста Господня": return "Воздвижения Креста Господня";
      case "Введение во храм Пресвятой Богородицы": return "Введения во храм Пресвятой Богородицы";
      case "Пасха. Светлое Христово Воскресение": return "Пасхи";
      case "Вход Господень в Иерусалим": return "Входа Господня в Иерусалим";
      case "Вознесение Господне": return "Вознесения Господня";
      case "День Святой Троицы": return "Дня Святой Троицы";
      default: return n;
    }
  }
  /** Короткое имя для строки «Сегодня …». */
  static String nom(String n) { return n.equals("Пасха. Светлое Христово Воскресение") ? "Пасха Христова" : n; }

  /** Ближайший великий праздник: сегодня (дней 0) или впереди. {имя, дата, дней}. */
  static Object[] countdown(LocalDate t) {
    Cal.Item best = null;
    for (int y = t.getYear(); y <= t.getYear() + 1; y++) for (Cal.Item f : Cal.feasts(y))
      if (f.great && !f.d.isBefore(t) && (best == null || f.d.isBefore(best.d))) best = f;
    return new Object[]{best.n, best.d, ChronoUnit.DAYS.between(t, best.d)};
  }

  /** Многодневный пост: {название, день по счёту, всего дней} или null. */
  static Object[] fastDay(LocalDate t) {
    int y = t.getYear(); LocalDate P = Cal.pascha(y);
    List<Object[]> L = new ArrayList<>();
    L.add(new Object[]{"Рождественский пост", LocalDate.of(y - 1, 11, 28), LocalDate.of(y, 1, 6)});
    L.add(new Object[]{"Рождественский пост", LocalDate.of(y, 11, 28), LocalDate.of(y + 1, 1, 6)});
    L.add(new Object[]{"Великий пост", P.minusDays(48), P.minusDays(1)});
    L.add(new Object[]{"Петров пост", P.plusDays(57), LocalDate.of(y, 7, 11)});
    L.add(new Object[]{"Успенский пост", LocalDate.of(y, 8, 14), LocalDate.of(y, 8, 27)});
    for (Object[] f : L) {
      LocalDate a = (LocalDate) f[1], b = (LocalDate) f[2];
      if (!b.isBefore(a) && !t.isBefore(a) && !t.isAfter(b)) return new Object[]{f[0], ChronoUnit.DAYS.between(a, t) + 1, ChronoUnit.DAYS.between(a, b) + 1};
    }
    return null;
  }

  /** «день», «дня», «дней» для числа n. */
  static String dayWord(long n) { long a = n % 10, b = n % 100; return a == 1 && b != 11 ? "день" : a >= 2 && a <= 4 && (b < 10 || b >= 20) ? "дня" : "дней"; }
  /** Строка памятей дня без повторов (праздник, подвижная память, месяцеслов). */
  static String saints(LocalDate d) {
    List<String> out = new ArrayList<>();
    for (Cal.Item it : Cal.day(d)) {
      String key = it.n.replaceAll("^(Свт|Св|Прп|Мч|Мчч|Сщмч|Блж|Прав|Ап|Вмч|Вмц)\\.? ?", "").split("[ ,.]")[0];
      boolean dup = false; for (String o : out) if (key.length() > 3 && o.contains(key)) dup = true;
      if (!dup) out.add(it.n);
    }
    return String.join("; ", out);
  }
}

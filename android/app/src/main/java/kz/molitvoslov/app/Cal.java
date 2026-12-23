package kz.molitvoslov.app;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Православный календарь: те же правила, что на вкладке «Сегодня» (праздники, памяти, посты). */
final class Cal {
  private Cal() {}
  static final String[] MON = {"января","февраля","марта","апреля","мая","июня","июля","августа","сентября","октября","ноября","декабря"};
  static final String[] WD = {"понедельник","вторник","среда","четверг","пятница","суббота","воскресенье"};
  static final String[][] MENO_LIST = {
    {"01-01", "Мч. Вонифатия. Прп. Илии Муромца"},
    {"01-02", "Сщмч. Игнатия Богоносца. Прав. Иоанна Кронштадтского"},
    {"01-03", "Свт. Петра, митрополита Московского"},
    {"01-04", "Вмц. Анастасии Узорешительницы"},
    {"01-05", "Десяти мучеников Критских"},
    {"01-06", "Прмц. Евгении"},
    {"01-08", "Собор Пресвятой Богородицы"},
    {"01-09", "Апостола первомученика Стефана"},
    {"01-10", "Двадцати тысяч мучеников Никомидийских"},
    {"01-11", "Четырнадцати тысяч младенцев, от Ирода избиенных"},
    {"01-12", "Мц. Анисии"},
    {"01-13", "Прп. Мелании Римляныни"},
    {"01-15", "Прп. Серафима Саровского"},
    {"01-16", "Прор. Малахии"},
    {"01-17", "Собор семидесяти апостолов"},
    {"01-20", "Собор Иоанна Предтечи"},
    {"01-25", "Мц. Татианы"},
    {"02-06", "Блж. Ксении Петербургской"},
    {"02-12", "Собор вселенских учителей Василия Великого, Григория Богослова и Иоанна Златоуста"},
    {"02-24", "Сщмч. Власия Севастийского"},
    {"03-09", "Первое и второе обретение главы Иоанна Предтечи"},
    {"03-22", "Сорока мучеников Севастийских"},
    {"05-06", "Вмч. Георгия Победоносца"},
    {"05-21", "Апостола Иоанна Богослова"},
    {"05-22", "Перенесение мощей свт. Николая Чудотворца"},
    {"05-24", "Равноапп. Кирилла и Мефодия"},
    {"06-03", "Равноапп. Константина и Елены"},
    {"07-08", "Блгвв. Петра и Февронии Муромских"},
    {"07-17", "Царственных страстотерпцев"},
    {"07-18", "Обретение мощей прп. Сергия Радонежского"},
    {"07-21", "Казанской иконы Божией Матери"},
    {"07-28", "Равноап. князя Владимира"},
    {"08-01", "Обретение мощей прп. Серафима Саровского"},
    {"08-02", "Пророка Илии"},
    {"08-09", "Вмч. Пантелеимона"},
    {"08-14", "Происхождение Честных Древ Креста Господня"},
    {"08-29", "Перенесение Нерукотворного образа Господа"},
    {"10-08", "Прп. Сергия Радонежского"},
    {"10-09", "Апостола Иоанна Богослова"},
    {"11-04", "Казанской иконы Божией Матери"},
    {"11-08", "Вмч. Димитрия Солунского"},
    {"11-21", "Собор Архистратига Михаила"},
    {"12-07", "Вмц. Екатерины"},
    {"12-13", "Апостола Андрея Первозванного"},
    {"12-17", "Вмц. Варвары"},
    {"12-20", "Свт. Амвросия Медиоланского"},
    {"12-21", "Прп. Патапия. Апостолов от семидесяти Сосфена, Аполлоса и иных"},
    {"12-22", "Зачатие праведной Анной Пресвятой Богородицы"},
    {"12-23", "Мчч. Мины, Ермогена и Евграфа"},
    {"12-24", "Прп. Даниила Столпника"},
    {"12-26", "Мчч. Евстратия, Авксентия, Евгения, Мардария и Ореста"},
    {"12-27", "Мчч. Фирса, Левкия и Каллиника"},
    {"12-28", "Свт. Стефана Сурожского"},
    {"12-29", "Пророка Аггея"},
    {"12-30", "Пророка Даниила и трёх отроков"},
    {"12-31", "Мч. Севастиана и дружины его"}
  };
  static final Map<String, String> MENO = new HashMap<>();
  static { for (String[] r : MENO_LIST) MENO.put(r[0], r[1]); }

  static final class Item { final LocalDate d; final String n; final boolean great;
    Item(LocalDate d, String n, boolean g) { this.d = d; this.n = n; this.great = g; } }

  /** Пасха по юлианскому пасхалиону, +13 дней (1900–2099). */
  static LocalDate pascha(int y) {
    int a = y % 4, b = y % 7, c = y % 19, d = (19 * c + 15) % 30, e = (2 * a + 4 * b - d + 34) % 7, s = d + e + 114;
    return LocalDate.of(y, s / 31, s % 31 + 1).plusDays(13);
  }
  static LocalDate md(int y, int m, int d) { return LocalDate.of(y, m, d); }

  static List<Item> feasts(int y) {
    LocalDate P = pascha(y);
    List<Item> f = new ArrayList<>();
    f.add(new Item(md(y,1,7),"Рождество Христово",true)); f.add(new Item(md(y,1,14),"Обрезание Господне. Свт. Василия Великого",false));
    f.add(new Item(md(y,1,6),"Рождественский сочельник",false)); f.add(new Item(md(y,1,18),"Крещенский сочельник",false));
    f.add(new Item(md(y,1,19),"Крещение Господне",true)); f.add(new Item(md(y,2,15),"Сретение Господне",true)); f.add(new Item(md(y,4,7),"Благовещение Пресвятой Богородицы",true));
    f.add(new Item(md(y,7,7),"Рождество Иоанна Предтечи",false)); f.add(new Item(md(y,7,12),"Свв. апостолов Петра и Павла",false));
    f.add(new Item(md(y,8,19),"Преображение Господне",true)); f.add(new Item(md(y,8,28),"Успение Пресвятой Богородицы",true));
    f.add(new Item(md(y,9,11),"Усекновение главы Иоанна Предтечи",false)); f.add(new Item(md(y,9,21),"Рождество Пресвятой Богородицы",true));
    f.add(new Item(md(y,9,27),"Воздвижение Креста Господня",true)); f.add(new Item(md(y,10,14),"Покров Пресвятой Богородицы",false));
    f.add(new Item(md(y,12,4),"Введение во храм Пресвятой Богородицы",true)); f.add(new Item(md(y,12,19),"Свт. Николая Чудотворца",false)); f.add(new Item(md(y,12,25),"Свт. Спиридона Тримифунтского",false));
    f.add(new Item(P,"Пасха. Светлое Христово Воскресение",true)); f.add(new Item(P.minusDays(7),"Вход Господень в Иерусалим",true));
    f.add(new Item(P.plusDays(39),"Вознесение Господне",true)); f.add(new Item(P.plusDays(49),"День Святой Троицы",true));
    f.add(new Item(P.minusDays(49),"Прощёное воскресенье",false)); f.add(new Item(P.minusDays(48),"Начало Великого поста",false));
    return f;
  }

  static LocalDate sunIn(int y, int m, int a, int b) {
    for (int d = a; d <= b; d++) { LocalDate x = md(y, m, d); if (x.getDayOfWeek() == DayOfWeek.SUNDAY) return x; }
    return null;
  }

  static List<Item> movable(int y) {
    LocalDate P = pascha(y);
    Object[][] o = {
      {-77,"Неделя о Закхее"},{-70,"Неделя о мытаре и фарисее"},{-63,"Неделя о блудном сыне"},{-57,"Вселенская родительская (мясопустная) суббота"},
      {-56,"Неделя о Страшном Суде"},{-42,"Неделя Торжества Православия"},{-35,"Неделя свт. Григория Паламы"},{-28,"Неделя Крестопоклонная"},
      {-21,"Неделя прп. Иоанна Лествичника"},{-14,"Неделя прп. Марии Египетской"},{-8,"Лазарева суббота"},{-3,"Великий Четверг"},{-2,"Великая Пятница"},{-1,"Великая Суббота"},
      {7,"Антипасха. Неделя апостола Фомы"},{9,"Радоница"},{14,"Неделя жен-мироносиц"},{21,"Неделя о расслабленном"},{24,"Преполовение Пятидесятницы"},
      {28,"Неделя о самаряныне"},{35,"Неделя о слепом"},{42,"Неделя святых отцов I Вселенского Собора"},{48,"Троицкая родительская суббота"},
      {50,"День Святого Духа"},{56,"Неделя всех святых"},{63,"Неделя всех святых, в земле Русской просиявших"}
    };
    List<Item> r = new ArrayList<>();
    for (Object[] x : o) r.add(new Item(P.plusDays((Integer) x[0]), (String) x[1], false));
    add(r, sunIn(y, 12, 24, 30), "Неделя святых праотец");
    add(r, sunIn(y, 12, 31, 31), "Неделя святых отец, пред Рождеством"); add(r, sunIn(y, 1, 1, 6), "Неделя святых отец, пред Рождеством"); // пред Рождеством этого года и следующего
    add(r, sunIn(y, 1, 8, 13), "Неделя по Рождестве Христовом"); add(r, sunIn(y, 1, 14, 18), "Неделя пред Богоявлением"); add(r, sunIn(y, 1, 20, 25), "Неделя по Богоявлении");
    LocalDate best = null; for (int k = -3; k <= 3; k++) { LocalDate x = md(y, 2, 7).plusDays(k); if (x.getDayOfWeek() == DayOfWeek.SUNDAY) best = x; }
    add(r, best, "Собор новомучеников и исповедников Церкви Русской");
    LocalDate x = md(y, 11, 7); while (x.getDayOfWeek() != DayOfWeek.SATURDAY) x = x.minusDays(1); add(r, x, "Дмитриевская родительская суббота");
    return r;
  }
  static void add(List<Item> r, LocalDate d, String n) { if (d != null) r.add(new Item(d, n, false)); }

  static boolean in(LocalDate t, LocalDate a, LocalDate b) { return !t.isBefore(a) && !t.isAfter(b); }

  /** [пост ли (true/false), описание]. */
  static Object[] fast(LocalDate d) {
    int y = d.getYear(); LocalDate P = pascha(y); long off = ChronoUnit.DAYS.between(P, d);
    int w = d.getDayOfWeek().getValue(); // 1 пн … 7 вс
    if (in(d, md(y,1,7), md(y,1,17))) return new Object[]{false, "Святки, поста нет"};
    if (off >= 1 && off <= 6) return new Object[]{false, "Светлая седмица, поста нет"};
    if (off >= 50 && off <= 56) return new Object[]{false, "Троицкая седмица, поста нет"};
    if (off >= -69 && off <= -64) return new Object[]{false, "Сплошная седмица, поста нет"};
    if (off >= -55 && off <= -50) return new Object[]{true, "Сырная седмица (Масленица): без мяса"};
    if (off >= -48 && off <= -1) return new Object[]{true, off >= -6 ? "Страстная седмица Великого поста" : "Великий пост"};
    if (!d.isBefore(md(y,11,28)) || !d.isAfter(md(y,1,6))) return new Object[]{true, "Рождественский пост"};
    if (off >= 57 && in(d, P.plusDays(57), md(y,7,11))) return new Object[]{true, "Петров пост"};
    if (in(d, md(y,8,14), md(y,8,27))) return new Object[]{true, "Успенский пост"};
    if (d.equals(md(y,1,18)) || d.equals(md(y,9,11)) || d.equals(md(y,9,27))) return new Object[]{true, "Постный день"};
    if (w == 3 || w == 5) return new Object[]{true, "Постный день (" + WD[w - 1] + ")"};
    return new Object[]{false, "Поста нет"};
  }

  /** Праздники и памяти дня: сначала великие и подвижные, затем память по месяцеслову. */
  static List<Item> day(LocalDate d) {
    List<Item> r = new ArrayList<>();
    for (Item f : feasts(d.getYear())) if (f.d.equals(d)) r.add(f);
    for (Item f : movable(d.getYear())) if (f.d.equals(d)) r.add(f);
    String m = MENO.get(String.format("%02d-%02d", d.getMonthValue(), d.getDayOfMonth()));
    if (m != null) r.add(new Item(d, m, false));
    return r;
  }

  /** Ближайший великий праздник после дня d. */
  static Item nextGreat(LocalDate d) {
    Item best = null;
    for (int y = d.getYear(); y <= d.getYear() + 1; y++) for (Item f : feasts(y))
      if (f.great && f.d.isAfter(d) && (best == null || f.d.isBefore(best.d))) best = f;
    return best;
  }

  static String dm(LocalDate d) { return d.getDayOfMonth() + " " + MON[d.getMonthValue() - 1]; }
  static String days(long n) { long a = n % 10, b = n % 100;
    return n + " " + (a == 1 && b != 11 ? "день" : a >= 2 && a <= 4 && (b < 10 || b >= 20) ? "дня" : "дней"); }
}

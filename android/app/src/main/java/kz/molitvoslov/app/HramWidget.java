package kz.molitvoslov.app;

import android.content.Context;
import android.view.View;
import android.widget.RemoteViews;
import java.time.LocalDate;

/** Виджет «Храм»: храм по временам года, утром и днём при дневном небе, вечером с горящими окнами и звёздами;
 *  с 7 по 17 января над храмом Вифлеемская звезда. Стих о доме Божием и молитве каждый час (тексты из data/vidzhety.json),
 *  «›» сразу показывает следующий, нажатие открывает стих в Библии. */
public class HramWidget extends Wid {
  /** Запас на случай, если файла данных нет: стихи дословно из Библии приложения. */
  static final String[][] VERSES = {
    {"Пс 121:1", "Возрадовался я, когда сказали мне: «пойдем в дом Господень»."},
    {"Пс 83:2", "Как вожделенны жилища Твои, Господи сил!"},
    {"Пс 25:8", "Господи! возлюбил я обитель дома Твоего и место жилища славы Твоей."},
    {"Пс 92:5", "Откровения Твои несомненно верны. Дому Твоему, Господи, принадлежит святость на долгие дни."},
    {"Пс 83:5", "Блаженны живущие в доме Твоем: они непрестанно будут восхвалять Тебя."},
    {"Пс 83:11", "Ибо один день во дворах Твоих лучше тысячи. Желаю лучше быть у порога в доме Божием, нежели жить в шатрах нечестия."},
    {"Пс 64:5", "Блажен, кого Ты избрал и приблизил, чтобы он жил во дворах Твоих. Насытимся благами дома Твоего, святаго храма Твоего."},
    {"Пс 5:8", "А я, по множеству милости Твоей, войду в дом Твой, поклонюсь святому храму Твоему в страхе Твоем."},
    {"Пс 131:7", "Пойдем к жилищу Его, поклонимся подножию ног Его."},
    {"Пс 140:2", "Да направится молитва моя, как фимиам, пред лице Твое, воздеяние рук моих — как жертва вечерняя."},
    {"Ис 56:7", "Я приведу на святую гору Мою и обрадую их в Моем доме молитвы; всесожжения их и жертвы их будут благоприятны на жертвеннике Моем, ибо дом Мой назовется домом молитвы для всех народов."},
    {"Быт 28:17", "И убоялся и сказал: как страшно сие место! это не иное что, как дом Божий, это врата небесные."},
    {"1 Кор 3:16", "Разве не знаете, что вы храм Божий, и Дух Божий живет в вас?"},
    {"Пс 133:2", "Воздвигните руки ваши к святилищу, и благословите Господа."},
    {"Пс 137:2", "Поклоняюсь пред святым храмом Твоим и славлю имя Твое за милость Твою и за истину Твою, ибо Ты возвеличил слово Твое превыше всякого имени Твоего."},
    {"Лк 24:53", "И пребывали всегда в храме, прославляя и благословляя Бога. Аминь."},
    {"Пс 117:26", "Благословен грядущий во имя Господне! Благословляем вас из дома Господня."},
    {"Пс 41:5", "Вспоминая об этом, изливаю душу мою, потому что я ходил в многолюдстве, вступал с ними в дом Божий со гласом радости и славословия празднующего сонма."},
    {"Пс 42:3", "Пошли свет Твой и истину Твою; да ведут они меня и приведут на святую гору Твою и в обители Твои."},
    {"Пс 83:3", "Истомилась душа моя, желая во дворы Господни; сердце мое и плоть моя восторгаются к Богу живому."},
    {"Пс 95:6", "Слава и величие пред лицем Его, сила и великолепие во святилище Его."},
    {"3 Цар 8:29", "Да будут очи Твои отверсты на храм сей день и ночь, на сие место, о котором Ты сказал: «Мое имя будет там»; услышь молитву, которою будет молиться раб Твой на месте сем."},
    {"Пс 47:10", "Мы размышляли, Боже, о благости Твоей посреди храма Твоего."},
    {"Пс 121:9", "Ради дома Господа, Бога нашего, желаю блага тебе."},
    {"Пс 64:3", "Ты слышишь молитву; к Тебе прибегает всякая плоть."},
  };
  /** Время года по месяцу: 0 зима, 1 весна, 2 лето, 3 осень. */
  static int season(LocalDate d) { int m = d.getMonthValue(); return m == 12 || m <= 2 ? 0 : m <= 5 ? 1 : m <= 8 ? 2 : 3; }
  static final String[] NAME = {"Зима", "Весна", "Лето", "Осень"};
  static final String[] PART = {"утро", "день", "вечер"};
  /** Небо: [время года][часть дня]. */
  static final int[][] BG = {
    {R.drawable.bg_h_zima_0, R.drawable.bg_h_zima_1, R.drawable.bg_h_zima_2},
    {R.drawable.bg_h_vesna_0, R.drawable.bg_h_vesna_1, R.drawable.bg_h_vesna_2},
    {R.drawable.bg_h_leto_0, R.drawable.bg_h_leto_1, R.drawable.bg_h_leto_2},
    {R.drawable.bg_h_osen_0, R.drawable.bg_h_osen_1, R.drawable.bg_h_osen_2}};
  /** Храм: днём окна тёмные, вечером горят. */
  static final int[][] ART = {
    {R.drawable.hram_zima_d, R.drawable.hram_zima_v}, {R.drawable.hram_vesna_d, R.drawable.hram_vesna_v},
    {R.drawable.hram_leto_d, R.drawable.hram_leto_v}, {R.drawable.hram_osen_d, R.drawable.hram_osen_v}};
  /** Земля под храмом, как в рисунке: днём и вечером. */
  static final int[][] GROUND = {{R.drawable.bg_g_zima_d, R.drawable.bg_g_zima_v}, {R.drawable.bg_g_vesna_d, R.drawable.bg_g_vesna_v},
    {R.drawable.bg_g_leto_d, R.drawable.bg_g_leto_v}, {R.drawable.bg_g_osen_d, R.drawable.bg_g_osen_v}};
  /** Текст и подписи: утром и днём тёмные (подписи тёмно-синие, контраст не ниже 7 на всём небе), вечером светлые. */
  static final int[] INK = {0xFF2A2118, 0xFF2A2118, 0xFFF6EAD6}, ACC = {0xFF1C2A4A, 0xFF1C2A4A, 0xFFE7C27A};

  /** Номер стиха среди подходящих: каждый час следующий (16 смен в день), стрелка добавляет шаги. */
  static int verseIndex(LocalDate d, int hi, int step, int n) { return (int) Math.floorMod(d.toEpochDay() * 16 + hi + step, (long) n); }
  /** Святки: с Рождества до кануна Крещения звезда над храмом. */
  static boolean star(LocalDate d) { return d.getMonthValue() == 1 && d.getDayOfMonth() >= 7 && d.getDayOfMonth() <= 17; }

  @Override int code() { return 31; }
  @Override RemoteViews build(Context ctx, boolean small, LocalDate d, int w, int h) {
    int s = season(d), slot = WidgetLogic.slot(hour()); boolean eve = slot == 2; Fit f = new Fit(ctx);
    // Стих целиком: берём из тех, что помещаются в поле (малый — над храмом, широкий — слева от храма)
    // Высокий (от 200dp): стих на всю ширину сверху, храм справа внизу; низкий широкий: стих слева, храм справа
    boolean tall = !small && h >= 200;
    float bw = small ? w - 28 : tall ? w - 36 : w * 0.56f - 24, bh = small ? h - 12 - 58 - 16 - 6 : tall ? h - 14 - 16 - 16 - 79 - 4 : h - 32 - 16 - 4 - 16;
    float mx = small ? 15 : tall ? 24 : 18, mn = small ? 10.5f : 12;
    java.util.List<String[]> ok = new java.util.ArrayList<>(); java.util.List<Float> sz = new java.util.ArrayList<>();
    for (String[] x : WText.hram(ctx)) { float q = f.best(x[1], bw, bh, mx, mn, true, false, 2, 99); if (q > 0) { ok.add(x); sz.add(q); } }
    if (ok.isEmpty()) { ok.add(new String[]{VERSES[1][0], VERSES[1][1], "-1", "1", "1"}); sz.add(10f); }
    int vi = verseIndex(d, hourIndex(), step, ok.size()); String[] v = ok.get(vi);
    RemoteViews r = new RemoteViews(ctx.getPackageName(), small ? R.layout.hram_small : tall ? R.layout.hram_tall : R.layout.hram_wide);
    r.setInt(R.id.h_root, "setBackgroundResource", BG[s][slot]);
    r.setImageViewResource(R.id.h_church, star(d) ? (eve ? R.drawable.hram_zima_v_z : R.drawable.hram_zima_d_z) : ART[s][eve ? 1 : 0]);
    r.setImageViewResource(R.id.w_next, eve ? R.drawable.next_l : R.drawable.next_d);
    r.setInt(R.id.h_ground, "setBackgroundResource", GROUND[s][eve ? 1 : 0]);
    r.setViewVisibility(R.id.h_stars, eve ? View.VISIBLE : View.GONE);
    r.setTextViewText(R.id.h_label, small ? v[0] : "Храм · " + NAME[s].toLowerCase() + ", " + PART[slot]);
    r.setTextViewText(R.id.h_text, v[1]); r.setTextViewText(R.id.h_ref, v[0]); sp(r, R.id.h_text, sz.get(vi));
    r.setTextColor(R.id.h_text, INK[slot]); r.setTextColor(R.id.h_label, ACC[slot]); r.setTextColor(R.id.h_ref, ACC[slot]);
    r.setOnClickPendingIntent(R.id.h_root, open(ctx, Integer.parseInt(v[2]) >= 0 ? "stih-" + v[2] + "-" + v[3] + "-" + v[4] : "bible", 32));
    return r;
  }
}

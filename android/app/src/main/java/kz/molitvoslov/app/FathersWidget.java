package kz.molitvoslov.app;

/** Виджет «Слово святых отцов»: изречение и кто сказал, на светлом фоне с пером. */
public class FathersWidget extends TxtWidget {
  @Override int code() { return 43; }
  @Override Look look() { Look k = new Look(); k.bg = R.drawable.bg_fathers; k.ink = 0xFF2E2620; k.acc = 0xFF2F4A6E; k.art = 1; k.label = "Слово святых отцов"; k.tab = "today"; return k; }
  @Override String[][] items(boolean small) {
    // Изречения из data/vidzhety.json (с автором); нет файла — прежние, вшитые в код
    java.util.List<String[]> o = WText.otcy(ctx0);
    if (!o.isEmpty()) { String[][] r = new String[o.size()][]; for (int i = 0; i < r.length; i++) r[i] = new String[]{o.get(i)[0], o.get(i)[1].substring(0, 1).toUpperCase() + o.get(i)[1].substring(1)}; return r; }
    String[][] r = new String[Texts.SAYINGS.length][];
    for (int i = 0; i < r.length; i++) { String w = Texts.SAYINGS[i][1]; r[i] = new String[]{Texts.SAYINGS[i][0], small && w.contains(",") ? w.substring(0, w.indexOf(',')) : w}; }
    return r;
  }
}

package kz.molitvoslov.app;

/** Виджет «Стих дня»: стих из Синодального перевода на тёмно-зелёном фоне с открытой книгой. */
public class VerseWidget extends TxtWidget {
  @Override int code() { return 41; }
  @Override Look look() { Look k = new Look(); k.bg = R.drawable.bg_verse; k.ink = 0xFFF4EEDC; k.acc = 0xFFE7C27A; k.art = 2; k.label = "Стих дня"; k.tab = "bible"; return k; }
  @Override String[][] items(boolean small) { String[][] r = new String[Texts.VERSES.length][]; for (int i = 0; i < r.length; i++) r[i] = new String[]{Texts.VERSES[i][1], Texts.VERSES[i][0]}; return r; }
}

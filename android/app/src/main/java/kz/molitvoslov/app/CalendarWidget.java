package kz.molitvoslov.app;

/** Прежний «Православный календарь»: у тех, кто его поставил, он остаётся на месте и выглядит как «Сегодня». В списке виджетов скрыт. */
public class CalendarWidget extends SegodnyaWidget {
  @Override int code() { return 47; }
}

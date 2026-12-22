package kz.molitvoslov.app;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;
import java.time.LocalDate;
import java.time.ZoneId;

/** Виджет «Молитва дня»: молитва на каждый день и дата по новому и старому стилю. */
public class PrayerWidget extends AppWidgetProvider {
  static final String MIDNIGHT = "kz.molitvoslov.app.MIDNIGHT";
  static final String[][] PRAYERS = {
    {"Молитва Иисусова", "Господи Иисусе Христе, Сыне Божий, помилуй мя грешнаго."},
    {"Трисвятое", "Святый Боже, Святый Крепкий, Святый Безсмертный, помилуй нас."},
    {"Славословие", "Слава Тебе, Боже наш, слава Тебе."},
    {"Богородице Дево", "Богородице Дево, радуйся, Благодатная Марие, Господь с Тобою; благословена Ты в женах и благословен плод чрева Твоего, яко Спаса родила еси душ наших."},
    {"Царю Небесный", "Царю Небесный, Утешителю, Душе истины, Иже везде сый и вся исполняяй, Сокровище благих и жизни Подателю, прииди и вселися в ны, и очисти ны от всякия скверны, и спаси, Блаже, души наша."},
    {"Достойно есть", "Достойно есть яко воистину блажити Тя, Богородицу, Присноблаженную и Пренепорочную и Матерь Бога нашего. Честнейшую Херувим и славнейшую без сравнения Серафим, без истления Бога Слова рождшую, сущую Богородицу Тя величаем."},
    {"Пресвятая Троице", "Пресвятая Троице, помилуй нас; Господи, очисти грехи наша; Владыко, прости беззакония наша; Святый, посети и исцели немощи наша, имене Твоего ради."},
    {"В руце Твои", "В руце Твои, Господи Иисусе Христе, Боже мой, предаю дух мой: Ты же мя благослови, Ты мя помилуй и живот вечный даруй ми. Аминь."}
  };
  static final String[] MON = {"января","февраля","марта","апреля","мая","июня","июля","августа","сентября","октября","ноября","декабря"};

  @Override public void onUpdate(Context ctx, AppWidgetManager mgr, int[] ids) { for (int id : ids) mgr.updateAppWidget(id, views(ctx)); scheduleMidnight(ctx); }

  @Override public void onReceive(Context ctx, Intent intent) {
    super.onReceive(ctx, intent);
    if (MIDNIGHT.equals(intent.getAction())) {
      AppWidgetManager mgr = AppWidgetManager.getInstance(ctx);
      onUpdate(ctx, mgr, mgr.getAppWidgetIds(new ComponentName(ctx, PrayerWidget.class)));
    }
  }

  static RemoteViews views(Context ctx) {
    LocalDate d = LocalDate.now(ZoneId.systemDefault()), old = d.minusDays(13);
    String[] p = PRAYERS[(int) Math.floorMod(d.toEpochDay(), (long) PRAYERS.length)];
    RemoteViews v = new RemoteViews(ctx.getPackageName(), R.layout.widget_prayer);
    v.setTextViewText(R.id.date, d.getDayOfMonth() + " " + MON[d.getMonthValue() - 1] + " · ст. ст. " + old.getDayOfMonth() + " " + MON[old.getMonthValue() - 1]);
    v.setTextViewText(R.id.title, p[0]);
    v.setTextViewText(R.id.text, p[1]);
    Intent open = new Intent(ctx, MainActivity.class);
    v.setOnClickPendingIntent(R.id.root, PendingIntent.getActivity(ctx, 0, open, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT));
    return v;
  }

  static void scheduleMidnight(Context ctx) {
    AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
    if (am == null) return;
    long at = LocalDate.now(ZoneId.systemDefault()).plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli() + 60000;
    Intent i = new Intent(ctx, PrayerWidget.class).setAction(MIDNIGHT);
    am.set(AlarmManager.RTC, at, PendingIntent.getBroadcast(ctx, 1, i, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT));
  }
}

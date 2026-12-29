package kz.molitvoslov.app;

import static org.junit.Assert.*;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.webkit.WebResourceResponse;
import androidx.test.core.app.ApplicationProvider;
import java.io.File;
import java.io.InputStream;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = {26, 34})
public class OtkrytkiTest {
  final Context c = ApplicationProvider.getApplicationContext();
  final String P = "otkrytki/rozhdestvo-1.jpg"; final String[] real = Otkrytki.bases;
  final AtomicInteger asked = new AtomicInteger(); ServerSocket srv; String base, dead; byte[] jpg = new byte[200000];
  static int size(InputStream in) throws Exception { int n = 0, k; byte[] b = new byte[8192]; while ((k = in.read(b)) > 0) n += k; in.close(); return n; }

  final String V = "otkrytki/zhivaya-rozhdestvo.mp4"; byte[] mp4 = new byte[300000];
  /** Подставной сайт: /ok/ отдаёт открытку, /html/ страницу вместо картинки, /cut/ обрывает на середине, остальное 404. */
  @Before public void up() throws Exception {
    jpg[0] = (byte) 0xFF; jpg[1] = (byte) 0xD8; mp4[4] = 'f'; mp4[5] = 't'; mp4[6] = 'y'; mp4[7] = 'p';
    srv = new ServerSocket(0, 50, InetAddress.getByName("127.0.0.1"));
    Thread t = new Thread(() -> { while (!srv.isClosed()) try (Socket k = srv.accept()) {
      java.io.BufferedReader r = new java.io.BufferedReader(new java.io.InputStreamReader(k.getInputStream())); String u = r.readLine().split(" ")[1]; while (!r.readLine().isEmpty()) { }
      asked.incrementAndGet(); byte[] b = u.startsWith("/html/") ? "<html>....".getBytes() : u.endsWith(".mp4") != u.startsWith("/mix/") ? mp4 : jpg; boolean no = !(u.endsWith(P) || u.endsWith(V)) || u.startsWith("/none/"); java.io.OutputStream o = k.getOutputStream();
      o.write(("HTTP/1.1 " + (no ? "404 Not Found" : "200 OK") + "\r\nConnection: close\r\nContent-Length: " + (no ? 0 : b.length) + "\r\n\r\n").getBytes());
      if (!no) o.write(b, 0, u.startsWith("/cut/") ? b.length / 2 : b.length); o.flush(); k.shutdownOutput();
    } catch (Exception e) { } });
    t.setDaemon(true); t.start(); base = "http://127.0.0.1:" + srv.getLocalPort() + "/";
    ServerSocket z = new ServerSocket(0); dead = "http://127.0.0.1:" + z.getLocalPort() + "/"; z.close();
  }
  @After public void down() throws Exception {
    srv.close(); Otkrytki.bases = real;
    // У каждой проверки своя папка приложения, а FileProvider помнит папку предыдущей: на телефоне папка одна
    java.lang.reflect.Field f = androidx.core.content.FileProvider.class.getDeclaredField("sCache"); f.setAccessible(true); ((java.util.Map<?, ?>) f.get(null)).clear();
  }
  int left() { String[] l = new File(c.getCacheDir(), "otkrytki").list(); return l == null ? 0 : l.length; }

  @Test public void cardsComeOnlyFromOurSites() {
    assertArrayEquals(new String[] { "https://lampada-app.github.io/", "https://zhdanovivan24-byte.github.io/Molitvoslov/" }, real);
  }
  /** В меню телефона уходит сама картинка, целиком, с подписью и правом на чтение; первый адрес не ответил, взят второй. */
  @Test public void sharesThePictureItself() throws Exception {
    Otkrytki.bases = new String[] { dead, base + "ok/" };
    Intent ch = Otkrytki.share(c, P, null, "Текст");
    assertNotNull(ch); assertEquals(Intent.ACTION_CHOOSER, ch.getAction());
    Intent i = ch.getParcelableExtra(Intent.EXTRA_INTENT); Uri u = i.getParcelableExtra(Intent.EXTRA_STREAM);
    assertEquals("image/jpeg", i.getType()); assertEquals("Текст", i.getStringExtra(Intent.EXTRA_TEXT));
    assertEquals("content", u.getScheme()); assertEquals("kz.molitvoslov.app.otkrytki", u.getAuthority());
    assertTrue((i.getFlags() & Intent.FLAG_GRANT_READ_URI_PERMISSION) != 0);
    assertEquals(jpg.length, size(c.getContentResolver().openInputStream(u)));
  }
  /** Открытая однажды картинка дальше берётся из телефона, без сети. */
  @Test public void openedOnceWorksOffline() throws Exception {
    Otkrytki.bases = new String[] { base + "ok/" };
    WebResourceResponse r = Otkrytki.answer(c, P); assertEquals(200, r.getStatusCode()); assertEquals(jpg.length, size(r.getData()));
    Otkrytki.bases = new String[] { dead };
    r = Otkrytki.answer(c, P); assertEquals(200, r.getStatusCode()); assertEquals(jpg.length, size(r.getData())); assertEquals(1, asked.get());
  }
  /** Нет связи, 404, страница вместо картинки, обрыв: ответ 404, в телефоне ничего не остаётся. */
  @Test public void brokenAnswersAreNotKept() {
    for (String b : new String[] { dead, base + "none/", base + "html/", base + "cut/" }) {
      Otkrytki.bases = new String[] { b };
      assertEquals(b, 404, Otkrytki.answer(c, P).getStatusCode()); assertNull(b, Otkrytki.share(c, P, null, "")); assertFalse(b, Otkrytki.save(c, P)); assertEquals(b, 0, left());
    }
  }
  /** Живая открытка уходит как видео, целиком и с понятным именем; странице отдаётся с типом video/mp4. */
  // Тип, который называет FileProvider, здесь не проверить: список типов у подставного Android пуст. Проверено на эмуляторе.
  @Test public void sharesTheMovingCard() throws Exception {
    Otkrytki.bases = new String[] { base + "ok/" };
    WebResourceResponse r = Otkrytki.answer(c, V); assertEquals(200, r.getStatusCode()); assertEquals("video/mp4", r.getMimeType()); assertEquals(mp4.length, size(r.getData()));
    Intent i = Otkrytki.share(c, V, "С Рождеством Христовым.mp4", "Текст").getParcelableExtra(Intent.EXTRA_INTENT); Uri u = i.getParcelableExtra(Intent.EXTRA_STREAM);
    assertEquals("video/mp4", i.getType()); assertEquals(u, i.getClipData().getItemAt(0).getUri());
    assertTrue((i.getFlags() & Intent.FLAG_GRANT_READ_URI_PERMISSION) != 0); assertEquals(mp4.length, size(c.getContentResolver().openInputStream(u)));
    try (android.database.Cursor q = c.getContentResolver().query(u, null, null, null, null)) { assertTrue(q.moveToFirst()); assertEquals("С Рождеством Христовым.mp4", q.getString(q.getColumnIndexOrThrow(android.provider.OpenableColumns.DISPLAY_NAME))); assertEquals(mp4.length, q.getLong(q.getColumnIndexOrThrow(android.provider.OpenableColumns.SIZE))); }
    assertEquals(1, asked.get());
  }
  @Test public void badNamesAndMixedFilesAreRefused() {
    for (String t : new String[] { null, "", "../a.mp4", "а/б.mp4", "С Пасхой.jpg", "С Пасхой.mp4.apk" }) assertEquals(String.valueOf(t), "otkrytka-zhivaya-rozhdestvo.mp4", Otkrytki.shown(V, t));
    Otkrytki.bases = new String[] { base + "mix/" }; // картинка под именем видео и наоборот
    assertNull(Otkrytki.share(c, V, null, "")); assertNull(Otkrytki.share(c, P, null, ""));
  }
  @Test public void refusesOtherPaths() {
    Otkrytki.bases = new String[] { base + "ok/" };
    for (String p : new String[] { null, "", "index.html", "otkrytki/../index.html", "otkrytki/a/b.jpg", "/otkrytki/a.jpg", "otkrytki/rozhdestvo-1-m.jpg", "https://x/otkrytki/a.jpg" }) assertNull(String.valueOf(p), Otkrytki.share(c, p, null, ""));
    assertEquals(0, asked.get());
  }
  /** Мелкие картинки лежат в самом приложении, крупных там нет. */
  @Test public void onlySmallPicturesInside() throws Exception {
    String[] l = c.getAssets().list("www/otkrytki"); assertTrue(l.length >= 24); for (String n : l) assertTrue(n, n.endsWith("-m.jpg"));
  }
}

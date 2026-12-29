package kz.molitvoslov.app;

import static org.junit.Assert.*;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.webkit.WebResourceResponse;
import androidx.test.core.app.ApplicationProvider;
import com.sun.net.httpserver.HttpServer;
import java.io.File;
import java.io.InputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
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
  final AtomicInteger asked = new AtomicInteger(); HttpServer srv; String base, dead; byte[] jpg = new byte[200000];
  static int size(InputStream in) throws Exception { int n = 0, k; byte[] b = new byte[8192]; while ((k = in.read(b)) > 0) n += k; in.close(); return n; }

  /** Подставной сайт: /ok/ отдаёт картинку, /html/ страницу вместо картинки, /cut/ обрывает на середине, остальное 404. */
  @Before public void up() throws Exception {
    jpg[0] = (byte) 0xFF; jpg[1] = (byte) 0xD8;
    srv = HttpServer.create(new InetSocketAddress(InetAddress.getByName("127.0.0.1"), 0), 0);
    srv.createContext("/", x -> {
      asked.incrementAndGet(); String u = x.getRequestURI().getPath(); byte[] b = u.startsWith("/html/") ? "<html>".getBytes() : jpg; boolean cut = u.startsWith("/cut/");
      if (!u.endsWith(P) || u.startsWith("/none/")) { x.sendResponseHeaders(404, -1); x.close(); return; }
      x.sendResponseHeaders(200, b.length); x.getResponseBody().write(b, 0, cut ? b.length / 2 : b.length); if (cut) x.getResponseBody().flush(); x.close();
    });
    srv.start(); base = "http://127.0.0.1:" + srv.getAddress().getPort() + "/";
    java.net.ServerSocket z = new java.net.ServerSocket(0); dead = "http://127.0.0.1:" + z.getLocalPort() + "/"; z.close();
  }
  @After public void down() { srv.stop(0); Otkrytki.bases = real; }
  int left() { String[] l = new File(c.getCacheDir(), "otkrytki").list(); return l == null ? 0 : l.length; }

  @Test public void cardsComeOnlyFromOurSites() {
    assertArrayEquals(new String[] { "https://lampada-app.github.io/", "https://zhdanovivan24-byte.github.io/Molitvoslov/" }, real);
  }
  /** В меню телефона уходит сама картинка, целиком, с подписью и правом на чтение; первый адрес не ответил, взят второй. */
  @Test public void sharesThePictureItself() throws Exception {
    Otkrytki.bases = new String[] { dead, base + "ok/" };
    Intent ch = Otkrytki.share(c, P, "Текст");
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
      assertEquals(b, 404, Otkrytki.answer(c, P).getStatusCode()); assertNull(b, Otkrytki.share(c, P, "")); assertFalse(b, Otkrytki.save(c, P)); assertEquals(b, 0, left());
    }
  }
  @Test public void refusesOtherPaths() {
    Otkrytki.bases = new String[] { base + "ok/" };
    for (String p : new String[] { null, "", "index.html", "otkrytki/../index.html", "otkrytki/a/b.jpg", "/otkrytki/a.jpg", "otkrytki/rozhdestvo-1-m.jpg", "https://x/otkrytki/a.jpg" }) assertNull(String.valueOf(p), Otkrytki.share(c, p, ""));
    assertEquals(0, asked.get());
  }
  /** Мелкие картинки лежат в самом приложении, крупных там нет. */
  @Test public void onlySmallPicturesInside() throws Exception {
    String[] l = c.getAssets().list("www/otkrytki"); assertTrue(l.length >= 24); for (String n : l) assertTrue(n, n.endsWith("-m.jpg"));
  }
}

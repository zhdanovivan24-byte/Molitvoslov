package kz.molitvoslov.app;

import static org.junit.Assert.*;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import androidx.test.core.app.ApplicationProvider;
import java.io.InputStream;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = {26, 34})
public class OtkrytkiTest {
  final Context c = ApplicationProvider.getApplicationContext();
  static int size(InputStream in) throws Exception { int n = 0, k; byte[] b = new byte[8192]; while ((k = in.read(b)) > 0) n += k; in.close(); return n; }

  /** В меню телефона уходит сама картинка, целиком, с подписью и правом на чтение. */
  @Test public void sharesThePictureItself() throws Exception {
    Intent ch = Otkrytki.share(c, "otkrytki/rozhdestvo-1.jpg", "Текст");
    assertNotNull(ch); assertEquals(Intent.ACTION_CHOOSER, ch.getAction());
    Intent i = ch.getParcelableExtra(Intent.EXTRA_INTENT); Uri u = i.getParcelableExtra(Intent.EXTRA_STREAM);
    assertEquals("image/jpeg", i.getType()); assertEquals("Текст", i.getStringExtra(Intent.EXTRA_TEXT));
    assertEquals("content", u.getScheme()); assertEquals("kz.molitvoslov.app.otkrytki", u.getAuthority());
    assertTrue((i.getFlags() & Intent.FLAG_GRANT_READ_URI_PERMISSION) != 0);
    assertEquals(size(c.getAssets().open("www/otkrytki/rozhdestvo-1.jpg")), size(c.getContentResolver().openInputStream(u)));
  }
  @Test public void refusesOtherPaths() {
    for (String p : new String[] { null, "", "index.html", "otkrytki/../index.html", "otkrytki/a/b.jpg", "/otkrytki/a.jpg", "otkrytki/net-takoy.jpg", "https://x/otkrytki/a.jpg" }) assertNull(String.valueOf(p), Otkrytki.share(c, p, ""));
  }
}

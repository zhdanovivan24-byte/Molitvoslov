package kz.proba.priem;
import android.app.Activity; import android.content.Intent; import android.database.Cursor; import android.net.Uri; import android.os.Bundle; import android.util.Log; import android.widget.TextView;
import java.io.InputStream; import java.security.MessageDigest;
/** Проверочная программа: получает открытку как чужое приложение и записывает, что пришло. */
public class P extends Activity {
  @Override protected void onCreate(Bundle b) { super.onCreate(b); String s;
    try { Intent i = getIntent(); Uri u = i.getParcelableExtra(Intent.EXTRA_STREAM); s = "type=" + i.getType() + " resolver=" + getContentResolver().getType(u);
      try (Cursor c = getContentResolver().query(u, null, null, null, null)) { c.moveToFirst(); for (int k = 0; k < c.getColumnCount(); k++) s += " " + c.getColumnName(k) + "=" + c.getString(k); }
      MessageDigest m = MessageDigest.getInstance("SHA-256"); int all = 0; byte[] x = new byte[8192];
      try (InputStream in = getContentResolver().openInputStream(u)) { for (int n; (n = in.read(x)) > 0; ) { m.update(x, 0, n); all += n; } }
      s += " bytes=" + all + " sha="; for (byte q : m.digest()) s += String.format("%02x", q); s += " text=" + ("" + i.getStringExtra(Intent.EXTRA_TEXT)).replace("\n", " / ");
    } catch (Throwable e) { s = "OSHIBKA " + e; }
    Log.i("PRIEM", s); TextView t = new TextView(this); t.setText(s); setContentView(t); }
}

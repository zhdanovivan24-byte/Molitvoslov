package kz.molitvoslov.app;

import android.content.ClipData;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.provider.MediaStore;
import androidx.core.content.FileProvider;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

/** Открытки: картинка из приложения уходит в WhatsApp и другие программы или сохраняется в «Галерею». */
final class Otkrytki {
  private Otkrytki() { }
  /** Только наши открытки: otkrytki/имя.jpg. Любой другой путь со страницы отвергается. */
  static boolean good(String path) { return path != null && path.matches("otkrytki/[a-z0-9][a-z0-9-]{0,40}\\.jpg"); }
  static String name(String path) { return "otkrytka-" + path.substring(path.indexOf('/') + 1); }

  private static void copy(Context c, String path, OutputStream out) throws IOException {
    try (InputStream in = c.getAssets().open("www/" + path); OutputStream o = out) { byte[] b = new byte[8192]; for (int n; (n = in.read(b)) > 0; ) o.write(b, 0, n); }
  }
  /** Меню «Поделиться» с самой картинкой и подписью; null, если путь не наш или файла нет. */
  static Intent share(Context c, String path, String text) {
    if (!good(path)) return null;
    try {
      File dir = new File(c.getCacheDir(), "otkrytki"); dir.mkdirs();
      File f = new File(dir, name(path)); copy(c, path, new FileOutputStream(f));
      Uri u = FileProvider.getUriForFile(c, c.getPackageName() + ".otkrytki", f);
      Intent i = new Intent(Intent.ACTION_SEND); i.setType("image/jpeg"); i.putExtra(Intent.EXTRA_STREAM, u);
      if (text != null && !text.isEmpty()) i.putExtra(Intent.EXTRA_TEXT, text);
      i.setClipData(ClipData.newRawUri("", u)); i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
      return Intent.createChooser(i, "Поделиться открыткой");
    } catch (IOException | IllegalArgumentException e) { return null; }
  }
  /** Сохраняет в «Галерею», папка «Лампада». На Android 8–9 для этого нужно отдельное разрешение, поэтому там кнопки нет. */
  static boolean canSave() { return Build.VERSION.SDK_INT >= 29; }
  static boolean save(Context c, String path) {
    if (!good(path) || !canSave()) return false;
    ContentResolver r = c.getContentResolver(); ContentValues v = new ContentValues();
    v.put(MediaStore.Images.Media.DISPLAY_NAME, name(path)); v.put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg");
    v.put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/Лампада"); v.put(MediaStore.Images.Media.IS_PENDING, 1);
    Uri u = null;
    try {
      u = r.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, v); if (u == null) return false;
      OutputStream o = r.openOutputStream(u); if (o == null) throw new IOException();
      copy(c, path, o);
      v.clear(); v.put(MediaStore.Images.Media.IS_PENDING, 0); r.update(u, v, null, null);
      return true;
    } catch (Exception e) { if (u != null) try { r.delete(u, null, null); } catch (Exception x) { } return false; }
  }
}

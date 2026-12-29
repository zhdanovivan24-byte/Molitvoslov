package kz.molitvoslov.app;

import android.content.ClipData;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.provider.MediaStore;
import android.webkit.WebResourceResponse;
import androidx.core.content.FileProvider;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/** Открытки. В приложении лежат только мелкие картинки (имя-m.jpg), крупная скачивается с нашего сайта, когда её открыли,
 *  и дальше берётся из памяти телефона. Крупная картинка из приложения уходит в WhatsApp и другие программы или сохраняется в «Галерею». */
final class Otkrytki {
  private Otkrytki() { }
  /** Откуда брать крупные картинки: те же адреса, что и для обновлений. */
  static String[] bases = MainActivity.UPD_BASES;
  static final int MAX = 3 << 20;
  /** Только крупные наши открытки: otkrytki/имя.jpg. Любой другой путь со страницы отвергается. */
  static boolean good(String path) { return path != null && path.matches("otkrytki/[a-z0-9][a-z0-9-]{0,40}\\.jpg") && !path.endsWith("-m.jpg"); }
  static String name(String path) { return "otkrytka-" + path.substring(path.indexOf('/') + 1); }

  private static void copy(InputStream from, OutputStream out) throws IOException {
    try (InputStream in = from; OutputStream o = out) { byte[] b = new byte[8192]; for (int n; (n = in.read(b)) > 0; ) o.write(b, 0, n); }
  }
  /** Крупная картинка: из памяти телефона или с сайта; null, если пути нет или связи нет. Не вызывать из главного потока. */
  static File file(Context c, String path) {
    if (!good(path)) return null;
    File dir = new File(c.getCacheDir(), "otkrytki"), f = new File(dir, name(path)); dir.mkdirs();
    if (f.length() > 0) return f;
    for (String b : bases) if (load(b + path, dir, f)) return f;
    return null;
  }
  /** Скачивает целиком во временный файл и только потом даёт ему имя: оборванная картинка не останется. */
  private static boolean load(String url, File dir, File to) {
    HttpURLConnection h = null; File t = null;
    try {
      h = (HttpURLConnection) new URL(url).openConnection();
      h.setConnectTimeout(8000); h.setReadTimeout(12000); h.setInstanceFollowRedirects(false);
      if (h.getResponseCode() != 200) return false;
      int len = h.getContentLength(), all = 0; t = File.createTempFile("ot", ".tmp", dir);
      try (InputStream in = h.getInputStream(); OutputStream o = new FileOutputStream(t)) {
        byte[] b = new byte[8192];
        for (int n; (n = in.read(b)) > 0; ) { if (all == 0 && (n < 2 || (b[0] & 255) != 0xFF || (b[1] & 255) != 0xD8)) return false; all += n; if (all > MAX) return false; o.write(b, 0, n); }
      }
      return all > 0 && (len < 0 || len == all) && t.renameTo(to);
    } catch (IOException e) { return false; } finally { if (t != null) t.delete(); if (h != null) h.disconnect(); }
  }
  /** Ответ странице: сама картинка или 404, если нет связи (страница тогда показывает мелкую картинку и надпись). */
  static WebResourceResponse answer(Context c, String path) {
    java.util.Map<String, String> h = new java.util.HashMap<>(); h.put("Cache-Control", "no-store");
    File f = file(c, path);
    try { if (f != null) return new WebResourceResponse("image/jpeg", null, 200, "OK", h, new FileInputStream(f)); } catch (IOException e) { }
    return new WebResourceResponse("text/plain", "utf-8", 404, "Not Found", h, new java.io.ByteArrayInputStream(new byte[0]));
  }
  /** Меню «Поделиться» с самой картинкой и подписью; null, если путь не наш или картинку не достать. */
  static Intent share(Context c, String path, String text) {
    File f = file(c, path); if (f == null) return null;
    try {
      Uri u = FileProvider.getUriForFile(c, c.getPackageName() + ".otkrytki", f);
      Intent i = new Intent(Intent.ACTION_SEND); i.setType("image/jpeg"); i.putExtra(Intent.EXTRA_STREAM, u);
      if (text != null && !text.isEmpty()) i.putExtra(Intent.EXTRA_TEXT, text);
      i.setClipData(ClipData.newRawUri("", u)); i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
      return Intent.createChooser(i, "Поделиться открыткой");
    } catch (IllegalArgumentException e) { return null; }
  }
  /** Сохраняет в «Галерею», папка «Лампада». На Android 8–9 для этого нужно отдельное разрешение, поэтому там кнопки нет. */
  static boolean canSave() { return Build.VERSION.SDK_INT >= 29; }
  static boolean save(Context c, String path) {
    File f = canSave() ? file(c, path) : null; if (f == null) return false;
    ContentResolver r = c.getContentResolver(); ContentValues v = new ContentValues();
    v.put(MediaStore.Images.Media.DISPLAY_NAME, name(path)); v.put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg");
    v.put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/Лампада"); v.put(MediaStore.Images.Media.IS_PENDING, 1);
    Uri u = null;
    try {
      u = r.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, v); if (u == null) return false;
      OutputStream o = r.openOutputStream(u); if (o == null) throw new IOException();
      copy(new FileInputStream(f), o);
      v.clear(); v.put(MediaStore.Images.Media.IS_PENDING, 0); r.update(u, v, null, null);
      return true;
    } catch (Exception e) { if (u != null) try { r.delete(u, null, null); } catch (Exception x) { } return false; }
  }
}

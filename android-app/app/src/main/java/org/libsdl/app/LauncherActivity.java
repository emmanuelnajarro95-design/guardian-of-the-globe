package org.libsdl.app;

import android.app.Activity;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.widget.Button;
import android.widget.ImageView;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.Locale;
import java.nio.charset.StandardCharsets;
import java.net.URL;

public final class LauncherActivity extends Activity {
    private static final int PICK_ISO = 4101;
    private static final String ISO_KEY = "iso_path";
    private static final String DISC_VERSION_KEY = "disc_version";

    private TextView status;
    private Button play;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(36, 48, 36, 36);
        layout.setBackgroundColor(0xFF07130C);

        ImageView cover = new ImageView(this);
        cover.setAdjustViewBounds(true);
        cover.setScaleType(ImageView.ScaleType.CENTER_CROP);
        cover.setBackgroundColor(0xFF102419);
        layout.addView(cover, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(230)));
        loadCover(cover);

        TextView title = new TextView(this);
        title.setText("BEN 10: PROTECTOR OF EARTH");
        title.setTextColor(0xFFFFFFFF);
        title.setTextSize(22);
        title.setPadding(0, 0, 0, 24);
        layout.addView(title);

        status = new TextView(this);
        status.setTextColor(0xFFB9D7C2);
        status.setTextSize(15);
        status.setPadding(0, 0, 0, 28);
        layout.addView(status);

        Button choose = new Button(this);
        choose.setText("Elegir ISO de PS2");
        choose.setOnClickListener(v -> openIsoPicker());
        layout.addView(choose);

        play = new Button(this);
        play.setText("JUGAR");
        play.setOnClickListener(v -> launchGame());
        layout.addView(play);

        TextView note = new TextView(this);
        note.setText("La ISO se copia al almacenamiento privado de la app. Usa la misma edición y región con la que se generó el perfil.");
        note.setTextColor(0xFF8AA393);
        note.setTextSize(12);
        note.setPadding(0, 28, 0, 0);
        layout.addView(note);

        setContentView(layout);
        refreshState();
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    // Loads the PS2 box-art image from the web and keeps the app usable if offline.
    private void loadCover(ImageView target) {
        Thread thread = new Thread(() -> {
            try {
                URL url = new URL("https://down-br.img.susercontent.com/file/br-11134207-81z1k-mebutlvznaip8b");
                Bitmap bitmap;
                try (InputStream input = url.openStream()) {
                    bitmap = BitmapFactory.decodeStream(input);
                }
                if (bitmap != null) {
                    runOnUiThread(() -> target.setImageBitmap(bitmap));
                }
            } catch (Exception ignored) {
                // The dark placeholder remains visible when the image host is unavailable.
            }
        }, "Ben10-cover-loader");
        thread.setDaemon(true);
        thread.start();
    }

    private void refreshState() {
        String path = getPreferences(MODE_PRIVATE).getString(ISO_KEY, "");
        boolean hasIso = path != null && new File(path).isFile();
        if (BuildConfig.HAS_PS2_GAME_PROFILE) {
            status.setText(hasIso
                ? "Perfil nativo PS2 instalado. ISO lista para iniciar."
                : "Perfil nativo PS2 instalado. Selecciona tu archivo .ISO.");
        } else {
            String version = getPreferences(MODE_PRIVATE).getString(DISC_VERSION_KEY, "");
            status.setText("Runtime PS2 enlazado. Esta APK aún no incluye el código recompilado de Ben 10; por eso no puede iniciar el juego."
                + (version.isEmpty() ? "" : "\\nDisco: " + version));
        }
        play.setEnabled(BuildConfig.HAS_PS2_GAME_PROFILE && hasIso);
    }

    private void openIsoPicker() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        startActivityForResult(intent, PICK_ISO);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != PICK_ISO || resultCode != RESULT_OK || data == null || data.getData() == null) {
            return;
        }
        Uri uri = data.getData();
        String displayName = queryName(uri);
        if (!displayName.toLowerCase(Locale.ROOT).endsWith(".iso")) {
            Toast.makeText(this, "Selecciona una imagen .ISO de PS2.", Toast.LENGTH_LONG).show();
            return;
        }

        status.setText("Copiando la ISO al almacenamiento de la app...");
        new Thread(() -> {
            File folder = new File(getFilesDir(), "ben10");
            File temp = new File(folder, "disc.iso.part");
            File target = new File(folder, "disc.iso");
            String error = null;
            try {
                if (!folder.exists() && !folder.mkdirs()) {
                    throw new IllegalStateException("No se pudo crear la carpeta del juego.");
                }
                InputStream raw = getContentResolver().openInputStream(uri);
                if (raw == null) throw new IllegalStateException("No se pudo leer el archivo seleccionado.");
                try (InputStream input = new BufferedInputStream(raw, 1024 * 1024);
                     BufferedOutputStream output = new BufferedOutputStream(new FileOutputStream(temp), 1024 * 1024)) {
                    byte[] buffer = new byte[1024 * 1024];
                    int count;
                    while ((count = input.read(buffer)) >= 0) {
                        if (count != 0) output.write(buffer, 0, count);
                    }
                    output.flush();
                }
                if (target.exists() && !target.delete()) {
                    throw new IllegalStateException("No se pudo reemplazar la ISO anterior.");
                }
                if (!temp.renameTo(target)) {
                    throw new IllegalStateException("No se pudo finalizar la copia de la ISO.");
                }
                String version = detectDiscVersion(target);
                getPreferences(MODE_PRIVATE).edit()
                    .putString(ISO_KEY, target.getAbsolutePath())
                    .putString(DISC_VERSION_KEY, version)
                    .apply();
            } catch (Exception ex) {
                error = ex.getMessage() == null ? ex.toString() : ex.getMessage();
                temp.delete();
            }
            final String result = error;
            runOnUiThread(() -> {
                if (result == null) {
                    Toast.makeText(this, "ISO importada.", Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(this, "Error al importar: " + result, Toast.LENGTH_LONG).show();
                }
                refreshState();
            });
        }, "PS2-ISO-import").start();
    }


    // Reads the ISO as a stream and identifies the two PS2 disc revisions supported
    // by the desktop recompilation pipeline. This is identification only, not AOT generation.
    private String detectDiscVersion(File iso) throws Exception {
        byte[] buffer = new byte[1024 * 1024];
        byte[] carry = new byte[32];
        int carryLength = 0;
        try (InputStream input = new BufferedInputStream(new java.io.FileInputStream(iso), buffer.length)) {
            int count;
            while ((count = input.read(buffer)) != -1) {
                byte[] scan = new byte[carryLength + count];
                System.arraycopy(carry, 0, scan, 0, carryLength);
                System.arraycopy(buffer, 0, scan, carryLength, count);
                String text = new String(scan, StandardCharsets.ISO_8859_1).toUpperCase(Locale.ROOT);
                if (text.contains("SLUS_216.61")) return "USA / NTSC (SLUS_216.61)";
                if (text.contains("SLES_549.51")) return "Europa / PAL (SLES_549.51)";
                if (text.contains("SLES_549.52")) return "Europa / PAL (SLES_549.52)";
                carryLength = Math.min(carry.length, scan.length);
                System.arraycopy(scan, scan.length - carryLength, carry, 0, carryLength);
            }
        }
        return "no reconocida (se esperaba SLUS_216.61 o SLES_549.51)";
    }

    private String queryName(Uri uri) {
        try (Cursor cursor = getContentResolver().query(uri,
                new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                int index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (index >= 0) return cursor.getString(index);
            }
        } catch (Exception ignored) {
        }
        return uri.getLastPathSegment() == null ? "disc.iso" : uri.getLastPathSegment();
    }

    private void launchGame() {
        String path = getPreferences(MODE_PRIVATE).getString(ISO_KEY, "");
        if (!BuildConfig.HAS_PS2_GAME_PROFILE || path == null || !new File(path).isFile()) {
            refreshState();
            return;
        }
        Intent intent = new Intent(this, PS2GameActivity.class);
        intent.putExtra("game_image", path);
        startActivity(intent);
    }
}

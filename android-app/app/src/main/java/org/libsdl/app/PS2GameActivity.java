package org.libsdl.app;

import android.content.Intent;
import java.io.File;

public final class PS2GameActivity extends SDLActivity {
    @Override
    protected String[] getLibraries() {
        // SDL2 is linked statically into libmain.so by the Android NDK build.
        return new String[]{"main"};
    }

    @Override
    protected String[] getArguments() {
        Intent intent = getIntent();
        String image = intent == null ? null : intent.getStringExtra("game_image");
        if (image == null || image.isEmpty()) {
            image = new File(getFilesDir(), "ben10/disc.iso").getAbsolutePath();
        }
        File data = new File(getFilesDir(), "ben10");
        if (!data.isDirectory()) data.mkdirs();
        File card = new File(data, "Ben10.ps2");
        return new String[]{
            "--disc", image,
            "--window",
            "--game-dir", data.getAbsolutePath(),
            "--memcard", card.getAbsolutePath()
        };
    }
}

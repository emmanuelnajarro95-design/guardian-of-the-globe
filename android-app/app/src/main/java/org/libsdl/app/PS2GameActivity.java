package org.libsdl.app;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.util.TypedValue;
import android.widget.FrameLayout;
import android.widget.TextView;

import java.io.File;

public final class PS2GameActivity extends SDLActivity {
    @Override
    protected String[] getLibraries() {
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

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        addTouchControls();
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private void addTouchControls() {
        FrameLayout root = findViewById(android.R.id.content);
        if (root == null) return;
        FrameLayout overlay = new FrameLayout(this);
        overlay.setClipChildren(false);
        overlay.setClipToPadding(false);
        root.addView(overlay, new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        // WASD controls the PS2 left stick.
        addButton(overlay, "▲", KeyEvent.KEYCODE_W, Gravity.BOTTOM | Gravity.LEFT, 76, 116, 48);
        addButton(overlay, "◀", KeyEvent.KEYCODE_A, Gravity.BOTTOM | Gravity.LEFT, 24, 64, 48);
        addButton(overlay, "▼", KeyEvent.KEYCODE_S, Gravity.BOTTOM | Gravity.LEFT, 76, 12, 48);
        addButton(overlay, "▶", KeyEvent.KEYCODE_D, Gravity.BOTTOM | Gravity.LEFT, 128, 64, 48);

        // Face and shoulder buttons.
        addButton(overlay, "△", KeyEvent.KEYCODE_H, Gravity.BOTTOM | Gravity.RIGHT, 76, 116, 48);
        addButton(overlay, "□", KeyEvent.KEYCODE_G, Gravity.BOTTOM | Gravity.RIGHT, 24, 64, 48);
        addButton(overlay, "✕", KeyEvent.KEYCODE_SPACE, Gravity.BOTTOM | Gravity.RIGHT, 76, 12, 48);
        addButton(overlay, "○", KeyEvent.KEYCODE_E, Gravity.BOTTOM | Gravity.RIGHT, 128, 64, 48);
        addButton(overlay, "L1", KeyEvent.KEYCODE_SHIFT_LEFT, Gravity.TOP | Gravity.LEFT, 20, 18, 54);
        addButton(overlay, "L2", KeyEvent.KEYCODE_Q, Gravity.TOP | Gravity.LEFT, 82, 18, 54);
        addButton(overlay, "R1", KeyEvent.KEYCODE_F, Gravity.TOP | Gravity.RIGHT, 82, 18, 54);
        addButton(overlay, "R2", KeyEvent.KEYCODE_R, Gravity.TOP | Gravity.RIGHT, 20, 18, 54);
        addButton(overlay, "SEL", KeyEvent.KEYCODE_TAB, Gravity.TOP | Gravity.CENTER_HORIZONTAL, 0, 18, 48);
        addButton(overlay, "START", KeyEvent.KEYCODE_ESCAPE, Gravity.TOP | Gravity.CENTER_HORIZONTAL, 0, 72, 58);
        addButton(overlay, "MENU", KeyEvent.KEYCODE_F1, Gravity.TOP | Gravity.RIGHT, 20, 82, 54);

        // Right stick for camera controls.
        addButton(overlay, "I", KeyEvent.KEYCODE_I, Gravity.BOTTOM | Gravity.RIGHT, 238, 116, 42);
        addButton(overlay, "J", KeyEvent.KEYCODE_J, Gravity.BOTTOM | Gravity.RIGHT, 196, 74, 42);
        addButton(overlay, "K", KeyEvent.KEYCODE_K, Gravity.BOTTOM | Gravity.RIGHT, 238, 32, 42);
        addButton(overlay, "L", KeyEvent.KEYCODE_L, Gravity.BOTTOM | Gravity.RIGHT, 280, 74, 42);
    }

    private void addButton(FrameLayout parent, String label, int keyCode,
                           int gravity, int marginX, int marginY, int size) {
        TextView button = new TextView(this);
        button.setText(label);
        button.setTextColor(Color.WHITE);
        button.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        button.setTypeface(Typeface.DEFAULT_BOLD);
        button.setGravity(Gravity.CENTER);
        GradientDrawable shape = new GradientDrawable();
        shape.setShape(GradientDrawable.OVAL);
        shape.setColor(0x99307143);
        shape.setStroke(dp(1), 0xCCB8F5C8);
        button.setBackground(shape);
        button.setAlpha(0.82f);
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(dp(size), dp(size), gravity);
        if ((gravity & Gravity.RIGHT) == Gravity.RIGHT) params.rightMargin = dp(marginX);
        else if ((gravity & Gravity.LEFT) == Gravity.LEFT) params.leftMargin = dp(marginX);
        params.bottomMargin = (gravity & Gravity.BOTTOM) == Gravity.BOTTOM ? dp(marginY) : 0;
        params.topMargin = (gravity & Gravity.TOP) == Gravity.TOP ? dp(marginY) : 0;
        parent.addView(button, params);

        button.setOnTouchListener((view, event) -> {
            int action = event.getActionMasked();
            if (action == MotionEvent.ACTION_DOWN) {
                view.setAlpha(1.0f);
                dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, keyCode));
                return true;
            }
            if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
                dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, keyCode));
                view.setAlpha(0.82f);
                return true;
            }
            return true;
        });
    }
}

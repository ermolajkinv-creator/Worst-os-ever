package ru.hlamos.home;

import android.app.Activity;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.IOException;
import java.io.InputStream;
import java.util.Locale;

/** An ordinary, interruptible activity. Only the image inside it goes black. */
public final class BootLoopActivity extends Activity {
    private static final int CYCLE = 4000, GAP = 200, END = 2 * CYCLE + GAP;
    private static final int LIME = 0xffe1ff39, LILAC = 0xffc7afff, INK = 0xff191327;
    private static final int MATCH = ViewGroup.LayoutParams.MATCH_PARENT;
    private final Handler timer = new Handler(Looper.getMainLooper());
    private ImageView frame;
    private TextView joke;
    private long started;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        if (state != null) {
            finish();
            return;
        }
        getWindow().setStatusBarColor(Color.BLACK);
        getWindow().setNavigationBarColor(Color.BLACK);
        LinearLayout screen = new LinearLayout(this);
        screen.setOrientation(LinearLayout.VERTICAL);
        screen.setGravity(Gravity.CENTER_HORIZONTAL);
        screen.setBackgroundColor(Color.BLACK);
        screen.setPadding(dp(16), dp(10), dp(16), dp(10));

        TextView tag = label("ИМИТАЦИЯ", 14, INK);
        tag.setLetterSpacing(0.13f);
        tag.setBackground(pill(LILAC));
        screen.addView(tag, dp(140), dp(34));
        frame = new ImageView(this);
        frame.setScaleType(ImageView.ScaleType.FIT_CENTER);
        screen.addView(frame, new LinearLayout.LayoutParams(dp(350), 0, 1));
        joke = label("1 / 2   Готово. Почти. Кажется.", 16, LILAC);
        screen.addView(joke, MATCH, dp(50));

        int width = Math.min(dp(340), getResources().getDisplayMetrics().widthPixels - dp(32));
        TextView exit = label("Выйти из имитации", 18, INK);
        exit.setBackground(new RippleDrawable(ColorStateList.valueOf(0x55ffffff), pill(LIME), null));
        exit.setOnClickListener(v -> finish());
        screen.addView(exit, width, dp(54));
        TextView disable = label("Больше не показывать", 15, Color.WHITE);
        disable.setBackground(new RippleDrawable(ColorStateList.valueOf(0x33ffffff), null, pill(LIME)));
        disable.setOnClickListener(v -> {
            getSharedPreferences("bootloop", MODE_PRIVATE).edit().putBoolean("enabled", false).apply();
            finish();
        });
        screen.addView(disable, width, dp(50));
        setContentView(screen);

        started = SystemClock.uptimeMillis();
        timer.postAtTime(this::finish, started + END);
        tick();
    }

    private void tick() {
        long elapsed = SystemClock.uptimeMillis() - started;
        if (isFinishing() || elapsed >= END) return;
        if (elapsed >= CYCLE && elapsed < CYCLE + GAP) {
            frame.setImageDrawable(null);
            joke.setText("Ой. Дубль два!");
            timer.postAtTime(this::tick, started + CYCLE + GAP);
            return;
        }
        long offset = elapsed < CYCLE ? 0 : CYCLE + GAP;
        if (offset > 0) joke.setText("2 / 2   Прошлый раз не считается.");
        // Skip late frames instead of making the animation last longer.
        long n = (elapsed - offset) * 16 / 1000;
        String path = String.format(Locale.ROOT, "boot/%04d.png", n);
        try (InputStream input = getAssets().open(path)) {
            Bitmap bitmap = BitmapFactory.decodeStream(input);
            if (bitmap == null) {
                finish();
                return;
            }
            frame.setImageBitmap(bitmap);
        } catch (IOException missing) {
            finish();
            return;
        }
        timer.postAtTime(this::tick, started + offset + ((n + 1) * 1000 + 15) / 16);
    }

    @Override protected void onPause() {
        timer.removeCallbacksAndMessages(null);
        super.onPause();
        if (!isFinishing()) finish();
    }

    private TextView label(String value, int size, int color) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextColor(color);
        view.setTextSize(size);
        view.setGravity(Gravity.CENTER);
        view.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        view.setMaxLines(1);
        view.setAutoSizeTextTypeUniformWithConfiguration(11, size, 1, TypedValue.COMPLEX_UNIT_SP);
        return view;
    }

    private GradientDrawable pill(int color) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(color);
        shape.setCornerRadius(dp(30));
        return shape;
    }

    private int dp(int size) {
        return Math.round(size * getResources().getDisplayMetrics().density);
    }
}

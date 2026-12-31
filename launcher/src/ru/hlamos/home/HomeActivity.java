package ru.hlamos.home;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Bundle;
import android.os.SystemClock;
import android.provider.Settings;
import android.text.Editable;
import android.text.InputType;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import android.window.OnBackInvokedDispatcher;

import java.text.Collator;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;

public final class HomeActivity extends Activity {
    private static final int MATCH = ViewGroup.LayoutParams.MATCH_PARENT;
    private static final int WRAP = ViewGroup.LayoutParams.WRAP_CONTENT;
    private static final int INK = 0xff191327, LIME = 0xffe1ff39, LILAC = 0xffc7afff;
    private static final int WHITE = 0xfff9f6ff, MUTED = 0xffc5b7df;
    private static final Typeface HEAVY = Typeface.create("sans-serif-black", Typeface.NORMAL);
    private static final Typeface MEDIUM = Typeface.create("sans-serif-medium", Typeface.NORMAL);
    private static final String PREFIX = "ru.hlamos.";
    private static final String[] PICKS = {
        "boost", "weather", "store", "cleaner", "ram", "ads", "wallpapers", "updates",
        "battery", "cloud", "antivirus", "news"
    };

    // Each promotion opens a local app. No URLs, SDKs or network requests.
    private static final String[][] PROMOS = {
        {"ram",        "Скачай\n8 ГБ ОЗУ",   "Скачать"},
        {"boost",      "Один кадр\nв месяц",  "Ускорить"},
        {"store",      "Воздух Pro\nуже здесь", "Купить"},
        {"weather",    "Осадки\nна диване",  "Прогноз"},
        {"cleaner",    "Удвой\nсвой кэш",   "Очистить"},
        {"updates",    "Обновись\nво вчера",  "Обновить"},
        {"wallpapers", "Мои глаза!\nМои обои!", "Выбрать"},
        {"ads",        "Реклама\nрекламы",   "Ещё!"}
    };
    private static final int[] TINTS = {LIME, 0xffffacdb, 0xff75f5d9, 0xffffc272};
    private final List<App> apps = new ArrayList<>();
    private final List<App> matches = new ArrayList<>();
    private LinearLayout toolbar, finder, top, results;
    private ScrollView scroll;
    private EditText query;
    private FrameLayout banner;
    private TextView headline, action, counter;
    private Mascot mascot;
    private int index, columns;
    private boolean dismissed, resumed;
    private boolean launchedApp, returningFromApp;
    private Switch loopToggle;
    private TextView loopStatus;
    private SharedPreferences loopPrefs;

    private final Runnable advance = () -> {
        if (resumed && !dismissed && !searching() && banner.isShown()) changePromo();
    };

    private static final class App {
        final String label;
        final ComponentName component;
        final Drawable icon;
        App(PackageManager pm, ResolveInfo info) {
            component = new ComponentName(info.activityInfo.packageName, info.activityInfo.name);
            label = info.loadLabel(pm).toString();
            icon = info.loadIcon(pm);
        }
    }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        if (state != null) {
            index = state.getInt("index");
            dismissed = state.getBoolean("dismissed");
        }
        getWindow().setStatusBarColor(0xff2e1d4d);
        getWindow().setNavigationBarColor(0xff120d21);
        columns = getResources().getConfiguration().screenWidthDp < 320 ? 3 : 4;
        FrameLayout root = new FrameLayout(this);
        root.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
            new int[]{0xff2e1d4d, 0xff1d1335, 0xff120d21}));
        LinearLayout page = box(false);
        int width = Math.min(getResources().getDisplayMetrics().widthPixels, dp(620));
        root.addView(page, new FrameLayout.LayoutParams(width, MATCH, Gravity.CENTER_HORIZONTAL));
        buildToolbar(page);
        scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        page.addView(scroll, new LinearLayout.LayoutParams(MATCH, 0, 1));
        LinearLayout content = box(false);
        content.setPadding(dp(16), dp(6), dp(16), dp(28));
        scroll.addView(content, new ScrollView.LayoutParams(MATCH, WRAP));
        top = box(false);
        content.addView(top, MATCH, WRAP);
        buildBanner();
        buildChaos();
        buildLoopControls();
        results = box(false);
        content.addView(results, MATCH, WRAP);
        setContentView(root);
        getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
            OnBackInvokedDispatcher.PRIORITY_DEFAULT, () -> {
                if (searching() || scroll.getScrollY() > 0) home();
                else if (!getIntent().hasCategory(Intent.CATEGORY_HOME)) finish();
            });
    }

    @Override public void onSaveInstanceState(Bundle state) {
        state.putInt("index", index);
        state.putBoolean("dismissed", dismissed);
        super.onSaveInstanceState(state);
    }

    @Override public void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        home();
    }

    @Override public void onResume() {
        super.onResume();
        resumed = true;
        returningFromApp = launchedApp;
        launchedApp = false;
        updateLoopControls();
        PackageManager pm = getPackageManager();
        Intent all = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        apps.clear();
        for (ResolveInfo info : pm.queryIntentActivities(all, PackageManager.ResolveInfoFlags.of(0))) {
            if (!info.activityInfo.packageName.equals(getPackageName()) && info.activityInfo.exported)
                apps.add(new App(pm, info));
        }
        Collator order = Collator.getInstance(new Locale("ru"));
        apps.sort((a, b) -> order.compare(a.label, b.label));
        renderApps();
        scheduleBanner();
    }

    @Override public void onPause() {
        resumed = false;
        returningFromApp = false;
        banner.removeCallbacks(advance);
        super.onPause();
    }

    @Override public void onWindowFocusChanged(boolean focused) {
        super.onWindowFocusChanged(focused);
        // Only roll once after a successful external launch from this screen.
        if (!focused || !resumed || !returningFromApp) return;
        returningFromApp = false;
        if (!loopToggle.isChecked() || isInMultiWindowMode() || isFinishing()) return;
        long last = loopPrefs.getLong("last", -1);
        long since = SystemClock.elapsedRealtime() - last;
        if (last >= 0 && since >= 0 && since < 5 * 60_000L) return;
        if (ThreadLocalRandom.current().nextInt(5) == 0) showLoop();
    }

    private void showLoop() {
        launchedApp = returningFromApp = false;
        loopPrefs.edit().putLong("last", SystemClock.elapsedRealtime()).apply();
        startActivity(new Intent(this, BootLoopActivity.class));
    }

    private void buildToolbar(LinearLayout page) {
        toolbar = box(true);
        toolbar.setPadding(dp(19), 0, dp(10), 0);
        page.addView(toolbar, MATCH, dp(66));
        LinearLayout brand = box(true);
        toolbar.addView(brand, new LinearLayout.LayoutParams(0, MATCH, 1));
        brand.setOnClickListener(v -> home());
        TextView title = text("ХламOS", 27, WHITE, HEAVY);
        title.setLetterSpacing(-0.055f);
        title.setMaxLines(1);
        fit(title, 14, 27);
        brand.addView(title, new LinearLayout.LayoutParams(WRAP, dp(44), 1));
        brand.setWeightSum(100);
        TextView version = text("13", 15, INK, HEAVY);
        version.setGravity(Gravity.CENTER);
        version.setBackground(round(LIME, 8));
        version.setRotation(-8);
        LinearLayout.LayoutParams badge = new LinearLayout.LayoutParams(dp(31), dp(25));
        badge.leftMargin = dp(6);
        brand.addView(version, badge);
        toolbar.addView(iconButton(Symbol.SEARCH, "Найти приложение", v -> search()));
        toolbar.addView(iconButton(Symbol.HOME, "Выбрать домашний экран",
            v -> launch(new Intent(Settings.ACTION_HOME_SETTINGS))));
        toolbar.addView(iconButton(Symbol.GEAR, "Настройки",
            v -> launch(new Intent(Settings.ACTION_SETTINGS))));

        finder = box(true);
        finder.setVisibility(View.GONE);
        finder.setPadding(dp(19), 0, dp(10), 0);
        page.addView(finder, MATCH, dp(66));
        query = new EditText(this);
        query.setHint("Поиск приложений");
        query.setHintTextColor(MUTED);
        query.setTextColor(WHITE);
        query.setTextSize(17);
        query.setSingleLine(true);
        query.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        query.setBackground(null);
        query.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        query.setOnEditorActionListener((v, id, key) -> {
            if (id == EditorInfo.IME_ACTION_SEARCH && !matches.isEmpty()) open(matches.get(0));
            return true;
        });
        query.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) {
                renderApps();
                scroll.scrollTo(0, 0);
            }
        });
        finder.addView(query, new LinearLayout.LayoutParams(0, MATCH, 1));
        finder.addView(iconButton(Symbol.CLOSE, "Закрыть поиск", v -> home()));
    }

    private boolean searching() { return finder.getVisibility() == View.VISIBLE; }

    private void search() {
        toolbar.setVisibility(View.GONE);
        top.setVisibility(View.GONE);
        finder.setVisibility(View.VISIBLE);
        query.requestFocus();
        query.post(() -> getSystemService(InputMethodManager.class)
            .showSoftInput(query, InputMethodManager.SHOW_IMPLICIT));
        renderApps();
        scheduleBanner();
        scroll.scrollTo(0, 0);
    }

    private void home() {
        if (searching()) {
            getSystemService(InputMethodManager.class).hideSoftInputFromWindow(query.getWindowToken(), 0);
            finder.setVisibility(View.GONE);
            toolbar.setVisibility(View.VISIBLE);
            top.setVisibility(View.VISIBLE);
            query.setText("");
            scheduleBanner();
        }
        scroll.scrollTo(0, 0);
    }

    private void buildBanner() {
        banner = new FrameLayout(this);
        top.addView(banner, MATCH, dp(176));
        banner.setVisibility(dismissed ? View.GONE : View.VISIBLE);
        LinearLayout body = box(true);
        banner.addView(body, MATCH, MATCH);
        LinearLayout copy = box(false);
        copy.setPadding(dp(17), dp(15), 0, dp(15));
        body.addView(copy, new LinearLayout.LayoutParams(0, MATCH, 55));
        LinearLayout label = box(true);
        copy.addView(label, MATCH, dp(20));
        TextView tag = text("РЕКЛАМА", 10, INK, HEAVY);
        tag.setLetterSpacing(0.09f);
        tag.setGravity(Gravity.CENTER);
        GradientDrawable outline = round(Color.TRANSPARENT, 6);
        outline.setStroke(dp(1), INK);
        tag.setBackground(outline);
        fit(tag, 8, 10);
        label.addView(tag, dp(74), MATCH);
        counter = text("", 11, INK, MEDIUM);
        counter.setPadding(dp(9), 0, 0, 0);
        label.addView(counter, WRAP, MATCH);
        headline = text("", 31, INK, HEAVY);
        headline.setLetterSpacing(-0.045f);
        headline.setLineSpacing(0, 0.96f);
        headline.setMaxLines(2);
        fit(headline, 12, 31);
        copy.addView(headline, new LinearLayout.LayoutParams(MATCH, 0, 1));

        LinearLayout cta = box(true);
        cta.setBackground(press(INK, 22));
        cta.setPadding(dp(16), 0, dp(13), 0);
        action = text("", 14, WHITE, MEDIUM);
        action.setMaxLines(1);
        fit(action, 9, 14);
        cta.addView(action, new LinearLayout.LayoutParams(WRAP, MATCH, 1));
        LinearLayout.LayoutParams arrow = new LinearLayout.LayoutParams(dp(18), dp(18));
        arrow.leftMargin = dp(9);
        cta.addView(new Symbol(this, Symbol.ARROW, WHITE), arrow);
        cta.setOnClickListener(v -> startPackage(PROMOS[index][0]));
        copy.addView(cta, WRAP, dp(40));
        mascot = new Mascot(this);
        mascot.setContentDescription("Следующая реклама");
        mascot.setOnClickListener(v -> changePromo());
        body.addView(mascot, new LinearLayout.LayoutParams(0, MATCH, 45));
        View close = new Symbol(this, Symbol.CLOSE, INK);
        close.setContentDescription("Закрыть рекламу");
        close.setOnClickListener(v -> {
            dismissed = true;
            banner.setVisibility(View.GONE);
            scheduleBanner();
        });
        close.setBackground(press(Color.TRANSPARENT, 24));
        banner.addView(close, new FrameLayout.LayoutParams(dp(46), dp(46), Gravity.TOP | Gravity.RIGHT));
        showPromo();
    }

    private void changePromo() {
        index = (index + 1) % PROMOS.length;
        showPromo();
        scheduleBanner();
    }

    private void showPromo() {
        banner.setBackground(round(TINTS[index % TINTS.length], 25));
        counter.setText((index + 1) + " / " + PROMOS.length);
        headline.setText(PROMOS[index][1]);
        action.setText(PROMOS[index][2]);
        mascot.expression = index % 3;
        mascot.invalidate();
    }

    private void scheduleBanner() {
        banner.removeCallbacks(advance);
        if (resumed && !dismissed && !searching()) banner.postDelayed(advance, 11000);
    }

    private void buildChaos() {
        LinearLayout card = box(true);
        card.setBackground(press(LILAC, 20));
        card.setPadding(dp(13), dp(12), dp(14), dp(12));
        card.setOnClickListener(v -> startPackage("chaos"));
        LinearLayout.LayoutParams space = new LinearLayout.LayoutParams(MATCH, WRAP);
        space.topMargin = dp(10);
        top.addView(card, space);
        View bolt = new Symbol(this, Symbol.BOLT, LIME);
        bolt.setBackground(round(INK, 25));
        card.addView(bolt, dp(46), dp(46));
        LinearLayout copy = box(false);
        copy.setPadding(dp(12), 0, dp(5), 0);
        card.addView(copy, new LinearLayout.LayoutParams(0, WRAP, 1));
        copy.addView(text("Фоновый цирк", 18, INK, HEAVY), MATCH, WRAP);
        copy.addView(text("Режим «Хуже MIUI 12»", 13, 0xff46355f, MEDIUM), MATCH, WRAP);
        card.addView(new Symbol(this, Symbol.ARROW, INK), dp(25), dp(25));
    }

    private void buildLoopControls() {
        loopPrefs = getSharedPreferences("bootloop", MODE_PRIVATE);
        LinearLayout row = box(true);
        row.setBackground(round(0x24c7afff, 18));
        row.setPadding(dp(15), dp(6), dp(10), dp(6));
        LinearLayout.LayoutParams slot = new LinearLayout.LayoutParams(MATCH, WRAP);
        slot.topMargin = dp(8);
        top.addView(row, slot);
        LinearLayout caption = box(false);
        caption.addView(text("Фейковый бутлуп", 15, WHITE, HEAVY));
        loopStatus = text("", 12, MUTED, MEDIUM);
        caption.addView(loopStatus);
        row.addView(caption, new LinearLayout.LayoutParams(0, WRAP, 1));
        loopToggle = new Switch(this);
        loopToggle.setContentDescription("Случайная имитация бутлупа");
        int[][] states = {{android.R.attr.state_checked}, {}};
        loopToggle.setThumbTintList(new ColorStateList(states, new int[]{LIME, MUTED}));
        loopToggle.setTrackTintList(new ColorStateList(states, new int[]{0xff788342, 0xff635478}));
        updateLoopControls();
        loopToggle.setOnCheckedChangeListener((v, checked) -> {
            loopPrefs.edit().putBoolean("enabled", checked).apply();
            loopStatus.setText(checked ? "Включён · шанс 1 из 5" : "Выключен");
        });
        caption.setOnClickListener(v -> loopToggle.toggle());
        row.addView(loopToggle, dp(52), dp(48));
        TextView demo = text("Показать", 14, WHITE, MEDIUM);
        demo.setGravity(Gravity.CENTER);
        demo.setBackground(press(0x32c7afff, 20));
        demo.setOnClickListener(v -> showLoop());
        row.addView(demo, dp(90), dp(42));
    }

    private void updateLoopControls() {
        boolean enabled = loopPrefs.getBoolean("enabled", true);
        loopToggle.setChecked(enabled);
        loopStatus.setText(enabled ? "Включён · шанс 1 из 5" : "Выключен");
    }

    private void renderApps() {
        results.removeAllViews();
        String filter = query.getText().toString().trim().toLowerCase(Locale.ROOT);
        if (!searching()) {
            ArrayList<App> picks = new ArrayList<>();
            for (String id : PICKS) {
                for (App app : apps) {
                    if (app.component.getPackageName().equals(PREFIX + id)) {
                        picks.add(app);
                        break;
                    }
                }
            }
            if (!picks.isEmpty()) section("Навязано вам", picks);
        }
        matches.clear();
        for (App app : apps) {
            if (app.label.toLowerCase(Locale.ROOT).contains(filter)
                    || app.component.getPackageName().toLowerCase(Locale.ROOT).contains(filter))
                matches.add(app);
        }
        section(filter.isEmpty() ? "Все приложения" : "Результаты", matches);
        if (matches.isEmpty())
            results.addView(text("Пусто. Даже рекламы нет.", 15, MUTED, MEDIUM));
    }

    private void section(String title, List<App> list) {
        LinearLayout row = box(true);
        row.setPadding(dp(3), dp(17), 0, dp(9));
        TextView name = text(title, 19, WHITE, HEAVY);
        name.setLetterSpacing(-0.02f);
        row.addView(name);
        TextView count = text(String.valueOf(list.size()), 12, MUTED, MEDIUM);
        count.setGravity(Gravity.CENTER);
        count.setBackground(round(0x20ddc0ff, 14));
        count.setPadding(dp(9), dp(3), dp(9), dp(3));
        LinearLayout.LayoutParams slot = new LinearLayout.LayoutParams(WRAP, WRAP);
        slot.leftMargin = dp(9);
        row.addView(count, slot);
        results.addView(row, MATCH, WRAP);
        for (int i = 0; i < list.size(); i += columns) {
            LinearLayout grid = box(true);
            grid.setGravity(Gravity.TOP);
            results.addView(grid, MATCH, WRAP);
            for (int j = 0; j < columns; j++) {
                View item = i + j < list.size() ? tile(list.get(i + j)) : new View(this);
                grid.addView(item, new LinearLayout.LayoutParams(0, WRAP, 1));
            }
        }
    }

    private View tile(App app) {
        LinearLayout cell = box(false);
        cell.setGravity(Gravity.CENTER_HORIZONTAL);
        cell.setPadding(0, dp(7), 0, dp(6));
        cell.setBackground(press(Color.TRANSPARENT, 16));
        ImageView icon = new ImageView(this);
        icon.setImageDrawable(app.icon);
        cell.addView(icon, dp(51), dp(51));
        TextView label = text(app.label, 12, WHITE, MEDIUM);
        label.setGravity(Gravity.CENTER_HORIZONTAL);
        label.setMaxLines(2);
        label.setEllipsize(TextUtils.TruncateAt.END);
        label.setPadding(dp(1), dp(6), dp(1), 0);
        cell.addView(label, MATCH, WRAP);
        cell.setOnClickListener(v -> open(app));
        cell.setOnLongClickListener(v -> {
            Intent info = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
            info.setData(android.net.Uri.fromParts("package", app.component.getPackageName(), null));
            launch(info);
            return true;
        });
        return cell;
    }

    private void startPackage(String name) {
        launch(getPackageManager().getLaunchIntentForPackage(PREFIX + name));
    }

    private void open(App app) {
        launch(Intent.makeMainActivity(app.component).addFlags(
            Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED));
    }

    private void launch(Intent intent) {
        try {
            if (intent != null) {
                startActivity(intent);
                launchedApp = true;
                return;
            }
        } catch (android.content.ActivityNotFoundException | SecurityException unavailable) {
            // The app may have been removed or disabled while this screen was open.
        }
        Toast.makeText(this, "Приложение недоступно", Toast.LENGTH_SHORT).show();
    }

    private View iconButton(int symbol, String label, View.OnClickListener listener) {
        View icon = new Symbol(this, symbol, WHITE);
        icon.setContentDescription(label);
        icon.setTooltipText(label);
        icon.setLayoutParams(new LinearLayout.LayoutParams(dp(46), dp(48)));
        icon.setBackground(press(Color.TRANSPARENT, 24));
        icon.setOnClickListener(listener);
        return icon;
    }

    private int dp(int size) {
        return Math.round(size * getResources().getDisplayMetrics().density);
    }

    private LinearLayout box(boolean horizontal) {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(horizontal ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);
        if (horizontal) layout.setGravity(Gravity.CENTER_VERTICAL);
        return layout;
    }

    private TextView text(String value, int size, int color, Typeface face) {
        TextView label = new TextView(this);
        label.setText(value);
        label.setTypeface(face);
        label.setTextSize(size);
        label.setTextColor(color);
        label.setGravity(Gravity.CENTER_VERTICAL);
        label.setIncludeFontPadding(false);
        return label;
    }

    private void fit(TextView label, int small, int large) {
        label.setAutoSizeTextTypeUniformWithConfiguration(
            small, large, 1, TypedValue.COMPLEX_UNIT_SP);
    }

    private GradientDrawable round(int color, int radius) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(color);
        shape.setCornerRadius(dp(radius));
        return shape;
    }

    private Drawable press(int color, int radius) {
        return new RippleDrawable(ColorStateList.valueOf(0x42ffffff),
            round(color, radius), round(Color.WHITE, radius));
    }

    private static final class Symbol extends View {
        static final int SEARCH = 1, HOME = 2, GEAR = 3, CLOSE = 4, ARROW = 5, BOLT = 6;
        private final int symbol;
        private final Paint pen = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();

        Symbol(Context context, int symbol, int color) {
            super(context);
            this.symbol = symbol;
            pen.setColor(color);
            pen.setStrokeWidth(2);
            pen.setStrokeCap(Paint.Cap.ROUND);
            pen.setStrokeJoin(Paint.Join.ROUND);
            pen.setStyle(Paint.Style.STROKE);
        }

        @Override protected void onDraw(Canvas c) {
            c.translate(getWidth() / 2f, getHeight() / 2f);
            float scale = Math.min(getWidth(), getHeight()) / (symbol == ARROW ? 24f : 45f);
            c.scale(scale, scale);
            path.rewind();
            switch (symbol) {
                case SEARCH:
                    c.drawCircle(-2, -2, 7.3f, pen);
                    c.drawLine(3.4f, 3.4f, 9.5f, 9.5f, pen);
                    break;
                case HOME:
                    path.moveTo(-9, -1); path.lineTo(0, -9); path.lineTo(9, -1);
                    path.lineTo(9, 8); path.lineTo(3, 8); path.lineTo(3, 2);
                    path.lineTo(-3, 2); path.lineTo(-3, 8); path.lineTo(-9, 8); path.close();
                    c.drawPath(path, pen);
                    break;
                case GEAR:
                    c.drawCircle(0, 0, 3.3f, pen);
                    for (int i = 0; i < 32; ++i) {
                        double a = Math.PI * i / 16;
                        float r = (i % 4 < 2) ? 10 : 8;
                        float x = r * (float) Math.cos(a), y = r * (float) Math.sin(a);
                        if (i == 0) path.moveTo(x, y); else path.lineTo(x, y);
                    }
                    path.close();
                    c.drawPath(path, pen);
                    break;
                case CLOSE:
                    c.drawLine(-6, -6, 6, 6, pen);
                    c.drawLine(-6, 6, 6, -6, pen);
                    break;
                case ARROW:
                    c.drawLine(-8, 0, 8, 0, pen);
                    path.moveTo(1, -7); path.lineTo(8, 0); path.lineTo(1, 7);
                    c.drawPath(path, pen);
                    break;
                case BOLT:
                    pen.setStyle(Paint.Style.FILL);
                    path.moveTo(6, -14); path.lineTo(-11, 2); path.lineTo(-2, 2);
                    path.lineTo(-6, 14); path.lineTo(11, -3); path.lineTo(2, -3);
                    path.close();
                    c.drawPath(path, pen);
                    break;
            }
        }
    }

    /** The mascot is drawn in a 160 by 180 viewport. */
    private static final class Mascot extends View {
        private final Paint pen = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();
        int expression;

        Mascot(Context context) {
            super(context);
            pen.setStrokeCap(Paint.Cap.ROUND);
            pen.setStrokeJoin(Paint.Join.ROUND);
        }

        private Paint fill(int color) {
            pen.setStyle(Paint.Style.FILL);
            pen.setColor(color);
            return pen;
        }

        private Paint stroke(float width) {
            pen.setStyle(Paint.Style.STROKE);
            pen.setStrokeWidth(width);
            pen.setColor(INK);
            return pen;
        }

        private void star(Canvas canvas, float x, float y, float radius) {
            canvas.save();
            canvas.translate(x, y);
            canvas.scale(radius, radius);
            path.rewind();
            path.moveTo(0, -1); path.quadTo(0.1f, -0.1f, 0.8f, 0);
            path.quadTo(0.1f, 0.1f, 0, 1); path.quadTo(-0.1f, 0.1f, -0.8f, 0);
            path.quadTo(-0.1f, -0.1f, 0, -1);
            canvas.drawPath(path, fill(INK));
            canvas.restore();
        }

        private void sticker(Canvas c, int color) {
            path.close();
            c.drawPath(path, fill(color));
            c.drawPath(path, stroke(3.6f));
            path.rewind();
        }

        @Override protected void onDraw(Canvas c) {
            float s = Math.min(getWidth() / 160f, getHeight() / 180f);
            c.translate((getWidth() - 160 * s) / 2, (getHeight() - 180 * s) / 2);
            c.scale(s, s);
            for (int x = 12; x < 155; x += 8) {
                for (int y = 28; y < 165; y += 8) {
                    if ((x - 79) * (x - 79) + (y - 91) * (y - 91) < 70 * 70)
                        c.drawCircle(x, y, 1.15f, fill(0x42191327));
                }
            }
            c.drawOval(29, 152, 128, 160, fill(INK));
            star(c, 17, 114, 12);
            star(c, 138, 82, 13);
            star(c, 93, 26, 9);
            star(c, 125, 141, 6);
            c.save();
            c.rotate(10, 78, 99);

            // Kicking feet, shadow and bucket.
            c.drawLine(58, 124, 50, 144, stroke(7));
            c.drawLine(88, 124, 104, 139, stroke(7));
            c.drawOval(30, 138, 54, 150, fill(INK));
            c.drawOval(99, 132, 122, 144, fill(INK));
            path.rewind();
            path.moveTo(34, 68); path.lineTo(122, 68);
            path.lineTo(112, 128); path.quadTo(111, 137, 101, 137);
            path.lineTo(56, 137); path.quadTo(47, 137, 45, 128);
            sticker(c, INK);
            path.moveTo(31, 65); path.lineTo(117, 65);
            path.lineTo(106, 124); path.quadTo(105, 132, 96, 132);
            path.lineTo(52, 132); path.quadTo(43, 132, 42, 124);
            sticker(c, 0xffb794ff);
            path.moveTo(101, 67); path.lineTo(115, 67); path.lineTo(105, 123);
            path.quadTo(104, 130, 95, 130); path.lineTo(89, 130);
            path.close();
            c.drawPath(path, fill(0xff8653dd));
            c.drawLine(35, 67, 117, 67, stroke(8));

            // Three faces alternate as promotions change.
            for (int x = 56; x <= 87; x += 31) {
                if (expression == 0) {
                    c.drawLine(x - 6, 82, x + 6, 94, stroke(5));
                    c.drawLine(x - 6, 94, x + 6, 82, stroke(5));
                } else if (expression == 1) {
                    c.drawCircle(x, 88, 10, fill(WHITE));
                    c.drawCircle(x, 88, 10, stroke(3));
                    c.drawCircle(x - 3, 89, 4, fill(INK));
                } else {
                    c.drawLine(x - 7, 85, x + 6, 85, stroke(5));
                }
            }
            path.rewind();
            path.moveTo(56, 104); path.quadTo(71, 108, 86, 102);
            path.quadTo(77, 128, 62, 115); path.close();
            c.drawPath(path, fill(INK));
            c.drawPath(path, stroke(3));
            path.rewind();
            path.moveTo(67, 114); path.quadTo(71, 109, 80, 110);
            path.quadTo(86, 124, 77, 124); path.quadTo(71, 125, 67, 114);
            sticker(c, 0xffff689d);

            // Lid jumping off the bucket.
            c.rotate(-21, 64, 56);
            c.drawRoundRect(47, 29, 84, 48, 6, 6, stroke(6));
            c.drawRoundRect(17, 41, 118, 58, 6, 6, fill(INK));
            c.drawRoundRect(16, 38, 115, 53, 5, 5, fill(LILAC));
            c.drawRoundRect(16, 38, 115, 53, 5, 5, stroke(4));
            c.drawRoundRect(22, 42, 53, 45, 2, 2, fill(WHITE));
            c.restore();
            c.drawLine(10, 50, 3, 44, stroke(3.5f));
            c.drawLine(18, 40, 14, 30, stroke(3.5f));
            c.drawLine(29, 35, 30, 25, stroke(3.5f));
        }
    }
}

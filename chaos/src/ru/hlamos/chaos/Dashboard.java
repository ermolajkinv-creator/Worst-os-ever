package ru.hlamos.chaos;

import android.Manifest;
import android.app.*;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import java.util.Locale;

public final class Dashboard extends Activity {
    private static final int INK=0xff1a1428, LIME=0xffe6ff47, LILAC=0xffc7b1ff, WHITE=0xfff9f5ff;
    private static final int CARD=0xff302440, PINK=0xffff93ad;
    private final TextView[] rows = new TextView[Circus.PACKAGES.length];
    private TextView counter, action, intro;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private int dp(int n) { return Math.round(n * getResources().getDisplayMetrics().density); }
    private GradientDrawable box(int color, int radius) {
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(color);
        bg.setCornerRadius(dp(radius));
        return bg;
    }
    private TextView label(LinearLayout root, String text, int sp, int color, boolean bold, int gap) {
        TextView v = new TextView(this);
        v.setText(text);
        v.setTextSize(sp);
        v.setTextColor(color);
        v.setTypeface(Typeface.create("sans-serif", bold ? Typeface.BOLD : Typeface.NORMAL));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = dp(gap);
        root.addView(v, lp);
        return v;
    }
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(INK);
        getWindow().setNavigationBarColor(INK);
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(INK);
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(dp(18), dp(12), dp(18), dp(24));
        scroll.addView(list);
        TextView back = label(list, "←    ХЛАМOS  /  ФОНОВЫЙ ЦИРК", 13, LILAC, true, 0);
        back.setLetterSpacing(0.06f);
        back.setGravity(Gravity.CENTER_VERTICAL);
        back.setMinHeight(dp(44));
        back.setOnClickListener(v -> finish());
        label(list, "Хуже MIUI 12", 36, WHITE, true, 0);
        intro = label(list, "", 15, LILAC, false, 5);
        counter = label(list, "", 18, INK, true, 18);
        counter.setGravity(Gravity.CENTER);
        counter.setPadding(dp(6),dp(13),dp(6),dp(13));
        counter.setBackground(box(LILAC, 15));
        for (int i = 0; i < rows.length; i++) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setBackground(box(CARD, 10));
            row.setPadding(dp(12),dp(9),dp(12),dp(9));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
            lp.topMargin = dp(5);
            list.addView(row, lp);
            TextView task = label(row, Circus.TASKS[i], 14, WHITE, false, 0);
            task.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1));
            rows[i] = label(row, "", 12, LIME, true, 0);
            rows[i].setLayoutParams(new LinearLayout.LayoutParams(-2,-2));
            rows[i].setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        }
        action = label(list, "", 18, INK, true, 16);
        action.setGravity(Gravity.CENTER);
        action.setMinHeight(dp(56));
        action.setOnClickListener(v -> {
            if (Circus.until != 0) stopService(new Intent(this, Circus.class));
            else if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 13);
            } else startShow();
        });
        label(list, "Сеанс можно остановить здесь или из уведомления. После остановки Android может оставить процессы в кэше.", 13, LILAC, false, 12);
        setContentView(scroll);
    }
    private void startShow() {
        NotificationChannel channel = getSystemService(NotificationManager.class)
                .getNotificationChannel("circus");
        if (channel != null && channel.getImportance() == NotificationManager.IMPORTANCE_NONE) {
            explain();
            return;
        }
        startForegroundService(new Intent(this, Circus.class));
    }
    private void explain() {
        new AlertDialog.Builder(this).setTitle("Цирк на паузе")
                .setMessage("Для запуска включи уведомления. В уведомлении будет кнопка остановки всех служб.")
                .setNegativeButton("Отмена", null)
                .setPositiveButton("Уведомления", (d,w) -> startActivity(
                        new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                .putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName()))).show();
    }
    @Override public void onRequestPermissionsResult(int code, String[] names, int[] results) {
        super.onRequestPermissionsResult(code,names,results);
        if (code != 13) return;
        if (results.length > 0 && results[0] == PackageManager.PERMISSION_GRANTED) startShow();
        else explain();
    }
    private final Runnable redraw = new Runnable() {
        private boolean first = true, lastRunning;
        public void run() {
            boolean running = Circus.until != 0;
            if (!first && !running && !lastRunning) {
                ui.postDelayed(this, 500);
                return;
            }
            first = false;
            lastRunning = running;
            int n = 0;
            for (int i=0; i<rows.length; i++) {
                int pid = Circus.pids[i];
                if (pid > 0) n++;
                rows[i].setText(pid > 0 ? "PID "+pid : running ? "—" : "СПИТ");
                rows[i].setTextColor(pid > 0 ? LIME : LILAC);
            }
            long seconds = Math.max(0, (Circus.until - SystemClock.elapsedRealtime()+999)/1000);
            intro.setText(running ? "Службы в фоне. Номера процессов настоящие, обязанности выдуманы."
                    : "Восемь приложений будут работать в фоне две минуты. Нужны уведомления.");
            counter.setText(String.format(Locale.ROOT, "%d / 8 в фоне     •     %02d:%02d",
                    n, running ? seconds/60 : 2, seconds%60));
            action.setText(running ? "Остановить все" : "Запустить цирк");
            action.setBackground(box(running ? PINK : LIME, 28));
            ui.postDelayed(this, running ? 1000 : 500);
        }
    };
    @Override public void onResume() { super.onResume(); redraw.run(); }
    @Override public void onPause() { ui.removeCallbacks(redraw); super.onPause(); }
}

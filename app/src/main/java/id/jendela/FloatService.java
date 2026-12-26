package id.jendela;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.IBinder;
import android.text.*;
import android.view.*;
import android.view.inputmethod.EditorInfo;
import android.webkit.*;
import android.widget.*;

public class FloatService extends Service {
    private WindowManager wm;
    private WindowManager.LayoutParams p;
    private LinearLayout win;
    private TextView bubble;
    private WebView web;
    private EditText notes;
    private Context ui;
    private View cross;

    @Override public IBinder onBind(Intent i) { return null; }

    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    private GradientDrawable bg(int color, int radius) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(radius));
        g.setStroke(dp(3), 0xFF222222);
        return g;
    }

    @Override public int onStartCommand(Intent i, int flags, int id) {
        if (i != null && "STOP".equals(i.getAction())) { stopSelf(); return START_NOT_STICKY; }
        NotificationManager nm = getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel("f", "Jendela", NotificationManager.IMPORTANCE_LOW));
        PendingIntent stop = PendingIntent.getService(this, 0,
                new Intent(this, FloatService.class).setAction("STOP"), PendingIntent.FLAG_IMMUTABLE);
        startForeground(1, new Notification.Builder(this, "f")
                .setSmallIcon(android.R.drawable.ic_menu_view)
                .setContentTitle("Jendela mengambang aktif")
                .setContentText("Ketuk untuk menutup")
                .setContentIntent(stop).build());
        if (win == null) build();
        return START_NOT_STICKY;
    }

    private TextView btn(LinearLayout bar, String text, Runnable action) {
        TextView t = new TextView(ui);
        t.setText(text);
        t.setTextColor(0xFF222222);
        t.setTextSize(15);
        t.setBackground(bg(0xFFFFD23F, 18));
        t.setGravity(Gravity.CENTER);
        t.setOnClickListener(v -> action.run());
        bar.addView(t, new LinearLayout.LayoutParams(dp(34), dp(34)) {{ setMargins(dp(1), dp(4), dp(3), dp(4)); }});
        return t;
    }

    private void build() {
        ui = new ContextThemeWrapper(this, android.R.style.Theme_DeviceDefault);
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        p = new WindowManager.LayoutParams(dp(300), dp(420),
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY, 0, PixelFormat.TRANSLUCENT);
        p.gravity = Gravity.TOP | Gravity.START;
        p.x = dp(20);
        p.y = dp(80);
        setFocus(false);

        win = new LinearLayout(ui) {
            @Override public boolean dispatchTouchEvent(MotionEvent e) {
                // fokus hanya saat jendela disentuh, supaya keyboard aplikasi lain tetap jalan
                if (e.getAction() == MotionEvent.ACTION_OUTSIDE) focus(false);
                else if (e.getAction() == MotionEvent.ACTION_DOWN) focus(true);
                return super.dispatchTouchEvent(e);
            }
        };
        win.setOrientation(LinearLayout.VERTICAL);
        win.setBackground(bg(0xFFFFF3D6, 22));
        win.setClipToOutline(true);

        LinearLayout bar = new LinearLayout(ui);
                win.setPadding(dp(6), dp(6), dp(6), dp(2));
        bar.setBackground(bg(0xFF2EC4B6, 16));
        TextView title = new TextView(ui);
        title.setText("⠿");
        title.setTextColor(0xFF222222);
        title.setGravity(Gravity.CENTER_VERTICAL);
        title.setPadding(dp(10), 0, 0, 0);
        title.setOnTouchListener(drag(null));
        bar.addView(title, new LinearLayout.LayoutParams(0, dp(42), 1));
        btn(bar, "◀", () -> { if (web.canGoBack()) web.goBack(); });
        btn(bar, "✎", () -> {
            boolean show = notes.getVisibility() != View.VISIBLE;
            notes.setVisibility(show ? View.VISIBLE : View.GONE);
            web.setVisibility(show ? View.GONE : View.VISIBLE);
        });
        btn(bar, "◐", () -> { p.alpha = p.alpha < 1f ? 1f : 0.6f; update(); });
        btn(bar, "⊕", this::toggleCross);
        btn(bar, "—", this::minimize);
        btn(bar, "✕", this::stopSelf);
        win.addView(bar);

        EditText url = new EditText(ui);
        url.setHint("Cari atau ketik alamat");
        url.setSingleLine(true);
        url.setHintTextColor(0xFF777777);
        url.setTextSize(14);
        url.setBackground(bg(Color.WHITE, 18));
        url.setPadding(dp(14), dp(8), dp(14), dp(8));
        url.setTextColor(0xFF222222);
        url.setImeOptions(EditorInfo.IME_ACTION_GO);
        url.setOnEditorActionListener((v, a, e) -> {
            String s = url.getText().toString().trim();
            if (s.startsWith("http")) web.loadUrl(s);
            else if (s.contains(".") && !s.contains(" ")) web.loadUrl("https://" + s);
            else web.loadUrl("https://www.google.com/search?q=" + Uri.encode(s));
            notes.setVisibility(View.GONE);
            web.setVisibility(View.VISIBLE);
            return true;
        });
        win.addView(url, new LinearLayout.LayoutParams(-1, -2) {{ setMargins(0, dp(6), 0, dp(4)); }});

        LinearLayout quick = new LinearLayout(ui);
        String[][] sites = {{"Google", "https://www.google.com"}, {"YouTube", "https://m.youtube.com"},
                {"TikTok", "https://www.tiktok.com"}, {"IG", "https://www.instagram.com"}};
        for (String[] site : sites) {
            TextView c = new TextView(ui);
            c.setText(site[0]);
            c.setTextSize(12);
            c.setTextColor(0xFF222222);
            c.setGravity(Gravity.CENTER);
            c.setBackground(bg(0xFFFF9FB2, 14));
            c.setOnClickListener(v -> {
                notes.setVisibility(View.GONE);
                web.setVisibility(View.VISIBLE);
                web.loadUrl(site[1]);
            });
            quick.addView(c, new LinearLayout.LayoutParams(0, dp(30), 1) {{ setMargins(dp(2), 0, dp(2), dp(4)); }});
        }
        win.addView(quick);

        FrameLayout body = new FrameLayout(ui);
        web = new WebView(ui);
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setDomStorageEnabled(true);
        web.setWebViewClient(new WebViewClient());
        web.loadUrl("https://www.google.com");
        body.addView(web);

        SharedPreferences sp = getSharedPreferences("n", MODE_PRIVATE);
        notes = new EditText(ui);
        notes.setGravity(Gravity.TOP);
        notes.setHintTextColor(0xFF777777);
        notes.setHint("Catatan (tersimpan otomatis)");
        notes.setTextColor(0xFF222222);
        notes.setText(sp.getString("t", ""));
        notes.setVisibility(View.GONE);
        notes.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            public void onTextChanged(CharSequence s, int a, int b, int c) {}
            public void afterTextChanged(Editable s) { sp.edit().putString("t", s.toString()).apply(); }
        });
        body.addView(notes);
        win.addView(body, new LinearLayout.LayoutParams(-1, 0, 1));

        TextView grip = new TextView(ui);
        grip.setText("◢");
        grip.setTextColor(0xFF222222);
        grip.setTextSize(20);
        grip.setGravity(Gravity.END);
        grip.setPadding(dp(30), 0, dp(8), dp(4));
        grip.setOnTouchListener(resize());
        win.addView(grip, new LinearLayout.LayoutParams(-2, -2) {{ gravity = Gravity.END; }});

        wm.addView(win, p);
    }

    private void setFocus(boolean on) {
        p.flags = WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                | WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH
                | (on ? 0 : WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE);
    }

    private void focus(boolean on) { setFocus(on); update(); }

    private void update() { wm.updateViewLayout(bubble != null ? bubble : win, p); }

    private View.OnTouchListener drag(Runnable tap) {
        return new View.OnTouchListener() {
            float dx, dy; int sx, sy; boolean moved;
            public boolean onTouch(View v, MotionEvent e) {
                if (e.getAction() == MotionEvent.ACTION_DOWN) {
                    dx = e.getRawX(); dy = e.getRawY(); sx = p.x; sy = p.y; moved = false;
                } else if (e.getAction() == MotionEvent.ACTION_MOVE) {
                    int mx = (int) (e.getRawX() - dx), my = (int) (e.getRawY() - dy);
                    if (Math.abs(mx) + Math.abs(my) > dp(8)) moved = true;
                    if (moved) { p.x = sx + mx; p.y = Math.max(0, sy + my); update(); }
                } else if (e.getAction() == MotionEvent.ACTION_UP && !moved && tap != null) tap.run();
                return true;
            }
        };
    }

    private View.OnTouchListener resize() {
        return new View.OnTouchListener() {
            float dx, dy; int w, h;
            public boolean onTouch(View v, MotionEvent e) {
                if (e.getAction() == MotionEvent.ACTION_DOWN) {
                    dx = e.getRawX(); dy = e.getRawY(); w = p.width; h = p.height;
                } else if (e.getAction() == MotionEvent.ACTION_MOVE) {
                    p.width = Math.max(dp(300), (int) (w + e.getRawX() - dx));
                    p.height = Math.max(dp(260), (int) (h + e.getRawY() - dy));
                    update();
                }
                return true;
            }
        };
    }

    private void toggleCross() {
        if (cross != null) { wm.removeView(cross); cross = null; return; }
        cross = new View(ui) {
            final Paint c = new Paint(Paint.ANTI_ALIAS_FLAG);
            @Override protected void onDraw(Canvas g) {
                float m = getWidth() / 2f, gap = dp(4), end = dp(12);
                c.setColor(Color.GREEN);
                c.setStrokeWidth(dp(2));
                g.drawLine(m - end, m, m - gap, m, c);
                g.drawLine(m + gap, m, m + end, m, c);
                g.drawLine(m, m - end, m, m - gap, c);
                g.drawLine(m, m + gap, m, m + end, c);
                g.drawCircle(m, m, dp(1), c);
            }
        };
        WindowManager.LayoutParams q = new WindowManager.LayoutParams(dp(32), dp(32),
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN, PixelFormat.TRANSLUCENT);
        q.gravity = Gravity.CENTER;
        q.alpha = 0.8f; // Android 12+: di atas ini sentuhan ke game diblokir
        if (android.os.Build.VERSION.SDK_INT >= 28)
            q.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
        wm.addView(cross, q);
    }

    private void minimize() {
        int w = p.width, h = p.height;
        wm.removeView(win);
        setFocus(false);
        p.width = p.height = dp(56);
        bubble = new TextView(ui);
        bubble.setText("❐");
        bubble.setTextSize(24);
        bubble.setTextColor(Color.WHITE);
        bubble.setGravity(Gravity.CENTER);
        bubble.setBackground(bg(0xFFFF6B35, 28));
        bubble.setOnTouchListener(drag(() -> {
            wm.removeView(bubble);
            bubble = null;
            p.width = w;
            p.height = h;
            wm.addView(win, p);
        }));
        wm.addView(bubble, p);
    }

    @Override public void onDestroy() {
        if (cross != null) wm.removeView(cross);
        if (bubble != null) wm.removeView(bubble);
        else if (win != null) wm.removeView(win);
        if (web != null) web.destroy();
        super.onDestroy();
    }
}

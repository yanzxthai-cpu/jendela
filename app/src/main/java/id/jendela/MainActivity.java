package id.jendela;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.widget.*;

public class MainActivity extends Activity {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setGravity(Gravity.CENTER);
        l.setPadding(60, 60, 60, 60);
        Button start = new Button(this);
        start.setText("Buka jendela mengambang");
        start.setOnClickListener(v -> {
            if (!Settings.canDrawOverlays(this)) {
                Toast.makeText(this, "Aktifkan izin tampil di atas aplikasi lain", Toast.LENGTH_LONG).show();
                startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:" + getPackageName())));
                return;
            }
            startForegroundService(new Intent(this, FloatService.class));
            moveTaskToBack(true);
        });
        l.addView(start);
        Button pick = new Button(this);
        pick.setText("Pilih aplikasi (mode jendela)");
        pick.setOnClickListener(v -> pickApp());
        l.addView(pick);
        l.setBackgroundColor(0xFFFFF3D6);
        for (int i = 0; i < l.getChildCount(); i++) {
            Button x = (Button) l.getChildAt(i);
            x.setBackgroundColor(i == 0 ? 0xFFFF6B35 : 0xFFFFD23F);
            x.setTextColor(0xFF222222);
        }
        setContentView(l);
        if (Build.VERSION.SDK_INT >= 33)
            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 1);
    }

    private void pickApp() {
        android.content.pm.PackageManager pm = getPackageManager();
        java.util.List<android.content.pm.ResolveInfo> apps = pm.queryIntentActivities(
                new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0);
        apps.sort(new android.content.pm.ResolveInfo.DisplayNameComparator(pm));
        String[] names = new String[apps.size()];
        for (int i = 0; i < names.length; i++) names[i] = apps.get(i).loadLabel(pm).toString();
        new android.app.AlertDialog.Builder(this).setTitle("Pilih aplikasi").setItems(names, (d, n) -> {
            Intent open = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                    .setClassName(apps.get(n).activityInfo.packageName, apps.get(n).activityInfo.name)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_MULTIPLE_TASK);
            android.util.DisplayMetrics m = getResources().getDisplayMetrics();
            android.app.ActivityOptions o = android.app.ActivityOptions.makeBasic();
            o.setLaunchBounds(new android.graphics.Rect(m.widthPixels / 10, m.heightPixels / 6,
                    m.widthPixels * 9 / 10, m.heightPixels * 2 / 3));
            try { startActivity(open, o.toBundle()); }
            catch (Exception e) { Toast.makeText(this, "Gagal membuka aplikasi", Toast.LENGTH_SHORT).show(); }
        }).show();
    }
}

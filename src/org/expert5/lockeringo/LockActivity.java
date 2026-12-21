package org.expert5.lockeringo;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TableLayout;
import android.widget.TableRow;
import android.widget.TextView;

public class LockActivity extends Activity {
    private String targetPkg;
    private boolean isSelf;
    private StringBuilder input = new StringBuilder();
    private TextView dotsView;
    private boolean unlocked = false;

    protected void onCreate(Bundle savedInstanceState) {
        setTheme(Prefs.themeRes(this));
        super.onCreate(savedInstanceState);

        Intent src = getIntent();
        targetPkg = src != null ? src.getStringExtra(LockService.EXTRA_PKG) : null;
        isSelf = src != null && src.getBooleanExtra(LockService.EXTRA_SELF, false);
        if (targetPkg == null) targetPkg = Prefs.PKG;

        PackageManager pm = getPackageManager();
        CharSequence label = targetPkg;
        Drawable icon = null;
        try {
            ApplicationInfo ai = pm.getApplicationInfo(targetPkg, 0);
            label = pm.getApplicationLabel(ai);
            icon = pm.getApplicationIcon(ai);
        } catch (Throwable t) {
        }

        float d = getResources().getDisplayMetrics().density;
        int p = (int) (12 * d);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setPadding(p, p * 2, p, p);

        LinearLayout center = new LinearLayout(this);
        center.setOrientation(LinearLayout.VERTICAL);
        center.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams centerLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f);
        root.addView(center, centerLp);

        ImageView iv = new ImageView(this);
        if (icon != null) iv.setImageDrawable(icon);
        int iconSz = (int) (56 * d);
        center.addView(iv, new LinearLayout.LayoutParams(iconSz, iconSz));

        TextView tvName = new TextView(this);
        tvName.setText(label);
        tvName.setGravity(Gravity.CENTER);
        tvName.setTextSize(18f);
        tvName.setPadding(0, (int) (8 * d), 0, 0);
        center.addView(tvName);

        TextView tvStatus = new TextView(this);
        tvStatus.setText("Заблокированно");
        tvStatus.setGravity(Gravity.CENTER);
        tvStatus.setTextSize(14f);
        tvStatus.setPadding(0, (int) (4 * d), 0, (int) (14 * d));
        center.addView(tvStatus);

        dotsView = new TextView(this);
        dotsView.setGravity(Gravity.CENTER);
        dotsView.setTextSize(24f);
        dotsView.setPadding(0, 0, 0, (int) (14 * d));
        center.addView(dotsView);
        updateDots();

        TableLayout pad = new TableLayout(this);
        pad.setShrinkAllColumns(true);
        pad.setStretchAllColumns(true);
        String[][] rows = {
                {"1", "2", "3"},
                {"4", "5", "6"},
                {"7", "8", "9"},
                {"C", "0", "<-"}
        };
        int btnH = (int) (48 * d);
        for (int r = 0; r < 4; r++) {
            TableRow tr = new TableRow(this);
            for (int c = 0; c < 3; c++) {
                final String key = rows[r][c];
                Button b = new Button(this);
                b.setText(key);
                b.setTextSize(18f);
                TableRow.LayoutParams blp = new TableRow.LayoutParams(0, btnH, 1f);
                blp.setMargins((int) (3 * d), (int) (3 * d), (int) (3 * d), (int) (3 * d));
                b.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) {
                        onKey(key);
                    }
                });
                tr.addView(b, blp);
            }
            pad.addView(tr);
        }
        LinearLayout.LayoutParams padLp = new LinearLayout.LayoutParams(
                (int) (240 * d), LinearLayout.LayoutParams.WRAP_CONTENT);
        center.addView(pad, padLp);

        TextView footer = new TextView(this);
        footer.setText("Lockeringo");
        footer.setTextColor(Color.parseColor("#888888"));
        footer.setTextSize(12f);
        footer.setGravity(Gravity.CENTER);
        root.addView(footer);

        setContentView(root);
    }

    private void onKey(String k) {
        if ("C".equals(k)) {
            input.setLength(0);
        } else if ("<-".equals(k)) {
            if (input.length() > 0) input.deleteCharAt(input.length() - 1);
        } else {
            input.append(k);
        }
        updateDots();
        String expected = Prefs.getPin(this);
        if (expected != null && expected.length() > 0 && input.toString().equals(expected)) {
            unlocked = true;
            LockService.markUnlocked(targetPkg, isSelf);
            Intent u = new Intent(LockService.ACT_UNLOCK);
            u.putExtra(LockService.EXTRA_PKG, targetPkg);
            u.putExtra(LockService.EXTRA_SELF, isSelf);
            sendBroadcast(u);
            finish();
        } else if (expected != null && input.length() >= expected.length()) {
            input.setLength(0);
            updateDots();
        }
    }

    private void updateDots() {
        int n = input.length();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < n; i++) sb.append('•');
        dotsView.setText(sb.toString());
    }

    private void goHome() {
        unlocked = false;
        Intent i = new Intent(Intent.ACTION_MAIN);
        i.addCategory(Intent.CATEGORY_HOME);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(i);
        finish();
    }

    public void onBackPressed() {
        goHome();
    }

    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_BACK) {
            goHome();
            return true;
        }
        if (keyCode == KeyEvent.KEYCODE_SEARCH || keyCode == KeyEvent.KEYCODE_MENU) {
            return true;
        }
        return super.onKeyDown(keyCode, event);
    }

    protected void onUserLeaveHint() {
        super.onUserLeaveHint();
        if (!unlocked) finish();
    }

    protected void onPause() {
        super.onPause();
        if (!unlocked && !isFinishing()) {
            finish();
        }
    }
}


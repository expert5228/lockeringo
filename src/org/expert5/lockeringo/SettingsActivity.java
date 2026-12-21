package org.expert5.lockeringo;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

public class SettingsActivity extends Activity {
    private boolean darkSnapshot;

    protected void onCreate(Bundle savedInstanceState) {
        darkSnapshot = Prefs.isDarkTheme(this);
        setTheme(Prefs.themeRes(this));
        super.onCreate(savedInstanceState);

        float d = getResources().getDisplayMetrics().density;
        int p = (int) (14 * d);

        ScrollView sv = new ScrollView(this);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(p, p, p, p);
        sv.addView(box);

        CheckBox cbSelf = new CheckBox(this);
        cbSelf.setText("Защищать настройки Lockeringo");
        cbSelf.setChecked(Prefs.isProtectSelf(this));
        cbSelf.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            public void onCheckedChanged(CompoundButton b, boolean v) {
                Prefs.setBool(SettingsActivity.this, Prefs.K_SELF, v);
            }
        });
        box.addView(cbSelf);

        CheckBox cbNotif = new CheckBox(this);
        cbNotif.setText("Уведомление в шторке");
        cbNotif.setChecked(Prefs.isShowNotification(this));
        cbNotif.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            public void onCheckedChanged(CompoundButton b, boolean v) {
                Prefs.setBool(SettingsActivity.this, Prefs.K_NOTIF, v);
                if (Prefs.isServiceEnabled(SettingsActivity.this)) {
                    startService(new Intent(SettingsActivity.this, LockService.class));
                }
            }
        });
        box.addView(cbNotif);

        CheckBox cbRoot = new CheckBox(this);
        cbRoot.setText("Анти OOM Killer (ROOT)");
        cbRoot.setChecked(Prefs.isAntiOomRoot(this));
        cbRoot.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            public void onCheckedChanged(CompoundButton b, boolean v) {
                Prefs.setBool(SettingsActivity.this, Prefs.K_ROOT, v);
                                if (v && Prefs.isServiceEnabled(SettingsActivity.this)) {
                    startService(new Intent(SettingsActivity.this, LockService.class));
                }
            }
        });
        box.addView(cbRoot);

        CheckBox cbDark = new CheckBox(this);
        cbDark.setText("Тёмная тема");
        cbDark.setChecked(Prefs.isDarkTheme(this));
        cbDark.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            public void onCheckedChanged(CompoundButton b, boolean v) {
                Prefs.setBool(SettingsActivity.this, Prefs.K_DARK, v);
                Intent i = getIntent();
                finish();
                startActivity(i);
            }
        });
        box.addView(cbDark);

        LinearLayout about = new LinearLayout(this);
        about.setOrientation(LinearLayout.VERTICAL);
        about.setGravity(Gravity.CENTER_HORIZONTAL);
        about.setPadding(0, p * 2, 0, 0);

        ImageView iv = new ImageView(this);
        int iconId = getResources().getIdentifier("ic_launcher", "drawable", getPackageName());
        if (iconId != 0) iv.setImageResource(iconId);
        int sz = (int) (48 * d);
        about.addView(iv, new LinearLayout.LayoutParams(sz, sz));

        TextView tvVer = new TextView(this);
        tvVer.setText("Lockeringo v1.0");
        tvVer.setGravity(Gravity.CENTER);
        tvVer.setTextSize(16f);
        tvVer.setPadding(0, (int) (6 * d), 0, (int) (4 * d));
        about.addView(tvVer);

        TextView tvDesc = new TextView(this);
        tvDesc.setText("Lockeringo - минималистичный блокировщик выбранных приложений по PIN-коду с поддержкой Android 1.5+. Работает полностью автономно, не содержит рекламы и трекеров.");
        tvDesc.setGravity(Gravity.CENTER);
        tvDesc.setTextSize(13f);
        tvDesc.setPadding(0, 0, 0, (int) (10 * d));
        about.addView(tvDesc);

        Button btnSite = new Button(this);
        btnSite.setText("Сайт программы");
        btnSite.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                Intent i = new Intent(Intent.ACTION_VIEW, android.net.Uri.parse("http://expert5.mywire.org/apps.html"));
                startActivity(i);
            }
        });
        about.addView(btnSite);
        box.addView(about);

        setContentView(sv);
    }

    protected void onResume() {
        super.onResume();
        if (darkSnapshot != Prefs.isDarkTheme(this)) {
            Intent i = getIntent();
            finish();
            startActivity(i);
        }
    }
}

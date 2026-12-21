package org.expert5.lockeringo;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.io.File;
import java.io.InputStream;

public class SettingsActivity extends Activity {
    private boolean darkSnapshot;
    private CheckBox cbAdmin;
    private CheckBox cbRoot;
    private CheckBox cbSys;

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

        cbSys = new CheckBox(this);
        cbSys.setText("Системные приложения");
        cbSys.setChecked(Prefs.isShowSystem(this));
        cbSys.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                if (cbSys.isChecked()) {
                    // Сначала держим выключенным, пока пользователь не согласится
                    cbSys.setChecked(false);
                    new AlertDialog.Builder(SettingsActivity.this)
                            .setTitle("Внимание")
                            .setMessage("Блокировка системных приложений может нарушить работу устройства или привести к циклу блокировки. Автор не несёт ответственности за последствия. Включить?")
                            .setPositiveButton("Включить", new DialogInterface.OnClickListener() {
                                public void onClick(DialogInterface dialog, int which) {
                                    Prefs.setBool(SettingsActivity.this, Prefs.K_SHOW_SYS, true);
                                    cbSys.setChecked(true);
                                }
                            })
                            .setNegativeButton("Отмена", null)
                            .show();
                } else {
                    Prefs.setBool(SettingsActivity.this, Prefs.K_SHOW_SYS, false);
                }
            }
        });
        box.addView(cbSys);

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

        final Button btnNotifIcon = new Button(this);
        final String[] modes = {"Иконка: Обычная (3D)", "Иконка: 2D-замок", "Иконка: Пустая"};
        btnNotifIcon.setText(modes[Prefs.getNotifIconMode(this) % 3]);
        btnNotifIcon.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                int next = (Prefs.getNotifIconMode(SettingsActivity.this) + 1) % 3;
                Prefs.setInt(SettingsActivity.this, Prefs.K_NOTIF_ICON, next);
                btnNotifIcon.setText(modes[next]);
                if (Prefs.isServiceEnabled(SettingsActivity.this)) {
                    startService(new Intent(SettingsActivity.this, LockService.class));
                }
            }
        });
        box.addView(btnNotifIcon);

        cbRoot = new CheckBox(this);
        cbRoot.setText("Анти OOM Killer (ROOT)");
        cbRoot.setChecked(Prefs.isAntiOomRoot(this));
        cbRoot.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                if (!cbRoot.isChecked()) {
                    Prefs.setBool(SettingsActivity.this, Prefs.K_ROOT, false);
                    return;
                }
                // Откатываем визуально до реального подтверждения su
                cbRoot.setChecked(false);
                cbRoot.setEnabled(false);
                new Thread(new Runnable() {
                    public void run() {
                        final boolean ok = checkRoot();
                        runOnUiThread(new Runnable() {
                            public void run() {
                                cbRoot.setEnabled(true);
                                Prefs.setBool(SettingsActivity.this, Prefs.K_ROOT, ok);
                                cbRoot.setChecked(ok);
                                if (ok) {
                                    if (Prefs.isServiceEnabled(SettingsActivity.this)) {
                                        startService(new Intent(SettingsActivity.this, LockService.class));
                                    }
                                } else {
                                    Toast.makeText(SettingsActivity.this, "ROOT отклонён или недоступен", Toast.LENGTH_SHORT).show();
                                }
                            }
                        });
                    }
                }).start();
            }
        });
        box.addView(cbRoot);

        if (Prefs.sdk() >= 8) {
            cbAdmin = new CheckBox(this);
            cbAdmin.setText("Защита от удаления (Администратор)");
            cbAdmin.setChecked(AdminHelper.isAdminActive(this));
            cbAdmin.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    if (AdminHelper.isAdminActive(SettingsActivity.this)) {
                        AdminHelper.removeAdmin(SettingsActivity.this);
                        cbAdmin.setChecked(false);
                    } else {
                        // Не ставим true до возврата из системного окна
                        cbAdmin.setChecked(false);
                        AdminHelper.requestAdmin(SettingsActivity.this);
                    }
                }
            });
            box.addView(cbAdmin);
        }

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
        tvVer.setText("Lockeringo v1.1");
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

    public boolean onCreateOptionsMenu(Menu menu) {
        menu.add(0, 1, 0, "Системные приложения");
        menu.add(0, 2, 1, "Закрыть настройки");
        return true;
    }

    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == 1 && cbSys != null) {
            cbSys.performClick();
            return true;
        }
        if (item.getItemId() == 2) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    protected void onResume() {
        super.onResume();
        if (darkSnapshot != Prefs.isDarkTheme(this)) {
            Intent i = getIntent();
            finish();
            startActivity(i);
            return;
        }
        if (cbAdmin != null && Prefs.sdk() >= 8) {
            cbAdmin.setChecked(AdminHelper.isAdminActive(this));
        }
        if (cbRoot != null) {
            cbRoot.setChecked(Prefs.isAntiOomRoot(this));
        }
    }

    private boolean checkRoot() {
        String su = findSu();
        if (su == null) return false;
        java.lang.Process p = null;
        try {
            p = Runtime.getRuntime().exec(new String[]{su, "-c", "id"});
            drain(p.getInputStream());
            drain(p.getErrorStream());
            return p.waitFor() == 0;
        } catch (Throwable t) {
            return false;
        } finally {
            if (p != null) {
                try { p.destroy(); } catch (Throwable t) {}
            }
        }
    }

    private String findSu() {
        String[] paths = {"/system/xbin/su", "/system/bin/su", "/sbin/su", "su"};
        for (int i = 0; i < paths.length; i++) {
            if ("su".equals(paths[i])) return paths[i];
            try {
                if (new File(paths[i]).exists()) return paths[i];
            } catch (Throwable t) {
            }
        }
        return null;
    }

    private void drain(InputStream is) {
        if (is == null) return;
        try {
            byte[] buf = new byte[128];
            while (is.read(buf) != -1) {
            }
            is.close();
        } catch (Throwable t) {
        }
    }
}


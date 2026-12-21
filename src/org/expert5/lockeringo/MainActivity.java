package org.expert5.lockeringo;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class MainActivity extends Activity {
    private boolean pinDialogOpen = false;
    private boolean darkSnapshot;
    private boolean showSysSnapshot;
    private ListView listView;
    private AppAdapter adapter;

    private static class AppItem {
        String pkg;
        String name;
        Drawable icon;
    }

    protected void onCreate(Bundle savedInstanceState) {
        darkSnapshot = Prefs.isDarkTheme(this);
        showSysSnapshot = Prefs.isShowSystem(this);
        setTheme(Prefs.themeRes(this));
        super.onCreate(savedInstanceState);

        if (Prefs.isServiceEnabled(this)) {
            startService(new Intent(this, LockService.class));
        }

        float d = getResources().getDisplayMetrics().density;
        int p = (int) (8 * d);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);

        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(p, p, p, p);

        CheckBox cbSvc = new CheckBox(this);
        cbSvc.setText("Защита включена");
        cbSvc.setChecked(Prefs.isServiceEnabled(this));
        cbSvc.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            public void onCheckedChanged(CompoundButton b, boolean checked) {
                Prefs.setServiceEnabled(MainActivity.this, checked);
                Intent si = new Intent(MainActivity.this, LockService.class);
                if (checked) startService(si);
                else stopService(si);
            }
        });
        bar.addView(cbSvc, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        Button btnPin = new Button(this);
        btnPin.setText("Сменить PIN");
        btnPin.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                showPinSetupDialog(false);
            }
        });
        bar.addView(btnPin);

        Button btnCfg = new Button(this);
        btnCfg.setText("Настройки");
        btnCfg.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, SettingsActivity.class));
            }
        });
        bar.addView(btnCfg);

        root.addView(bar);

        listView = new ListView(this);
        adapter = new AppAdapter(loadApps());
        listView.setAdapter(adapter);
        root.addView(listView, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        setContentView(root);
    }

    protected void onResume() {
        super.onResume();
        if (darkSnapshot != Prefs.isDarkTheme(this)) {
            Intent i = getIntent();
            finish();
            startActivity(i);
            return;
        }
        String pin = Prefs.getPin(this);
        if (pin == null || pin.length() == 0) {
            if (!pinDialogOpen) showPinSetupDialog(true);
            return;
        }
        if (Prefs.isProtectSelf(this) && !LockService.selfUnlocked) {
            Intent i = new Intent(this, LockActivity.class);
            i.putExtra(LockService.EXTRA_PKG, Prefs.PKG);
            i.putExtra(LockService.EXTRA_SELF, true);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_REORDER_TO_FRONT | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(i);
            return;
        }
        boolean curSys = Prefs.isShowSystem(this);
        if (showSysSnapshot != curSys) {
            showSysSnapshot = curSys;
            adapter = new AppAdapter(loadApps());
            if (listView != null) listView.setAdapter(adapter);
        } else if (adapter != null) {
            adapter.notifyDataSetChanged();
        }
    }

    private void showPinSetupDialog(final boolean firstTime) {
        pinDialogOpen = true;
        float d = getResources().getDisplayMetrics().density;
        int p = (int) (12 * d);

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(p, p, p, p);

        final EditText et1 = new EditText(this);
        et1.setHint("Новый PIN (4 цифры)");
        et1.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        box.addView(et1);

        final EditText et2 = new EditText(this);
        et2.setHint("Повторите PIN");
        et2.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        box.addView(et2);

        AlertDialog.Builder ab = new AlertDialog.Builder(this);
        ab.setTitle(firstTime ? "Задайте PIN" : "Сменить PIN");
        ab.setView(box);
        ab.setCancelable(!firstTime);
        ab.setPositiveButton("OK", new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface dialog, int which) {
                pinDialogOpen = false;
                String p1 = et1.getText().toString().trim();
                String p2 = et2.getText().toString().trim();
                if (p1.length() != 4 || !p1.equals(p2)) {
                    Toast.makeText(MainActivity.this, "Нужны 2 одинаковые 4-значные цифры", Toast.LENGTH_SHORT).show();
                    showPinSetupDialog(firstTime);
                    return;
                }
                Prefs.setPin(MainActivity.this, p1);
                LockService.selfUnlocked = true;
            }
        });
        if (!firstTime) {
            ab.setNegativeButton("Отмена", new DialogInterface.OnClickListener() {
                public void onClick(DialogInterface dialog, int which) {
                    pinDialogOpen = false;
                }
            });
        }
        ab.show();
    }

    private List<AppItem> loadApps() {
        PackageManager pm = getPackageManager();
        HashSet<String> pkgs = new HashSet<String>();

        Intent main = new Intent(Intent.ACTION_MAIN);
        main.addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> ris = pm.queryIntentActivities(main, 0);
        for (ResolveInfo r : ris) {
            if (r.activityInfo != null) pkgs.add(r.activityInfo.packageName);
        }

        HashSet<String> alwaysKeep = new HashSet<String>();
        alwaysKeep.add("com.android.settings");
        alwaysKeep.add("com.android.packageinstaller");
        alwaysKeep.add("com.android.gallery");
        alwaysKeep.add("com.android.gallery3d");
        alwaysKeep.add("com.sec.android.gallery3d");
        pkgs.addAll(alwaysKeep);

        boolean showSys = Prefs.isShowSystem(this);
        if (showSys) {
            List<ApplicationInfo> all = pm.getInstalledApplications(0);
            for (ApplicationInfo ai : all) {
                if ((ai.flags & ApplicationInfo.FLAG_SYSTEM) != 0) {
                    pkgs.add(ai.packageName);
                }
            }
        } else {
            HashSet<String> filtered = new HashSet<String>();
            for (String pkg : pkgs) {
                if (alwaysKeep.contains(pkg)) {
                    filtered.add(pkg);
                    continue;
                }
                if ("com.android.systemui".equals(pkg)) continue;
                try {
                    ApplicationInfo ai = pm.getApplicationInfo(pkg, 0);
                    boolean isSys = (ai.flags & ApplicationInfo.FLAG_SYSTEM) != 0;
                    if (!isSys || isUserFacingBasic(pkg)) {
                        filtered.add(pkg);
                    }
                } catch (Throwable t) {
                }
            }
            pkgs = filtered;
        }

        pkgs.remove(Prefs.PKG);

        List<AppItem> out = new ArrayList<AppItem>();
        for (String pkg : pkgs) {
            try {
                PackageInfo pi = pm.getPackageInfo(pkg, 0);
                ApplicationInfo ai = pi.applicationInfo;
                if (ai == null) continue;
                AppItem item = new AppItem();
                item.pkg = pkg;
                item.name = pm.getApplicationLabel(ai).toString();
                if ("com.android.systemui".equals(pkg)) {
                    item.name = item.name + " [ОПАСНО]";
                }
                item.icon = pm.getApplicationIcon(ai);
                out.add(item);
            } catch (Throwable t) {
            }
        }
        Collections.sort(out, new Comparator<AppItem>() {
            public int compare(AppItem a, AppItem b) {
                return a.name.compareToIgnoreCase(b.name);
            }
        });
        return out;
    }

    private boolean isUserFacingBasic(String pkg) {
        return pkg.contains("gallery") || pkg.contains("settings") || pkg.contains("packageinstaller");
    }

    private class AppAdapter extends BaseAdapter {
        private final List<AppItem> data;
        private final Set<String> locked;

        AppAdapter(List<AppItem> data) {
            this.data = data;
            this.locked = Prefs.getLocked(MainActivity.this);
        }

        public int getCount() {
            return data.size();
        }

        public Object getItem(int position) {
            return data.get(position);
        }

        public long getItemId(int position) {
            return position;
        }

        public View getView(int position, View convertView, ViewGroup parent) {
            float d = getResources().getDisplayMetrics().density;
            int p = (int) (8 * d);
            LinearLayout row;
            ImageView iv;
            TextView tv;
            CheckBox cb;
            if (convertView == null) {
                row = new LinearLayout(MainActivity.this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(p, p, p, p);

                iv = new ImageView(MainActivity.this);
                int sz = (int) (36 * d);
                row.addView(iv, new LinearLayout.LayoutParams(sz, sz));

                tv = new TextView(MainActivity.this);
                tv.setPadding(p, 0, p, 0);
                row.addView(tv, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

                cb = new CheckBox(MainActivity.this);
                row.addView(cb);
                row.setTag(new Object[]{iv, tv, cb});
            } else {
                row = (LinearLayout) convertView;
                Object[] tag = (Object[]) row.getTag();
                iv = (ImageView) tag[0];
                tv = (TextView) tag[1];
                cb = (CheckBox) tag[2];
            }

            final AppItem item = data.get(position);
            iv.setImageDrawable(item.icon);
            tv.setText(item.name);
            cb.setOnCheckedChangeListener(null);
            cb.setChecked(locked.contains(item.pkg));
            cb.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
                public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                    if (isChecked) locked.add(item.pkg);
                    else locked.remove(item.pkg);
                    Prefs.setLockedPkg(MainActivity.this, item.pkg, isChecked);
                }
            });
            return row;
        }
    }
}

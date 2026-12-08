package com.myfedoraacc.travelmode;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

/** Setup screen shown from the app icon: walks through the Redmi / HyperOS settings. */
public class MainActivity extends Activity {

    private TextView status;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout page = Ui.page(this);
        page.setPadding(Ui.dp(this, 24), Ui.dp(this, 48), Ui.dp(this, 24), Ui.dp(this, 40));

        page.addView(Ui.text(this, "Travel Mode", 30, Ui.TEXT, true));
        page.addView(Ui.text(this,
                "Press your accessibility button to jump into a black, distraction-free "
                        + "space with flashcards, notes and motion cues against car sickness.",
                15, Ui.DIM, false), Ui.topMargin(this, 8));

        status = Ui.text(this, "", 16, Ui.TEXT, true);
        status.setBackground(Ui.rounded(this, Ui.CARD, 12));
        status.setPadding(Ui.dp(this, 16), Ui.dp(this, 14), Ui.dp(this, 16), Ui.dp(this, 14));
        page.addView(status, Ui.topMargin(this, 20));

        Button start = Ui.button(this, "Start Travel Mode now", Ui.ACCENT_BG);
        start.setOnClickListener(v -> startActivity(new Intent(this, TravelActivity.class)));
        page.addView(start, Ui.topMargin(this, 12));

        section(page, "1. Turn on the service",
                "Accessibility → Downloaded apps (or Installed services) → Travel Mode → turn it on.",
                "Open Accessibility settings", v -> open(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));

        section(page, "2. If it says “Restricted setting”",
                "Android blocks accessibility for apps installed from an APK until you allow it. "
                        + "Open App info, tap ⋮ (top right) → “Allow restricted settings”, "
                        + "then go back to step 1.",
                "Open App info", v -> openAppInfo());

        section(page, "3. Put it on the accessibility button",
                "In the Travel Mode accessibility page, turn on the shortcut and choose "
                        + "“Accessibility button” (the floating button or the button in the navigation bar). "
                        + "Pressing it now opens Travel Mode.",
                "Open Accessibility settings", v -> open(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));

        section(page, "4. Redmi / HyperOS: allow pop-up windows",
                "HyperOS can stop apps opening a screen from the background. In Other permissions, allow "
                        + "“Display pop-up windows while running in the background”.",
                "Open Other permissions", v -> openXiaomiPermissions());

        section(page, "5. Redmi / HyperOS: keep it alive",
                "Turn on Autostart, and set Battery saver to “No restrictions”, so HyperOS "
                        + "does not switch the service off.",
                "Open Autostart", v -> openXiaomiAutostart());

        Button battery = Ui.button(this, "Open battery settings (App info → Battery)", Ui.CARD2);
        battery.setOnClickListener(v -> openAppInfo());
        page.addView(battery, Ui.topMargin(this, 8));

        setContentView(Ui.scroll(this, page));
    }

    @Override
    protected void onResume() {
        super.onResume();
        boolean on = serviceEnabled();
        status.setText(on
                ? "✓  Service is on. Press the accessibility button to start."
                : "✕  Service is off. Follow the steps below.");
        status.setTextColor(on ? 0xFF81C784 : 0xFFFF8A80);
    }

    private void section(LinearLayout page, String title, String body, String action,
                         View.OnClickListener click) {
        page.addView(Ui.text(this, title, 18, Ui.TEXT, true), Ui.topMargin(this, 28));
        page.addView(Ui.text(this, body, 14, Ui.DIM, false), Ui.topMargin(this, 6));
        Button b = Ui.button(this, action, Ui.CARD2);
        b.setOnClickListener(click);
        page.addView(b, Ui.topMargin(this, 10));
    }

    private boolean serviceEnabled() {
        String list = Settings.Secure.getString(getContentResolver(),
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        if (list == null) return false;
        ComponentName cn = new ComponentName(this, TravelAccessibilityService.class);
        return list.contains(cn.flattenToString()) || list.contains(cn.flattenToShortString());
    }

    private void open(Intent i) {
        try {
            startActivity(i);
        } catch (Exception e) {
            Toast.makeText(this, "Could not open that screen on this phone", Toast.LENGTH_LONG).show();
        }
    }

    private void openAppInfo() {
        open(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:" + getPackageName())));
    }

    private void openXiaomiPermissions() {
        try {
            Intent i = new Intent("miui.intent.action.APP_PERM_EDITOR");
            i.setClassName("com.miui.securitycenter",
                    "com.miui.permcenter.permissions.PermissionsEditorActivity");
            i.putExtra("extra_pkgname", getPackageName());
            startActivity(i);
        } catch (Exception e) {
            openAppInfo();
        }
    }

    private void openXiaomiAutostart() {
        try {
            Intent i = new Intent();
            i.setComponent(new ComponentName("com.miui.securitycenter",
                    "com.miui.permcenter.autostart.AutoStartManagementActivity"));
            startActivity(i);
        } catch (Exception e) {
            openAppInfo();
        }
    }
}

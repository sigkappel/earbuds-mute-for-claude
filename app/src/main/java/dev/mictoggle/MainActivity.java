package dev.mictoggle;

import android.app.Activity;
import android.app.NotificationManager;
import android.content.ComponentName;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Shows if notification access is on, and how to use the Claude mute. */
public class MainActivity extends Activity {
    private TextView status;
    private Button accessBtn;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        // Channels from the old version, which blocked the mic for all apps.
        NotificationManager nm = getSystemService(NotificationManager.class);
        nm.deleteNotificationChannel("state");
        nm.deleteNotificationChannel("setup");

        int pad = (int) (16 * getResources().getDisplayMetrics().density);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(pad, pad * 2, pad, pad);

        TextView title = new TextView(this);
        title.setText("Earbuds Mute for Claude");
        title.setTextSize(26);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        root.addView(title);

        status = new TextView(this);
        status.setTextSize(18);
        status.setPadding(0, pad, 0, pad);
        root.addView(status);

        accessBtn = new Button(this);
        accessBtn.setText("Open notification access settings");
        accessBtn.setOnClickListener(v -> startActivity(
                new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)));
        root.addView(accessBtn);

        TextView help = new TextView(this);
        help.setTextSize(16);
        help.setPadding(0, pad, 0, 0);
        help.setText("How to use\n\n"
                + "In a Claude voice call, press the headphone volume down and then up "
                + "(or up and then down) within 1.5 seconds.\n\n"
                + "The app presses Mute or Unmute on Claude's call notification. "
                + "You hear \"Mic off\" or \"Mic on\", and the phone buzzes: two buzzes for muted, one for listening.\n\n"
                + "Outside a Claude call, the volume buttons work as normal.");
        root.addView(help);

        ScrollView sv = new ScrollView(this);
        sv.addView(root);
        sv.setOnApplyWindowInsetsListener((v, insets) -> {
            android.graphics.Insets s = insets.getInsets(android.view.WindowInsets.Type.systemBars());
            v.setPadding(s.left, s.top, s.right, s.bottom);
            return insets;
        });
        setContentView(sv);
    }

    @Override
    protected void onResume() {
        super.onResume();
        boolean on = getSystemService(NotificationManager.class).isNotificationListenerAccessGranted(
                new ComponentName(this, ClaudeListener.class));
        status.setText(on
                ? "Ready: notification access is on."
                : "Not ready: turn on notification access for this app.");
        accessBtn.setEnabled(!on);
    }
}

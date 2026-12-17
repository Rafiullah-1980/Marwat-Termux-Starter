package com.marwat.termuxstarter;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

public class MainActivity extends Activity {

    private static final String TERMUX_PKG = "com.termux";
    private static final String PERM = "com.termux.permission.RUN_COMMAND";
    private static final String BASH = "/data/data/com.termux/files/usr/bin/bash";
    private static final String HOME = "/data/data/com.termux/files/home";
    private static final String PATH_FIX = "export PATH=/data/data/com.termux/files/usr/bin:$PATH; ";

    // The "[r]un.py" trick stops pkill from matching its own shell.
    private static final String STOP_CMD =
            "pkill -f \"[r]un.py\"; pkill -f \"marwat/[s]erver.py\"; pkill -f \"[c]loudflared\"; ";
    private static final String START_CMD =
            "cd \"$HOME/marwat\" || exit 1; " + STOP_CMD + "sleep 1; "
            + "nohup sed -i s/\\x27linux\\x27:/\\x27linux\\x27:case\\x20\\x27android\\x27:/ /data/data/com.termux/files/usr/lib/node_modules/localtunnel/node_modules/openurl/openurl.js 2>/dev/null || true; python run_lt.py >> run.log 2>&1 &";
    private static final String START_VISIBLE_CMD =
            "cd \"$HOME/marwat\" || exit 1; " + STOP_CMD + "sleep 1; python run_lt.py";

    private static final String RESTART_CMD =
            "pkill -f \"[r]un_lt.py\"; pkill -f \"marwat/[s]erver.py\"; pkill -f \"[l]t --port\"; sleep 70; cd \"$HOME/marwat\" || exit 1; nohup python run_lt.py >> run.log 2>&1 &";

    private TextView status;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        int pad = (int) (20 * getResources().getDisplayMetrics().density);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(pad, pad, pad, pad);

        TextView title = new TextView(this);
        title.setText("Marwat General Store\nTermux Starter • ٹرمکس اسٹارٹر");
        title.setTextSize(20);
        title.setTextColor(Color.parseColor("#0f766e"));
        title.setGravity(Gravity.CENTER);
        root.addView(title);

        status = new TextView(this);
        status.setText("Ready • تیار");
        status.setTextSize(16);
        status.setPadding(0, pad, 0, pad);
        status.setGravity(Gravity.CENTER);
        root.addView(status);

        root.addView(button("Start server (background)\nسرور شروع کریں", new View.OnClickListener() {
            public void onClick(View v) { runInTermux(PATH_FIX + START_CMD, true, "Start command sent"); }
        }));
        root.addView(button("Start server (show Termux)\nٹرمکس کھول کر شروع کریں", new View.OnClickListener() {
            public void onClick(View v) { runInTermux(PATH_FIX + START_VISIBLE_CMD, false, "Opening Termux..."); }
        }));
        root.addView(button("Stop server • سرور بند کریں", new View.OnClickListener() {
            public void onClick(View v) { runInTermux(PATH_FIX + STOP_CMD + "true", true, "Stop command sent"); }
        }));
        root.addView(button("Restart server (wait 70s)\nسرور ری اسٹارٹ کریں", new View.OnClickListener() {
            public void onClick(View v) { runInTermux(PATH_FIX + RESTART_CMD, true, "Restarting... wait 1.5 minutes, then press Check"); }
        }));
        root.addView(button("Check server • سرور چیک کریں", new View.OnClickListener() {
            public void onClick(View v) { checkServer(); }
        }));
        root.addView(button("Open Termux • ٹرمکس کھولیں", new View.OnClickListener() {
            public void onClick(View v) { openTermux(); }
        }));

        TextView help = new TextView(this);
        help.setTextSize(13);
        help.setPadding(0, pad, 0, 0);
        help.setText("One-time setup in Termux:\n"
                + "pkg install procps\n"
                + "mkdir -p ~/.termux && echo \"allow-external-apps=true\" >> ~/.termux/termux.properties\n"
                + "Then close and reopen Termux. Run \"python run_lt.py\" once by hand to save your GitHub token. "
                + "Also allow this app's permission \"Run commands in Termux environment\" "
                + "(Settings > Apps > Marwat Termux Starter > Permissions).");

        ScrollView scroll = new ScrollView(this);
        root.addView(help);
        scroll.addView(root);
        setContentView(scroll);
    }

    private Button button(String text, View.OnClickListener l) {
        Button b = new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setOnClickListener(l);
        return b;
    }

    private void runInTermux(String script, boolean background, String okMsg) {
        if (getPackageManager().getLaunchIntentForPackage(TERMUX_PKG) == null) {
            status.setText("Termux is not installed (use the F-Droid or GitHub version).\nٹرمکس انسٹال نہیں");
            return;
        }
        if (Build.VERSION.SDK_INT >= 23 && checkSelfPermission(PERM) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{PERM}, 1);
            status.setText("Allow the permission, then tap again.\nاجازت دیں اور دوبارہ دبائیں");
            return;
        }
        Intent i = new Intent("com.termux.RUN_COMMAND");
        i.setClassName(TERMUX_PKG, "com.termux.app.RunCommandService");
        i.putExtra("com.termux.RUN_COMMAND_PATH", BASH);
        i.putExtra("com.termux.RUN_COMMAND_ARGUMENTS", new String[]{"-c", script});
        i.putExtra("com.termux.RUN_COMMAND_WORKDIR", HOME);
        i.putExtra("com.termux.RUN_COMMAND_BACKGROUND", background);
        if (!background) i.putExtra("com.termux.RUN_COMMAND_SESSION_ACTION", "0");
        try {
            if (Build.VERSION.SDK_INT >= 26) startForegroundService(i); else startService(i);
            status.setText(okMsg + (background ? "\nTap Check in ~40 s." : ""));
        } catch (Exception e) {
            status.setText("Failed: " + e.getMessage()
                    + "\nCheck allow-external-apps=true in termux.properties.");
        }
    }

    private void openTermux() {
        Intent i = getPackageManager().getLaunchIntentForPackage(TERMUX_PKG);
        if (i == null) status.setText("Termux is not installed.");
        else startActivity(i);
    }

    private void checkServer() {
        status.setText("Checking...");
        new Thread(new Runnable() {
            public void run() {
                String result;
                try {
                    HttpURLConnection c = (HttpURLConnection) new URL("http://127.0.0.1:8080/api/health").openConnection();
                    c.setConnectTimeout(3000);
                    c.setReadTimeout(3000);
                    BufferedReader r = new BufferedReader(new InputStreamReader(c.getInputStream()));
                    String body = r.readLine();
                    r.close();
                    result = (body != null && body.contains("ok"))
                            ? "Server ONLINE • سرور آن لائن"
                            : "Unexpected reply";
                } catch (Exception e) {
                    result = "Server OFFLINE • سرور آف لائن";
                }
                final String msg = result;
                runOnUiThread(new Runnable() { public void run() { status.setText(msg); } });
            }
        }).start();
    }
}

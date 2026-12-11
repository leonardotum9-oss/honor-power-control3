package com.honor.powercontrol;

import android.app.Activity;
import android.os.Bundle;
import android.os.BatteryManager;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Color;
import android.view.Gravity;
import android.widget.*;
import android.os.Handler;
import java.io.*;

public class MainActivity extends Activity {
    private TextView status, battery, cpu, gpu, thermal;
    private final Handler handler = new Handler();
    private final String script = "/data/adb/modules/honor_power_control/action.sh";
    private final String monitor = "echo PROFILE:$(cat /data/adb/honor_power_control/current_profile 2>/dev/null); " +
        "echo CPU0:$(cat /sys/devices/system/cpu/cpufreq/policy0/scaling_cur_freq 2>/dev/null):$(cat /sys/devices/system/cpu/cpufreq/policy0/scaling_max_freq 2>/dev/null); " +
        "echo CPU4:$(cat /sys/devices/system/cpu/cpufreq/policy4/scaling_cur_freq 2>/dev/null):$(cat /sys/devices/system/cpu/cpufreq/policy4/scaling_max_freq 2>/dev/null); " +
        "echo GPU:$(cat /sys/class/kgsl/kgsl-3d0/devfreq/cur_freq 2>/dev/null):$(cat /sys/class/kgsl/kgsl-3d0/devfreq/max_freq 2>/dev/null); " +
        "echo THERM:$(for f in /sys/class/thermal/thermal_zone*/temp; do [ -r $f ] && cat $f 2>/dev/null; done | head -8 | tr '\\n' ',')";

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(24, 30, 24, 24);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setBackgroundColor(Color.rgb(13, 16, 23));

        TextView title = new TextView(this);
        title.setText("HONOR POWER CONTROL");
        title.setTextColor(Color.WHITE);
        title.setTextSize(23);
        title.setGravity(Gravity.CENTER);
        root.addView(title, new LinearLayout.LayoutParams(-1, -2));

        TextView subtitle = new TextView(this);
        subtitle.setText("ALI-NX3  •  KernelSU  •  Panel de energía");
        subtitle.setTextColor(Color.LTGRAY);
        subtitle.setTextSize(13);
        subtitle.setGravity(Gravity.CENTER);
        root.addView(subtitle, new LinearLayout.LayoutParams(-1, -2));

        status = card(root);
        battery = card(root);
        cpu = card(root);
        gpu = card(root);
        thermal = card(root);

        addButton(root, "🔋  AHORRO MÁXIMO", "ahorro");
        addButton(root, "⚖️  BALANCEADO", "balanceado");
        addButton(root, "🚀  RENDIMIENTO MÁXIMO", "rendimiento");
        addButton(root, "↩  RESTAURAR VALORES ORIGINALES", "restaurar");

        TextView note = new TextView(this);
        note.setText("Actualización automática cada 3 segundos. Los controles térmicos del sistema permanecen activos.");
        note.setTextColor(Color.GRAY);
        note.setTextSize(11);
        note.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams np = new LinearLayout.LayoutParams(-1, -2);
        np.topMargin = 12;
        root.addView(note, np);

        setContentView(root);
        refresh();
        handler.postDelayed(new Runnable() {
            @Override public void run() { refresh(); handler.postDelayed(this, 3000); }
        }, 3000);
    }

    private TextView card(LinearLayout root) {
        TextView t = new TextView(this);
        t.setTextColor(Color.WHITE);
        t.setTextSize(14);
        t.setPadding(14, 12, 14, 12);
        t.setBackgroundColor(Color.rgb(29, 35, 47));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = 9;
        root.addView(t, lp);
        return t;
    }

    private void addButton(LinearLayout root, String label, String profile) {
        Button button = new Button(this);
        button.setText(label);
        button.setAllCaps(false);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = 8;
        root.addView(button, lp);
        button.setOnClickListener(v -> {
            button.setEnabled(false);
            new Thread(() -> {
                String result = runRoot("sh " + script + " " + profile);
                runOnUiThread(() -> {
                    button.setEnabled(true);
                    status.setText(result.contains("PROFILE_OK") ?
                        "PERFIL ACTIVO: " + profile.toUpperCase() :
                        "No se pudo aplicar el perfil. Comprueba que el módulo esté instalado y activo.\n" + result);
                    refresh();
                });
            }).start();
        });
    }

    private String runRoot(String command) {
        try {
            Process p = Runtime.getRuntime().exec(new String[]{"su", "-c", command + "; echo PROFILE_OK"});
            BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream()));
            StringBuilder out = new StringBuilder();
            String line;
            while ((line = r.readLine()) != null) out.append(line).append('\n');
            p.waitFor();
            return out.toString();
        } catch (Exception e) { return e.toString(); }
    }

    private void refresh() {
        IntentFilter filter = new IntentFilter(Intent.ACTION_BATTERY_CHANGED);
        Intent intent = registerReceiver(null, filter);
        if (intent != null) {
            int level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
            int scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
            int temp = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1);
            battery.setText("BATERÍA\nNivel: " + (level * 100 / Math.max(scale, 1)) +
                "%   •   Temperatura: " + (temp / 10.0) + " °C");
        }
        new Thread(() -> {
            String data = runRoot(monitor);
            String[] lines = data.split("\\n");
            String prof = "No disponible", c0 = "CPU pequeño: no disponible",
                c4 = "CPU grande: no disponible", g = "GPU: no disponible", th = "Sensores térmicos: no disponibles";
            for (String line : lines) {
                if (line.startsWith("PROFILE:")) prof = line.substring(8);
                if (line.startsWith("CPU0:")) c0 = formatCpu("CPU policy0", line.substring(5));
                if (line.startsWith("CPU4:")) c4 = formatCpu("CPU policy4", line.substring(5));
                if (line.startsWith("GPU:")) g = formatGpu(line.substring(4));
                if (line.startsWith("THERM:")) th = "Lecturas térmicas (valores crudos del kernel): " + line.substring(6);
            }
            final String fp = prof, fc0 = c0, fc4 = c4, fg = g, ft = th;
            runOnUiThread(() -> {
                status.setText("PERFIL ACTIVO: " + fp.toUpperCase());
                cpu.setText("CPU\n" + fc0 + "\n" + fc4);
                gpu.setText("GPU\n" + fg);
                thermal.setText(ft);
            });
        }).start();
    }

    private String formatCpu(String name, String value) {
        String[] v = value.split(":");
        if (v.length < 2) return name + ": no disponible";
        return name + ": " + khz(v[0]) + " / límite " + khz(v[1]);
    }
    private String formatGpu(String value) {
        String[] v = value.split(":");
        if (v.length < 2) return "Frecuencia no disponible";
        return "Frecuencia: " + mhz(v[0]) + " / límite " + mhz(v[1]);
    }
    private String khz(String s) {
        try { return String.format("%.0f MHz", Long.parseLong(s.trim()) / 1000.0); }
        catch (Exception e) { return "N/D"; }
    }
    private String mhz(String s) {
        try { return String.format("%.0f MHz", Long.parseLong(s.trim()) / 1000000.0); }
        catch (Exception e) { return "N/D"; }
    }
    @Override protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }
}

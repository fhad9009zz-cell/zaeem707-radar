package com.zaeem707.radar;

import androidx.appcompat.app.AppCompatActivity;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.*;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.content.Intent;
import android.net.Uri;
import android.net.wifi.WifiManager;
import android.text.format.Formatter;
import java.net.*;
import java.util.*;
import java.util.concurrent.*;

public class MainActivity extends AppCompatActivity {
    private LinearLayout listContainer;
    private TextView statusText, infoText;
    private Button scanBtn;
    private ProgressBar progressBar;
    private String myIp = "127.0.0.1";
    private int foundCount = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Color.parseColor("#0B0C10"));

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(32, 48, 32, 48);
        scroll.addView(root);

        TextView title = new TextView(this);
        title.setText("📡 رادار الزعيم 707");
        title.setTextSize(22);
        title.setTextColor(Color.parseColor("#45F3FF"));
        title.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
        root.addView(title);

        infoText = new TextView(this);
        infoText.setTextSize(14);
        infoText.setTextColor(Color.parseColor("#C5C6C7"));
        infoText.setPadding(0, 16, 0, 24);
        infoText.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
        root.addView(infoText);

        scanBtn = new Button(this);
        scanBtn.setText("⚡ بدء فحص الشبكة الشامل");
        scanBtn.setTextSize(16);
        scanBtn.setTextColor(Color.parseColor("#0B0C10"));
        GradientDrawable btnBg = new GradientDrawable();
        btnBg.setColor(Color.parseColor("#45F3FF"));
        btnBg.setCornerRadius(24);
        scanBtn.setBackground(btnBg);
        root.addView(scanBtn);

        progressBar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progressBar.setMax(254);
        progressBar.setVisibility(View.GONE);
        progressBar.setPadding(0, 24, 0, 16);
        root.addView(progressBar);

        statusText = new TextView(this);
        statusText.setTextSize(14);
        statusText.setTextColor(Color.parseColor("#66FCF1"));
        statusText.setPadding(0, 8, 0, 24);
        statusText.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
        root.addView(statusText);

        listContainer = new LinearLayout(this);
        listContainer.setOrientation(LinearLayout.VERTICAL);
        root.addView(listContainer);

        setContentView(scroll);

        updateNetworkInfo();
        scanBtn.setOnClickListener(v -> startScan());
    }

    private void updateNetworkInfo() {
        try {
            WifiManager wm = (WifiManager) getApplicationContext().getSystemService(WIFI_SERVICE);
            if (wm != null && wm.getConnectionInfo() != null) {
                int ip = wm.getConnectionInfo().getIpAddress();
                if (ip != 0) myIp = Formatter.formatIpAddress(ip);
            }
        } catch (Exception ignored) {}
        infoText.setText("📍 جهازي: " + myIp + " | الـ S25 Ultra");
    }

    private void startScan() {
        scanBtn.setEnabled(false);
        progressBar.setVisibility(View.VISIBLE);
        progressBar.setProgress(0);
        listContainer.removeAllViews();
        foundCount = 0;
        statusText.setText("جاري مسح كامل الشبكة...");

        new Thread(() -> {
            String subnet = myIp.contains(".") ? myIp.substring(0, myIp.lastIndexOf(".") + 1) : "192.168.1.";
            ExecutorService pool = Executors.newFixedThreadPool(32);
            Handler h = new Handler(Looper.getMainLooper());

            for (int i = 1; i <= 254; i++) {
                final int host = i;
                final String targetIp = subnet + host;
                pool.execute(() -> {
                    DeviceItem item = probeDevice(targetIp);
                    h.post(() -> {
                        progressBar.setProgress(progressBar.getProgress() + 1);
                        if (item != null) {
                            foundCount++;
                            statusText.setText("تم العثور على " + foundCount + " أجهزة متصلة 📡");
                            addDeviceCard(item);
                        }
                        if (progressBar.getProgress() >= 254) {
                            scanBtn.setEnabled(true);
                            progressBar.setVisibility(View.GONE);
                            statusText.setText("اكتمل الفحص: " + foundCount + " أجهزة في الشبكة ✅");
                        }
                    });
                });
            }
            pool.shutdown();
        }).start();
    }

    private DeviceItem probeDevice(String ip) {
        int[] ports = {80, 443, 53, 62078, 8008, 445, 22, 8080, 9100};
        List<Integer> openPorts = new ArrayList<>();
        long ping = -1;

        for (int p : ports) {
            try {
                long t0 = System.currentTimeMillis();
                Socket s = new Socket();
                s.connect(new InetSocketAddress(ip, p), 180);
                ping = System.currentTimeMillis() - t0;
                openPorts.add(p);
                s.close();
            } catch (Exception ignored) {}
        }

        if (openPorts.isEmpty()) {
            try {
                InetAddress addr = InetAddress.getByName(ip);
                if (addr.isReachable(150)) {
                    ping = 25;
                } else if (ip.equals(myIp)) {
                    ping = 1;
                } else {
                    return null;
                }
            } catch (Exception e) {
                return null;
            }
        }

        String name = "جهاز ذكي متصل 📱";
        String type = "جهاز غير محدد";
        boolean hasWeb = openPorts.contains(80) || openPorts.contains(8080) || openPorts.contains(443);

        if (ip.endsWith(".1") && (openPorts.contains(80) || openPorts.contains(53) || openPorts.contains(443))) {
            name = "راوتر الشبكة (المودم المنزلي) 🌐";
            type = "مودم / Gateway";
        } else if (openPorts.contains(62078) || openPorts.contains(5000)) {
            name = "جهاز Apple (آيفون / آيباد) 🍎";
            type = "أجهزة أبل";
        } else if (openPorts.contains(8008) || openPorts.contains(8009)) {
            name = "شاشة ذكية / كروم كاست 📺";
            type = "Smart TV";
        } else if (openPorts.contains(445) || openPorts.contains(139)) {
            name = "كمبيوتر ويندوز 💻";
            type = "Windows PC";
        } else if (openPorts.contains(22)) {
            name = "خادم لينكس / تيرمكس 🐧";
            type = "Linux Server";
        } else if (openPorts.contains(9100)) {
            name = "طابعة شبكة 🖨️";
            type = "Printer";
        } else if (ip.equals(myIp)) {
            name = "جوالك الحالي (S25 Ultra) 📱";
            type = "هاتفي";
        }

        String pStr = openPorts.isEmpty() ? "لا توجد منافذ مفتوحة" : openPorts.toString();
        return new DeviceItem(ip, name, type, pStr, (int) Math.max(1, ping), hasWeb);
    }

    private void addDeviceCard(DeviceItem item) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(24, 24, 24, 24);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.parseColor("#1F2833"));
        bg.setCornerRadius(18);
        bg.setStroke(2, Color.parseColor("#45F3FF"));
        card.setBackground(bg);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(0, 0, 0, 20);
        card.setLayoutParams(lp);

        TextView dName = new TextView(this);
        dName.setText(item.name);
        dName.setTextColor(Color.parseColor("#66FCF1"));
        dName.setTextSize(16);
        card.addView(dName);

        TextView dDetails = new TextView(this);
        dDetails.setText("📍 " + item.ip + " | ⚡ " + item.ping + " ms\n🚪 المنافذ: " + item.ports);
        dDetails.setTextColor(Color.parseColor("#C5C6C7"));
        dDetails.setTextSize(13);
        dDetails.setPadding(0, 8, 0, 12);
        card.addView(dDetails);

        if (item.hasWeb) {
            Button openBtn = new Button(this);
            openBtn.setText("🌐 دخول لصفحة المودم / الويب");
            openBtn.setTextColor(Color.WHITE);
            openBtn.setTextSize(12);
            GradientDrawable oBg = new GradientDrawable();
            oBg.setColor(Color.parseColor("#0B0C10"));
            oBg.setCornerRadius(14);
            oBg.setStroke(1, Color.parseColor("#66FCF1"));
            openBtn.setBackground(oBg);
            openBtn.setOnClickListener(v -> {
                Intent browserIntent = new Intent(Intent.ACTION_VIEW, Uri.parse("http://" + item.ip));
                startActivity(browserIntent);
            });
            card.addView(openBtn);
        }

        listContainer.addView(card);
    }
}

package com.hinokolabs.podsbridge;

import android.Manifest;
import android.app.Activity;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothManager;
import android.bluetooth.le.ScanCallback;
import android.bluetooth.le.ScanFilter;
import android.bluetooth.le.ScanResult;
import android.bluetooth.le.ScanSettings;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.Collections;
import java.util.Locale;

public class MainActivity extends Activity {
    private static final int REQ_PERMISSIONS = 1001;
    private static final int APPLE_COMPANY_ID = 0x004C;

    private BluetoothManager bluetoothManager;
    private BluetoothAdapter adapter;
    private boolean scanning = false;

    private TextView status;
    private TextView model;
    private TextView left;
    private TextView right;
    private TextView deviceCase;
    private TextView signal;
    private Button scanButton;

    private final ScanCallback scanCallback = new ScanCallback() {
        @Override public void onScanResult(int callbackType, ScanResult result) {
            handleResult(result);
        }

        @Override public void onBatchScanResults(java.util.List<ScanResult> results) {
            for (ScanResult result : results) handleResult(result);
        }

        @Override public void onScanFailed(int errorCode) {
            scanning = false;
            scanButton.setText("AirPodsを探す");
            status.setText("Bluetoothスキャンに失敗しました: " + errorCode);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        bluetoothManager = (BluetoothManager) getSystemService(BLUETOOTH_SERVICE);
        adapter = bluetoothManager == null ? null : bluetoothManager.getAdapter();
        buildUi();
    }

    private void buildUi() {
        int pad = dp(20);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(pad, dp(28), pad, dp(20));
        root.setBackgroundColor(Color.WHITE);

        TextView title = text("PodsBridge", 32, true);
        root.addView(title);

        TextView sub = text("AirPodsをAndroidで、もっと普通に。", 16, false);
        sub.setTextColor(Color.DKGRAY);
        LinearLayout.LayoutParams subLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        subLp.setMargins(0, dp(6), 0, dp(22));
        root.addView(sub, subLp);

        status = text("ケースを開いて、AirPodsを近づけてください。", 16, false);
        status.setPadding(dp(16), dp(18), dp(16), dp(18));
        status.setBackgroundColor(Color.rgb(245,245,245));
        root.addView(status, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        model = text("未検出", 24, true);
        LinearLayout.LayoutParams modelLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        modelLp.setMargins(0, dp(24), 0, dp(12));
        root.addView(model, modelLp);

        left = infoRow("左", "—");
        right = infoRow("右", "—");
        deviceCase = infoRow("ケース", "—");
        signal = infoRow("電波強度", "—");
        root.addView(left);
        root.addView(right);
        root.addView(deviceCase);
        root.addView(signal);

        LinearLayout spacer = new LinearLayout(this);
        root.addView(spacer, new LinearLayout.LayoutParams(1, 0, 1f));

        scanButton = new Button(this);
        scanButton.setText("AirPodsを探す");
        scanButton.setAllCaps(false);
        scanButton.setOnClickListener(v -> {
            if (scanning) stopScan(); else ensurePermissionsAndScan();
        });
        root.addView(scanButton, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(54)));

        Button settings = new Button(this);
        settings.setText("Bluetooth接続設定を開く");
        settings.setAllCaps(false);
        settings.setOnClickListener(v -> startActivity(new Intent(Settings.ACTION_BLUETOOTH_SETTINGS)));
        LinearLayout.LayoutParams settingsLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(54));
        settingsLp.setMargins(0, dp(10), 0, 0);
        root.addView(settings, settingsLp);

        TextView note = text("音声接続・再生はAndroid標準Bluetoothを使用します。PodsBridgeはAirPodsの近接広告から残量などを表示します。", 12, false);
        note.setTextColor(Color.GRAY);
        note.setGravity(Gravity.CENTER_HORIZONTAL);
        LinearLayout.LayoutParams noteLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        noteLp.setMargins(0, dp(14), 0, 0);
        root.addView(note, noteLp);

        setContentView(root);
    }

    private TextView infoRow(String label, String value) {
        TextView v = text(label + "    " + value, 18, false);
        v.setPadding(dp(4), dp(11), dp(4), dp(11));
        return v;
    }

    private TextView text(String value, int sp, boolean bold) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(sp);
        t.setTextColor(Color.BLACK);
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return t;
    }

    private void ensurePermissionsAndScan() {
        if (Build.VERSION.SDK_INT >= 31) {
            if (checkSelfPermission(Manifest.permission.BLUETOOTH_SCAN) != PackageManager.PERMISSION_GRANTED ||
                checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT}, REQ_PERMISSIONS);
                return;
            }
        } else if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, REQ_PERMISSIONS);
            return;
        }
        startScan();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode != REQ_PERMISSIONS) return;
        boolean ok = grantResults.length > 0;
        for (int r : grantResults) ok &= r == PackageManager.PERMISSION_GRANTED;
        if (ok) startScan(); else status.setText("Bluetooth権限が必要です。設定から許可してください。");
    }

    private void startScan() {
        if (adapter == null) {
            status.setText("この端末ではBluetoothを利用できません。");
            return;
        }
        if (!adapter.isEnabled()) {
            status.setText("Bluetoothがオフです。Bluetooth設定からオンにしてください。");
            return;
        }
        if (adapter.getBluetoothLeScanner() == null) {
            status.setText("BLEスキャナーを利用できません。");
            return;
        }

        ScanFilter filter = new ScanFilter.Builder()
                .setManufacturerData(APPLE_COMPANY_ID, new byte[]{0x07}, new byte[]{(byte)0xFF})
                .build();
        ScanSettings settings = new ScanSettings.Builder()
                .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
                .setReportDelay(0)
                .build();
        adapter.getBluetoothLeScanner().startScan(Collections.singletonList(filter), settings, scanCallback);
        scanning = true;
        scanButton.setText("スキャンを停止");
        status.setText("AirPodsを検索中… ケースを開いたまま近づけてください。");
    }

    private void stopScan() {
        if (adapter != null && adapter.getBluetoothLeScanner() != null) {
            adapter.getBluetoothLeScanner().stopScan(scanCallback);
        }
        scanning = false;
        scanButton.setText("AirPodsを探す");
        status.setText("スキャンを停止しました。");
    }

    private void handleResult(ScanResult result) {
        if (result.getScanRecord() == null) return;
        byte[] data = result.getScanRecord().getManufacturerSpecificData(APPLE_COMPANY_ID);
        AirPodsData parsed = parse(data, result.getRssi());
        if (parsed == null) return;

        runOnUiThread(() -> {
            status.setText("AirPodsを検出しました");
            model.setText(parsed.modelName);
            left.setText("左    " + batteryText(parsed.leftBattery, parsed.leftCharging));
            right.setText("右    " + batteryText(parsed.rightBattery, parsed.rightCharging));
            deviceCase.setText("ケース    " + batteryText(parsed.caseBattery, parsed.caseCharging));
            signal.setText("電波強度    " + parsed.rssi + " dBm");
        });
    }

    private String batteryText(Integer value, boolean charging) {
        if (value == null) return "—";
        return value + "%" + (charging ? "  充電中" : "");
    }

    private static AirPodsData parse(byte[] data, int rssi) {
        if (data == null || data.length < 9) return null;
        if (u8(data[0]) != 0x07 || u8(data[2]) != 0x01) return null;

        int modelId = (u8(data[4]) << 8) | u8(data[3]);
        int status = u8(data[5]);
        boolean flipped = (status & 0x40) != 0;

        int leftNibble = (u8(data[6]) >> 4) & 0x0F;
        int rightNibble = u8(data[6]) & 0x0F;
        int chargingNibble = (u8(data[7]) >> 4) & 0x0F;
        boolean leftCharging = (chargingNibble & 0x02) != 0;
        boolean rightCharging = (chargingNibble & 0x01) != 0;
        boolean caseCharging = (chargingNibble & 0x04) != 0;
        int caseNibble = u8(data[7]) & 0x0F;

        if (flipped && modelId != 0x200A && modelId != 0x201F) {
            int t = leftNibble; leftNibble = rightNibble; rightNibble = t;
            boolean c = leftCharging; leftCharging = rightCharging; rightCharging = c;
        }

        boolean isMax = modelId == 0x200A || modelId == 0x201F;
        return new AirPodsData(
                modelName(modelId),
                decodeBattery(leftNibble),
                isMax ? null : decodeBattery(rightNibble),
                isMax ? null : decodeBattery(caseNibble),
                leftCharging,
                rightCharging,
                caseCharging,
                rssi
        );
    }

    private static int u8(byte b) { return b & 0xFF; }

    private static Integer decodeBattery(int nibble) {
        if (nibble >= 0 && nibble <= 10) return nibble * 10;
        if (nibble >= 11 && nibble <= 14) return 100;
        return null;
    }

    private static String modelName(int id) {
        switch (id) {
            case 0x2002: return "AirPods (1st gen)";
            case 0x200F: return "AirPods (2nd gen)";
            case 0x2013: return "AirPods (3rd gen)";
            case 0x2019: return "AirPods (4th gen)";
            case 0x201B: return "AirPods 4 (ANC)";
            case 0x200E: return "AirPods Pro";
            case 0x2014: return "AirPods Pro 2 (Lightning)";
            case 0x2024: return "AirPods Pro 2 (USB-C)";
            case 0x200A: return "AirPods Max";
            case 0x201F: return "AirPods Max (USB-C)";
            case 0x200B: return "Powerbeats Pro";
            case 0x2010: return "Beats Flex";
            case 0x2011: return "Beats Studio Buds";
            case 0x2006: return "Beats Solo 3";
            case 0x2009: return "Beats Studio 3";
            case 0x200C: return "Beats Solo Pro";
            default: return String.format(Locale.US, "AirPods / Beats (0x%04X)", id);
        }
    }

    private static class AirPodsData {
        final String modelName;
        final Integer leftBattery;
        final Integer rightBattery;
        final Integer caseBattery;
        final boolean leftCharging;
        final boolean rightCharging;
        final boolean caseCharging;
        final int rssi;

        AirPodsData(String modelName, Integer leftBattery, Integer rightBattery, Integer caseBattery,
                    boolean leftCharging, boolean rightCharging, boolean caseCharging, int rssi) {
            this.modelName = modelName;
            this.leftBattery = leftBattery;
            this.rightBattery = rightBattery;
            this.caseBattery = caseBattery;
            this.leftCharging = leftCharging;
            this.rightCharging = rightCharging;
            this.caseCharging = caseCharging;
            this.rssi = rssi;
        }
    }

    @Override
    protected void onDestroy() {
        if (scanning) stopScan();
        super.onDestroy();
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}

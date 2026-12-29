package com.yg.powertile;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import rikka.shizuku.Shizuku;

public class MainActivity extends Activity {
    private TextView status;

    private final Shizuku.OnRequestPermissionResultListener permissionListener =
            new Shizuku.OnRequestPermissionResultListener() {
                @Override
                public void onRequestPermissionResult(int requestCode, int grantResult) {
                    updateStatus();
                }
            };

    @Override
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        Shizuku.addRequestPermissionResultListener(permissionListener);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(24), dp(32), dp(24), dp(24));

        TextView title = new TextView(this);
        title.setText("电源磁贴");
        title.setTextSize(26);
        root.addView(title);

        status = new TextView(this);
        status.setTextSize(16);
        status.setPadding(0, dp(10), 0, dp(10));
        root.addView(status);

        Button authorize = new Button(this);
        authorize.setText("授权 Shizuku");
        authorize.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                requestPermission();
            }
        });
        root.addView(authorize);

        Button refresh = new Button(this);
        refresh.setText("刷新状态");
        refresh.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                updateStatus();
            }
        });
        root.addView(refresh);

        Button openMenu = new Button(this);
        openMenu.setText("打开电源菜单");
        openMenu.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, PowerMenuActivity.class));
            }
        });
        root.addView(openMenu);

        TextView help = new TextView(this);
        help.setTextSize(14);
        help.setPadding(0, dp(14), 0, 0);
        help.setText("使用步骤：\n\n"
                + "1. 安装并启动 Shizuku（ADB 或 root）。用 ADB 启动时，手机重启后通常需要重新启动 Shizuku。\n"
                + "2. 点「授权 Shizuku」，按提示允许。\n"
                + "3. 下拉控制中心，进入编辑快捷开关，把「电源」磁贴拖到顶部区域。\n"
                + "4. 点磁贴打开菜单，再选择重启或关机。\n\n"
                + "兼容性：需要 Android 8.0 及以上。部分厂商系统会限制磁贴打开界面或电源命令；"
                + "若点磁贴没有反应，请在系统设置中允许本应用后台弹出界面，并查看 README 中的兼容性说明。");
        root.addView(help);

        ScrollView scrollView = new ScrollView(this);
        scrollView.addView(root);
        setContentView(scrollView);
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateStatus();
    }

    @Override
    protected void onDestroy() {
        Shizuku.removeRequestPermissionResultListener(permissionListener);
        super.onDestroy();
    }

    private void updateStatus() {
        String text;
        try {
            if (!Shizuku.pingBinder()) {
                text = "Shizuku 未运行，请先启动 Shizuku";
            } else if (Shizuku.checkSelfPermission() != 0) {
                text = "Shizuku 未授权，点下面的按钮授权";
            } else {
                String backend = ShellRunner.backendLabel();
                text = "Shizuku 已授权 ✓" + (backend.isEmpty() ? "" : "（" + backend + "）");
            }
        } catch (Throwable t) {
            text = "Shizuku 状态异常：" + t;
        }
        status.setText(text);
    }

    private void requestPermission() {
        try {
            if (!Shizuku.pingBinder()) {
                Toast.makeText(this, "Shizuku 未运行，请先启动 Shizuku",
                        Toast.LENGTH_LONG).show();
                return;
            }
            if (Shizuku.checkSelfPermission() != 0) {
                Shizuku.requestPermission(0);
            } else {
                updateStatus();
                Toast.makeText(this, "已获得 Shizuku 授权", Toast.LENGTH_SHORT).show();
            }
        } catch (Throwable t) {
            Toast.makeText(this, "请求失败：" + t, Toast.LENGTH_LONG).show();
        }
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}

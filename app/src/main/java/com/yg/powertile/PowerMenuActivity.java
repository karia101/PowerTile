package com.yg.powertile;

import android.app.Activity;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

public class PowerMenuActivity extends Activity {
    private Button rebootButton;
    private Button shutdownButton;

    @Override
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        if (Build.VERSION.SDK_INT >= 27) {
            setShowWhenLocked(true);
            setTurnScreenOn(true);
        }

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(24), dp(32), dp(24), dp(24));

        TextView title = new TextView(this);
        title.setText("电源");
        title.setTextSize(24);
        root.addView(title);

        rebootButton = new Button(this);
        rebootButton.setText("重启");
        rebootButton.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                doAction("svc power reboot");
            }
        });
        root.addView(rebootButton);

        shutdownButton = new Button(this);
        shutdownButton.setText("关机");
        shutdownButton.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                doAction("svc power shutdown");
            }
        });
        root.addView(shutdownButton);

        Button cancel = new Button(this);
        cancel.setText("取消");
        cancel.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                finish();
            }
        });
        root.addView(cancel);

        setContentView(root);
    }

    private void doAction(final String command) {
        if (!ShellRunner.isReady()) {
            Toast.makeText(this, "Shizuku 尚未授权，请先打开「电源磁贴」授权",
                    Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        rebootButton.setEnabled(false);
        shutdownButton.setEnabled(false);
        Toast.makeText(this, "正在执行…", Toast.LENGTH_SHORT).show();

        new Thread(new Runnable() {
            @Override
            public void run() {
                Throwable failure = null;
                try {
                    ShellRunner.run(command);
                } catch (Throwable t) {
                    failure = t;
                }

                final Throwable result = failure;
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (isFinishing() || isDestroyed()) {
                            return;
                        }
                        if (result == null) {
                            finish();
                            return;
                        }
                        rebootButton.setEnabled(true);
                        shutdownButton.setEnabled(true);
                        Toast.makeText(PowerMenuActivity.this,
                                "执行失败：" + result.getMessage(),
                                Toast.LENGTH_LONG).show();
                    }
                });
            }
        }, "power-action").start();
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}

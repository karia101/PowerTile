package com.yg.powertile;

import android.content.pm.PackageManager;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;

import rikka.shizuku.Shizuku;

/** Runs shell commands with the identity of the Shizuku server (shell or root). */
public final class ShellRunner {
    private ShellRunner() {
    }

    public static boolean isReady() {
        try {
            return Shizuku.pingBinder()
                    && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED;
        } catch (Throwable t) {
            return false;
        }
    }

    public static String backendLabel() {
        try {
            if (!isReady()) {
                return "";
            }
            return Shizuku.getUid() == 0 ? "root" : "shell";
        } catch (Throwable t) {
            return "";
        }
    }

    /**
     * Executes a command and waits for it to finish. A non-zero exit status is
     * reported as an exception so that the caller can tell the user instead of
     * closing the menu silently.
     *
     * Shizuku 13.1.5 keeps newProcess private. It is the supported transport
     * used by this small app; reflection is confined to this one method.
     */
    public static void run(String command) throws Exception {
        Method newProcess;
        try {
            newProcess = Shizuku.class.getDeclaredMethod(
                    "newProcess", String[].class, String[].class, String.class);
            newProcess.setAccessible(true);
        } catch (NoSuchMethodException e) {
            throw new IllegalStateException("当前 Shizuku 版本不支持执行命令", e);
        }

        Object raw;
        try {
            raw = newProcess.invoke(null,
                    new String[]{"/system/bin/sh", "-c", command}, null, null);
        } catch (InvocationTargetException e) {
            Throwable cause = e.getCause();
            if (cause instanceof Exception) {
                throw (Exception) cause;
            }
            if (cause instanceof Error) {
                throw (Error) cause;
            }
            throw e;
        }

        if (!(raw instanceof Process)) {
            throw new IllegalStateException("Shizuku 未返回命令进程");
        }

        Process process = (Process) raw;
        ByteArrayOutputStream stdout = new ByteArrayOutputStream();
        ByteArrayOutputStream stderr = new ByteArrayOutputStream();
        Thread stdoutReader = drain(process.getInputStream(), stdout);
        Thread stderrReader = drain(process.getErrorStream(), stderr);

        int exitCode = process.waitFor();
        stdoutReader.join(1000);
        stderrReader.join(1000);

        if (exitCode != 0) {
            String detail = text(stderr).trim();
            if (detail.isEmpty()) {
                detail = text(stdout).trim();
            }
            if (detail.length() > 300) {
                detail = detail.substring(0, 300) + "…";
            }
            throw new IllegalStateException("命令执行失败（退出码 " + exitCode + "）"
                    + (detail.isEmpty() ? "" : "：" + detail));
        }
    }

    private static Thread drain(final InputStream input, final ByteArrayOutputStream output) {
        Thread thread = new Thread(new Runnable() {
            @Override
            public void run() {
                byte[] buffer = new byte[2048];
                try (InputStream in = input) {
                    int count;
                    while ((count = in.read(buffer)) != -1) {
                        output.write(buffer, 0, count);
                    }
                } catch (Throwable ignored) {
                    // The process may disappear while the device is powering off.
                }
            }
        }, "shizuku-output");
        thread.setDaemon(true);
        thread.start();
        return thread;
    }

    private static String text(ByteArrayOutputStream output) {
        try {
            return output.toString("UTF-8");
        } catch (Throwable t) {
            return "";
        }
    }
}

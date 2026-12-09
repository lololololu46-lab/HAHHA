package com.bloodstrike.profiles;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.concurrent.TimeUnit;

/**
 * Root command executor shared by every component.
 *
 * Guarantees:
 *  - commands run through KernelSU/su with a timeout
 *  - stdout and stderr are captured separately (stderr drained on a daemon
 *    thread so a full pipe can never deadlock the read)
 *  - exit codes are captured and reported
 *  - operations are serialized so two components can never interleave
 *    display commands
 *  - failures are never reported as success
 *
 * Commands come only from inside the app; no external input is ever passed
 * to the shell.
 */
public class RootManager {

    public interface RootCallback {
        void onResult(boolean success, String output, String error, int exitCode);
    }

    public static class Result {

        public final boolean success;
        public final String output;
        public final String error;
        public final int exitCode;

        Result(boolean success, String output, String error, int exitCode) {
            this.success = success;
            this.output = output == null ? "" : output;
            this.error = error == null ? "" : error;
            this.exitCode = exitCode;
        }
    }

    private static final long TIMEOUT_SECONDS = 8;

    private static final RootManager INSTANCE = new RootManager();

    public static RootManager get() {
        return INSTANCE;
    }

    private final Object lock = new Object();

    public boolean isRootAvailable() {
        Result r = exec("id");
        return r.success && r.output.contains("uid=0");
    }

    public void execAsync(final String command, final RootCallback callback) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                Result r = exec(command);
                callback.onResult(r.success, r.output, r.error, r.exitCode);
            }
        }, "RootCmd").start();
    }

    public Result exec(String command) {
        synchronized (lock) {
            try {
                Process process = new ProcessBuilder("su", "-c", command).start();

                final StringBuilder err = new StringBuilder();
                Thread errDrain = new Thread(new Runnable() {
                    @Override
                    public void run() {
                        try {
                            BufferedReader reader = new BufferedReader(
                                    new InputStreamReader(process.getErrorStream()));
                            String line;
                            while ((line = reader.readLine()) != null) {
                                err.append(line).append('\n');
                            }
                            reader.close();
                        } catch (Exception ignored) {
                        }
                    }
                }, "RootErr");
                errDrain.setDaemon(true);
                errDrain.start();

                StringBuilder out = new StringBuilder();
                BufferedReader outReader = new BufferedReader(
                        new InputStreamReader(process.getInputStream()));
                String line;
                while ((line = outReader.readLine()) != null) {
                    out.append(line).append('\n');
                }
                outReader.close();

                boolean finished = process.waitFor(TIMEOUT_SECONDS, TimeUnit.SECONDS);
                if (!finished) {
                    process.destroyForcibly();
                    return new Result(false, out.toString(),
                            "command timed out after " + TIMEOUT_SECONDS + "s", -1);
                }
                errDrain.join(1000);
                int code = process.exitValue();
                return new Result(code == 0, out.toString(), err.toString(), code);
            } catch (Exception e) {
                return new Result(false, "", String.valueOf(e), -1);
            }
        }
    }
}

package com.goowei.budsclassicwidget;

/** Used on the Samsung process main thread. Only a device event may confirm a write. */
final class ModeQueue {
    static final long GAP_MS = 1650;
    // On a cold SPP link the first noise report can lag the command by 7+ seconds.
    static final long TIMEOUT_MS = 9500;
    static final long WATCHDOG_MS = TIMEOUT_MS + GAP_MS + 1800;
    static final long REFRESH_MS = 25 * 60_000L;
    static final long MAX_AGE_MS = 35 * 60_000L;
    private long nextAllowed;
    private long deadline;
    private int target = -1;
    private boolean sent;
    private boolean uncertain;
    private int confirmed = -1;

    static boolean valid(int mode) { return mode >= 0 && mode <= 3; }

    static int tileTarget(int current, boolean ambient) {
        return current == 1 ? (ambient ? 2 : 0) : 1;
    }

    static boolean fresh(int boot, int currentBoot, long elapsed, long now) {
        return currentBoot >= 0 && boot == currentBoot && elapsed >= 0
                && now >= elapsed && now - elapsed < MAX_AGE_MS;
    }

    void observe(int value, boolean fromDevice) {
        if (!valid(value)) return;
        if (fromDevice) {
            uncertain = sent && value != target;
            confirmed = value;
            if (sent && value == target) clearRequest();
        } else if (!uncertain && target == -1 && confirmed < 0) {
            // Seed the initial value once. Later app-side writes are speculative.
            confirmed = value;
        }
    }

    void request(int mode, long now) {
        if (!valid(mode) || target == mode) return;
        target = mode;
        sent = false;
        deadline = Math.max(now, nextAllowed) + TIMEOUT_MS;
    }

    boolean pending() { return target >= 0; }
    int mode() { return confirmed; }
    boolean expired(long now) { return pending() && now >= deadline; }
    long delay(long now) { return Math.max(0, (sent ? deadline : nextAllowed) - now); }

    int take(long now) {
        if (!pending() || sent || expired(now) || now < nextAllowed) return -1;
        sent = true;
        uncertain = true;
        nextAllowed = now + GAP_MS;
        return target;
    }

    void clearRequest() {
        target = -1;
        sent = false;
        // Keep ignoring the plugin's speculative w0 after an unconfirmed write.
    }

    void disconnect() {
        clearRequest();
        confirmed = -1;
        uncertain = false;
    }
}

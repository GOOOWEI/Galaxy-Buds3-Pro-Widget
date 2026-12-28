package com.goowei.budsclassicwidget;

/** One alert per discharge cycle and component. Unknown readings never reset a warning. */
final class BatteryPolicy {
    static final int THRESHOLD = 20;
    static final int RESET = 30;

    static int alerts(int previous, int[] levels, boolean[] charging) {
        int mask = previous;
        for (int i = 0; i < levels.length; i++) {
            int value = levels[i];
            if (value < 0 || value > 100) continue;
            if (value >= RESET) mask &= ~(1 << i);
            else if (value <= THRESHOLD && !charging[i]) mask |= 1 << i;
        }
        return mask;
    }

    static String summary(int[] levels, int mask) {
        String[] parts = {"左", "右", "盒"};
        StringBuilder line = new StringBuilder();
        for (int i = 0; i < levels.length; i++) {
            if ((mask & (1 << i)) == 0 || levels[i] < 0 || levels[i] > 100) continue;
            if (line.length() > 0) line.append(" · ");
            line.append(parts[i]).append(' ').append(levels[i]).append('%');
        }
        return line.toString();
    }
}

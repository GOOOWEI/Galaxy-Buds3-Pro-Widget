package com.goowei.budsclassicwidget;

public final class ModeQueueTest {
    private static int checks;
    private static void check(boolean ok) {
        if (!ok) throw new AssertionError("Check " + (checks + 1));
        checks++;
    }

    public static void main(String[] args) {
        ModeQueue q = new ModeQueue();
        q.observe(0, true);
        q.observe(2, false);
        check(q.mode() == 0);
        q.request(1, 100);
        check(q.take(100) == 1);
        q.observe(1, false);
        check(q.pending() && q.mode() == 0);
        q.request(2, 150);
        q.request(3, 300);
        q.observe(1, true);
        check(q.pending() && q.mode() == 1);
        check(q.take(1749) == -1);
        check(q.take(1750) == 3);
        q.observe(3, true);
        check(!q.pending() && q.mode() == 3);
        q.request(0, 4000);
        check(q.take(4000) == 0);
        check(!q.expired(11500));
        check(!q.expired(4000 + ModeQueue.TIMEOUT_MS - 1) && q.expired(4000 + ModeQueue.TIMEOUT_MS));
        q.clearRequest();
        q.observe(0, false);
        check(q.mode() == 3 && !q.pending());
        q.observe(0, true);
        check(q.mode() == 0);
        q.request(1, 8000);
        q.disconnect();
        check(q.take(8001) == -1 && q.mode() == -1 && !q.pending());
        q.request(4, 8002);
        check(!q.pending());
        check(ModeQueue.fresh(1,1,500,600));
        check(!ModeQueue.fresh(1,2,500,600));
        check(!ModeQueue.fresh(1,1,500,400));
        check(!ModeQueue.fresh(1,1,500,500 + ModeQueue.MAX_AGE_MS));
        check(!ModeQueue.fresh(-1,-1,0,200));
        q.observe(2, false);
        check(q.mode() == 2);
        q.request(1, 9000);
        check(q.take(9000) == 1);
        q.request(1, 9010);
        check(q.take(9010) == -1 && q.pending());
        q.observe(3, true);
        check(q.pending() && q.mode() == 3);
        q.observe(1, false);
        check(q.pending() && q.mode() == 3);
        q.observe(1, true);
        check(!q.pending() && q.mode() == 1);
        q.request(0, 9100);
        check(q.delay(9100) == 1550);
        q.disconnect();
        check(q.take(10650) == -1 && q.mode() == -1);
        q.observe(3, true);
        check(q.mode() == 3);
        q.request(2, 12000);
        check(q.expired(22000) && q.take(22000) == -1);
        check(ModeQueue.tileTarget(1, true) == 2);
        check(ModeQueue.tileTarget(1, false) == 0);
        check(ModeQueue.tileTarget(2, true) == 1);
        check(ModeQueue.tileTarget(3, false) == 1);
        check(ModeQueue.WATCHDOG_MS > ModeQueue.GAP_MS + ModeQueue.TIMEOUT_MS);
        check(ModeQueue.REFRESH_MS < ModeQueue.MAX_AGE_MS);
        for (boolean fresh : new boolean[]{true, false}) {
            for (boolean sameBoot : new boolean[]{true, false}) {
                check(LinkState.resolve(true,false,"offline",fresh,sameBoot) == LinkState.OFFLINE);
            }
        }
        check("未连接".equals(LinkState.OFFLINE.label));
        check(LinkState.resolve(true,true,"device",false,true) == LinkState.WAITING);
        check(LinkState.resolve(true,true,"device",true,false) == LinkState.WAITING);
        check(LinkState.resolve(true,true,"device",true,true) == LinkState.LIVE);
        check(LinkState.resolve(true,false,"unreachable",true,true) == LinkState.RETRY);
        check(LinkState.resolve(true,false,"connecting",true,true) == LinkState.CONNECTING);
        check(LinkState.resolve(false,false,"",true,true) == LinkState.WAITING);
        check(LinkState.resolve(true,false,"invalid",true,true) == LinkState.INVALID);
        check(LinkState.resolve(true,false,"unsupported",true,true) == LinkState.UNSUPPORTED);
        boolean[] unplugged = {false, false, false};
        check(BatteryPolicy.alerts(0, new int[]{20,21,8}, unplugged) == 5);
        check(BatteryPolicy.alerts(5, new int[]{23,22,29}, unplugged) == 5);
        check(BatteryPolicy.alerts(5, new int[]{30,50,30}, unplugged) == 0);
        check(BatteryPolicy.alerts(5, new int[]{-1,101,-1}, unplugged) == 5);
        check(BatteryPolicy.alerts(0, new int[]{15,11,7}, new boolean[]{true,false,true}) == 2);
        check(BatteryPolicy.alerts(0, new int[]{99,77,-1}, unplugged) == 0);
        check("左 5% · 盒 8%".equals(BatteryPolicy.summary(new int[]{5,-1,8}, 7)));
        check("右 0%".equals(BatteryPolicy.summary(new int[]{-1,0,35}, 2)));
        System.out.println("PASS " + checks + " checks");
    }
}

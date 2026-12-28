package com.goowei.budsclassicwidget;

enum LinkState {
    LIVE(null), OFFLINE("未连接"), CONNECTING("正在连接…"), WAITING("正在同步…"),
    RETRY("点此重连"), UNSUPPORTED("插件版本未适配"), INVALID("插件数据异常");

    final String label;
    LinkState(String label) { this.label = label; }

    static LinkState resolve(boolean known, boolean connected, String source, boolean fresh,
                             boolean sameBoot) {
        if (!known) return WAITING;
        if ("unsupported".equals(source)) return UNSUPPORTED;
        if ("invalid".equals(source)) return INVALID;
        // Never turn a confirmed disconnect into a generic age warning.
        if (!connected && "offline".equals(source)) return OFFLINE;
        if (!sameBoot) return WAITING;
        if ("unreachable".equals(source) || "no_svc".equals(source)) return RETRY;
        if (!fresh) return WAITING;
        if ("connecting".equals(source)) return CONNECTING;
        return connected ? LIVE : OFFLINE;
    }
}

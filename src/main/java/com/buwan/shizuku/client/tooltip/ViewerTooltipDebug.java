package com.buwan.shizuku.client.tooltip;

/** 临时调试：只在状态变化时打印一行，定位 EMI tooltip 的走线。 */
public final class ViewerTooltipDebug {
    private static String last;

    private ViewerTooltipDebug() {}

    public static void log(String signature) {
        if (!signature.equals(last)) {
            last = signature;
            System.out.println("[shizuku-viewer] " + signature);
        }
    }

    public static void reset() {
        last = null;
    }
}

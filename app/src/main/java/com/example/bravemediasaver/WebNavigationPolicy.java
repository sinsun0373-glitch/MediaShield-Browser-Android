package com.example.bravemediasaver;

/** Only top-level scripted replacements are subject to the navigation lock. */
public final class WebNavigationPolicy {
    private WebNavigationPolicy() {}
    public static boolean block(String current, String target, boolean mainFrame,
            boolean gesture, boolean redirect, boolean lock, boolean popupBlock,
            boolean compatibility, long elapsedMs) {
        if (!mainFrame || gesture || redirect || elapsedMs < 0 || current == null
                || current.equals(target)) return false;
        String from = CompatibilityPolicy.host(current), to = CompatibilityPolicy.host(target);
        if (from.isEmpty() || to.isEmpty()) return false;
        if (lock && elapsedMs > 1200) return true;
        return popupBlock && !compatibility && elapsedMs > 2500 && !from.equals(to);
    }
}

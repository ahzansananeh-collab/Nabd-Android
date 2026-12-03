package com.quick.applock;

import android.accessibilityservice.AccessibilityService;
import android.content.Intent;
import android.view.accessibility.AccessibilityEvent;
import java.util.Set;

/**
 * Watches foreground app changes. The lock screen owns the foreground while
 * authentication is pending; a package is considered unlocked only for the
 * current foreground visit.
 */
public class LockService extends AccessibilityService {
    static volatile String unlockedPackage = "";
    static volatile boolean lockVisible = false;
    private String foregroundPackage = "";

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        if (event == null || event.getEventType() != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return;
        CharSequence name = event.getPackageName();
        if (name == null) return;

        String pkg = name.toString();
        if (pkg.isEmpty()) return;

        // Ignore our own lock UI. Do not change foregroundPackage here.
        if (pkg.equals(getPackageName())) return;

        // Leaving an app ends its one-visit unlock session.
        if (!foregroundPackage.isEmpty() && !pkg.equals(foregroundPackage)) {
            if (foregroundPackage.equals(unlockedPackage)) unlockedPackage = "";
        }
        foregroundPackage = pkg;

        if (pkg.equals(unlockedPackage)) return;

        Set<String> protectedPackages = AppPrefs.getLockedPackages(this);
        if (!protectedPackages.contains(pkg) || lockVisible) return;

        // Set this before launching to prevent duplicate launches from the
        // multiple window-state events Android can emit for one app launch.
        lockVisible = true;
        Intent intent = new Intent(this, LockActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS);
        intent.putExtra(LockActivity.EXTRA_PACKAGE, pkg);
        try {
            startActivity(intent);
        } catch (RuntimeException e) {
            lockVisible = false;
        }
    }

    @Override
    public void onInterrupt() {
        lockVisible = false;
    }
}

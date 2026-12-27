package org.bot.jhclicker;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.graphics.Path;
import android.view.accessibility.AccessibilityEvent;

public class AutoClickService extends AccessibilityService {
    public static AutoClickService instance;

    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        instance = this;
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
    }

    @Override
    public void onInterrupt() {
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        instance = null;
    }

    public static void performClick(float x, float y, int durationMs) {
        if (instance == null) return;
        Path path = new Path();
        path.moveTo(x, y);
        GestureDescription.StrokeDescription stroke =
                new GestureDescription.StrokeDescription(path, 0, Math.max(durationMs, 10));
        GestureDescription.Builder builder = new GestureDescription.Builder();
        builder.addStroke(stroke);
        instance.dispatchGesture(builder.build(), null, null);
    }

    public static void performSwipe(float x1, float y1, float x2, float y2, int durationMs) {
        if (instance == null) return;
        Path path = new Path();
        path.moveTo(x1, y1);
        path.lineTo(x2, y2);
        GestureDescription.StrokeDescription stroke =
                new GestureDescription.StrokeDescription(path, 0, Math.max(durationMs, 50));
        GestureDescription.Builder builder = new GestureDescription.Builder();
        builder.addStroke(stroke);
        instance.dispatchGesture(builder.build(), null, null);
    }
}

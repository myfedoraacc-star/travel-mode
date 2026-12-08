package com.myfedoraacc.travelmode;

import android.accessibilityservice.AccessibilityButtonController;
import android.accessibilityservice.AccessibilityService;
import android.content.Intent;
import android.util.Log;
import android.view.accessibility.AccessibilityEvent;

/**
 * Its only job: when the accessibility button is pressed, open Travel Mode.
 * It does not read the screen (canRetrieveWindowContent = false).
 */
public class TravelAccessibilityService extends AccessibilityService {

    private AccessibilityButtonController.AccessibilityButtonCallback callback;

    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        AccessibilityButtonController controller = getAccessibilityButtonController();
        callback = new AccessibilityButtonController.AccessibilityButtonCallback() {
            @Override
            public void onClicked(AccessibilityButtonController c) {
                openTravelMode();
            }
        };
        controller.registerAccessibilityButtonCallback(callback);
    }

    private void openTravelMode() {
        try {
            Intent i = new Intent(this, TravelActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
            startActivity(i);
        } catch (Exception e) {
            Log.e("TravelA11y", "Could not open Travel Mode", e);
        }
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        // Not used.
    }

    @Override
    public void onInterrupt() {
        // Not used.
    }

    @Override
    public boolean onUnbind(Intent intent) {
        if (callback != null) {
            getAccessibilityButtonController().unregisterAccessibilityButtonCallback(callback);
            callback = null;
        }
        return super.onUnbind(intent);
    }
}

package com.cscodetech.freshfastfooddeliveryboy.utils;

import android.app.Activity;
import android.content.Context;
import android.content.ContextWrapper;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.fragment.app.Fragment;

import com.cscodetech.freshfastfooddeliveryboy.R;
import com.google.android.material.snackbar.Snackbar;

/**
 * Short user feedback via Snackbar (fallback Toast if no root view).
 */
public final class AppFeedback {

    private AppFeedback() {
    }

    public static void show(@Nullable Fragment fragment, @StringRes int messageRes) {
        if (fragment == null || !fragment.isAdded()) {
            return;
        }
        show(fragment.getView(), fragment.requireContext().getString(messageRes), false);
    }

    public static void show(@Nullable Fragment fragment, @Nullable CharSequence message) {
        if (fragment == null || !fragment.isAdded()) {
            return;
        }
        show(fragment.getView(), message, false);
    }

    public static void showLong(@Nullable Fragment fragment, @Nullable CharSequence message) {
        if (fragment == null || !fragment.isAdded()) {
            return;
        }
        show(fragment.getView(), message, true);
    }

    public static void show(@Nullable Activity activity, @StringRes int messageRes) {
        if (activity == null) {
            return;
        }
        show(activity, activity.getString(messageRes), false);
    }

    public static void showLong(@Nullable Activity activity, @StringRes int messageRes) {
        if (activity == null) {
            return;
        }
        show(activity, activity.getString(messageRes), true);
    }

    public static void show(@Nullable Activity activity, @Nullable CharSequence message) {
        show(activity, message, false);
    }

    public static void showLong(@Nullable Activity activity, @Nullable CharSequence message) {
        show(activity, message, true);
    }

    public static void show(@Nullable Context context, @StringRes int messageRes) {
        if (context == null) {
            return;
        }
        show(context, context.getString(messageRes), false);
    }

    public static void showLong(@Nullable Context context, @StringRes int messageRes) {
        if (context == null) {
            return;
        }
        show(context, context.getString(messageRes), true);
    }

    public static void showLong(@Nullable Fragment fragment, @StringRes int messageRes) {
        if (fragment == null || !fragment.isAdded()) {
            return;
        }
        show(fragment.getView(), fragment.requireContext().getString(messageRes), true);
    }

    public static void show(@Nullable Context context, @Nullable CharSequence message) {
        show(context, message, false);
    }

    public static void showLong(@Nullable Context context, @Nullable CharSequence message) {
        show(context, message, true);
    }

    private static void show(@Nullable Activity activity, @Nullable CharSequence message, boolean longDuration) {
        if (activity == null || activity.isFinishing()) {
            return;
        }
        View root = activity.findViewById(android.R.id.content);
        show(root != null ? root : activity.getWindow().getDecorView(), message, longDuration, activity);
    }

    private static void show(@Nullable Context context, @Nullable CharSequence message, boolean longDuration) {
        if (context == null) {
            return;
        }
        Activity activity = findActivity(context);
        if (activity != null) {
            show(activity, message, longDuration);
            return;
        }
        if (message == null || message.length() == 0) {
            return;
        }
        Toast.makeText(context, message, longDuration ? Toast.LENGTH_LONG : Toast.LENGTH_SHORT).show();
    }

    private static void show(@Nullable View anchor, @Nullable CharSequence message, boolean longDuration) {
        show(anchor, message, longDuration, anchor != null ? anchor.getContext() : null);
    }

    private static void show(
            @Nullable View anchor,
            @Nullable CharSequence message,
            boolean longDuration,
            @Nullable Context fallbackContext) {
        if (message == null || message.length() == 0) {
            return;
        }
        if (anchor != null && anchor.getWindowToken() != null) {
            Snackbar snackbar = Snackbar.make(
                    anchor,
                    message,
                    longDuration ? Snackbar.LENGTH_LONG : Snackbar.LENGTH_SHORT);
            snackbar.setBackgroundTint(anchor.getResources().getColor(R.color.colorPrimaryDark));
            snackbar.setTextColor(anchor.getResources().getColor(R.color.colorWhite));
            snackbar.show();
            return;
        }
        if (fallbackContext != null) {
            Toast.makeText(
                    fallbackContext,
                    message,
                    longDuration ? Toast.LENGTH_LONG : Toast.LENGTH_SHORT).show();
        }
    }

    @Nullable
    private static Activity findActivity(@NonNull Context context) {
        Context current = context;
        while (current instanceof ContextWrapper) {
            if (current instanceof Activity) {
                return (Activity) current;
            }
            current = ((ContextWrapper) current).getBaseContext();
        }
        return null;
    }
}

package com.example.ikimina.util;

import android.app.Activity;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.content.ContextCompat;

import com.example.ikimina.R;
import com.google.android.material.snackbar.Snackbar;

/**
 * Enterprise-grade professional action feedback utility for IKIMINA.
 * Provides visually stunning, elevated, themed Snackbars and Toasts
 * with clear success, error, warning, and informational states.
 */
public final class ActionFeedbackHelper {

    private ActionFeedbackHelper() {
        // Prevent instantiation
    }

    public static void showSuccess(Activity activity, String message) {
        if (activity == null || activity.isFinishing()) return;
        View rootView = activity.findViewById(android.R.id.content);
        if (rootView != null) {
            showSnackbar(rootView, message, Type.SUCCESS);
        } else {
            showToast(activity, message, Type.SUCCESS);
        }
    }

    public static void showError(Activity activity, String message) {
        if (activity == null || activity.isFinishing()) return;
        View rootView = activity.findViewById(android.R.id.content);
        if (rootView != null) {
            showSnackbar(rootView, message, Type.ERROR);
        } else {
            showToast(activity, message, Type.ERROR);
        }
    }

    public static void showWarning(Activity activity, String message) {
        if (activity == null || activity.isFinishing()) return;
        View rootView = activity.findViewById(android.R.id.content);
        if (rootView != null) {
            showSnackbar(rootView, message, Type.WARNING);
        } else {
            showToast(activity, message, Type.WARNING);
        }
    }

    public static void showInfo(Activity activity, String message) {
        if (activity == null || activity.isFinishing()) return;
        View rootView = activity.findViewById(android.R.id.content);
        if (rootView != null) {
            showSnackbar(rootView, message, Type.INFO);
        } else {
            showToast(activity, message, Type.INFO);
        }
    }

    public static void showSuccess(View view, String message) {
        if (view == null) return;
        showSnackbar(view, message, Type.SUCCESS);
    }

    public static void showError(View view, String message) {
        if (view == null) return;
        showSnackbar(view, message, Type.ERROR);
    }

    public static void showWarning(View view, String message) {
        if (view == null) return;
        showSnackbar(view, message, Type.WARNING);
    }

    public static void showInfo(View view, String message) {
        if (view == null) return;
        showSnackbar(view, message, Type.INFO);
    }

    private enum Type {
        SUCCESS, ERROR, WARNING, INFO
    }

    private static void showSnackbar(View view, String message, Type type) {
        try {
            Snackbar snackbar = Snackbar.make(view, message, Snackbar.LENGTH_LONG);
            View snackbarView = snackbar.getView();

            // Background & Border styling
            GradientDrawable shape = new GradientDrawable();
            shape.setCornerRadius(24f);

            int bgColor;
            int strokeColor;
            String prefix;

            switch (type) {
                case SUCCESS:
                    bgColor = Color.parseColor("#0A3A2F"); // Deep Emerald
                    strokeColor = Color.parseColor("#C5A059"); // Gold Accent
                    prefix = "✓  ";
                    break;
                case ERROR:
                    bgColor = Color.parseColor("#7A1113"); // Deep Crimson
                    strokeColor = Color.parseColor("#EF5350"); // Soft Red Accent
                    prefix = "✕  ";
                    break;
                case WARNING:
                    bgColor = Color.parseColor("#663D00"); // Deep Bronze
                    strokeColor = Color.parseColor("#FFA726"); // Amber Accent
                    prefix = "⚠  ";
                    break;
                case INFO:
                default:
                    bgColor = Color.parseColor("#0E2838"); // Deep Navy
                    strokeColor = Color.parseColor("#42A5F5"); // Blue Accent
                    prefix = "ℹ  ";
                    break;
            }

            shape.setColor(bgColor);
            shape.setStroke(3, strokeColor);
            snackbarView.setBackground(shape);

            // Margin & Elevation
            if (snackbarView.getLayoutParams() instanceof FrameLayout.LayoutParams) {
                FrameLayout.LayoutParams params = (FrameLayout.LayoutParams) snackbarView.getLayoutParams();
                params.setMargins(32, 16, 32, 48);
                params.gravity = Gravity.BOTTOM;
                snackbarView.setLayoutParams(params);
            }
            snackbarView.setElevation(16f);

            // Text styling
            TextView textView = snackbarView.findViewById(com.google.android.material.R.id.snackbar_text);
            if (textView != null) {
                textView.setText(prefix + message);
                textView.setTextColor(Color.WHITE);
                textView.setTextSize(14f);
                textView.setMaxLines(3);
            }

            snackbar.show();
        } catch (Exception e) {
            // Fallback to standard Toast if Snackbar layout fails
            showToast(view.getContext(), message, type);
        }
    }

    private static void showToast(Context context, String message, Type type) {
        if (context == null) return;
        String prefix = (type == Type.SUCCESS) ? "✓ " : (type == Type.ERROR) ? "✕ " : "ℹ ";
        Toast.makeText(context, prefix + message, Toast.LENGTH_LONG).show();
    }
}

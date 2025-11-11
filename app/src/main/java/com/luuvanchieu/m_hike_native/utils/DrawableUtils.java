package com.luuvanchieu.m_hike_native.utils;

import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;

/**
 * DrawableUtils - Utility class for creating drawable objects programmatically

 * This utility provides factory methods for creating various GradientDrawable objects
 * used throughout the app for UI styling. Creating drawables programmatically allows
 * for dynamic theming and reduces XML drawable files.

 * Common uses:
 * - Status badges with color-coded backgrounds
 * - Placeholder backgrounds for images
 * - Rounded corner backgrounds
 * - Circle indicators and buttons

 * All methods are static for easy access without instantiation.
 *
 * @author Luu Van Chieu
 * @version 1.0
 * @since 2025-10-25
 */
public class DrawableUtils {

    // status badge drawable
    public static GradientDrawable createStatusBadge(String colorHex) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setShape(GradientDrawable.RECTANGLE);
        drawable.setColor(Color.parseColor(colorHex));
        drawable.setCornerRadius(dpToPx(4));
        return drawable;
    }

    // placeholder drawable
    @SuppressWarnings("unused")
    public static GradientDrawable createPlaceholderHike() {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setShape(GradientDrawable.RECTANGLE);
        drawable.setColor(Color.parseColor("#E0E0E0"));
        return drawable;
    }

    @SuppressWarnings("unused")
    public static GradientDrawable createPlaceholderMap() {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setShape(GradientDrawable.RECTANGLE);
        drawable.setColor(Color.parseColor("#E8F5E9"));
        drawable.setCornerRadius(dpToPx(8));
        return drawable;
    }

    // background drawables
    @SuppressWarnings("unused")
    public static GradientDrawable createRoundedBackground() {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setShape(GradientDrawable.RECTANGLE);
        drawable.setColor(Color.parseColor("#F5F5F5"));
        drawable.setCornerRadius(dpToPx(8));
        return drawable;
    }

    @SuppressWarnings("unused")
    public static GradientDrawable createSearchBackground() {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setShape(GradientDrawable.RECTANGLE);
        drawable.setColor(Color.parseColor("#F5F5F5"));
        drawable.setCornerRadius(dpToPx(24));
        return drawable;
    }

    // shape drawables
    @SuppressWarnings("unused")
    public static GradientDrawable createCircleWhite() {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setShape(GradientDrawable.OVAL);
        drawable.setColor(Color.WHITE);
        return drawable;
    }

    @SuppressWarnings("unused")
    public static GradientDrawable createDotSelected() {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setShape(GradientDrawable.OVAL);
        drawable.setColor(Color.WHITE);
        drawable.setSize(dpToPx(8), dpToPx(8));
        return drawable;
    }

    @SuppressWarnings("unused")
    public static GradientDrawable createDotUnselected() {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setShape(GradientDrawable.OVAL);
        drawable.setColor(Color.parseColor("#80FFFFFF"));
        drawable.setSize(dpToPx(8), dpToPx(8));
        return drawable;
    }

    @SuppressWarnings("unused")
    public static GradientDrawable createStatusBadge() {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setShape(GradientDrawable.RECTANGLE);
        drawable.setColor(Color.parseColor("#FFF3E0"));
        drawable.setCornerRadius(dpToPx(4));
        return drawable;
    }

    // helper methods
    private static int dpToPx(int dp) {
        return (int) (dp * android.content.res.Resources.getSystem().getDisplayMetrics().density);
    }
}
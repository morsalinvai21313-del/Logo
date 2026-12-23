package com.design.nova.studio.model;

import androidx.annotation.DrawableRes;
import androidx.annotation.StringRes;

/**
 * UI-only model representing a selectable vector shape in Shapes Studio.
 */
public class ShapeOption {
    @StringRes
    private final int labelRes;
    @DrawableRes
    private final int drawableRes;

    public ShapeOption(@StringRes int labelRes, @DrawableRes int drawableRes) {
        this.labelRes = labelRes;
        this.drawableRes = drawableRes;
    }

    @StringRes
    public int getLabelRes() {
        return labelRes;
    }

    @DrawableRes
    public int getDrawableRes() {
        return drawableRes;
    }
}

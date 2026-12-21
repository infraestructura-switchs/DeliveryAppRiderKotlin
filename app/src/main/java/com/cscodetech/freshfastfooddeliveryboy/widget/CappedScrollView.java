package com.cscodetech.freshfastfooddeliveryboy.widget;

import android.content.Context;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.widget.NestedScrollView;

/** Wrap-content sheet that never grows past half the parent, so the map stays visible. */
public class CappedScrollView extends NestedScrollView {

    public CappedScrollView(@NonNull Context context) {
        super(context);
    }

    public CappedScrollView(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
    }

    public CappedScrollView(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        super.onMeasure(widthMeasureSpec, capHeight(heightMeasureSpec));
    }

    private int capHeight(int heightMeasureSpec) {
        int max = halfParent();
        int mode = MeasureSpec.getMode(heightMeasureSpec);
        int size = MeasureSpec.getSize(heightMeasureSpec);
        if (mode == MeasureSpec.UNSPECIFIED || size > max) {
            return MeasureSpec.makeMeasureSpec(max, MeasureSpec.AT_MOST);
        }
        return MeasureSpec.makeMeasureSpec(Math.min(size, max), mode);
    }

    private int halfParent() {
        if (getParent() instanceof View) {
            int parentH = ((View) getParent()).getMeasuredHeight();
            if (parentH > 0) {
                return Math.max(parentH / 2, 1);
            }
        }
        return Math.max(getResources().getDisplayMetrics().heightPixels / 2, 1);
    }
}

package app.sumi.store;

import android.content.Context;
import android.view.View;
import android.view.ViewGroup;

/** Wraps children onto new lines when they run out of horizontal space. */
public final class FlowLayout extends ViewGroup {

    private final int hGap;
    private final int vGap;

    public FlowLayout(Context c, int hGapPx, int vGapPx) {
        super(c);
        this.hGap = hGapPx;
        this.vGap = vGapPx;
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int width = MeasureSpec.getSize(widthMeasureSpec);
        int available = width - getPaddingLeft() - getPaddingRight();
        int x = 0;
        int y = 0;
        int rowHeight = 0;
        int maxWidth = 0;
        int count = getChildCount();
        for (int i = 0; i < count; i++) {
            View child = getChildAt(i);
            if (child.getVisibility() == GONE) continue;
            measureChild(child, MeasureSpec.makeMeasureSpec(available, MeasureSpec.AT_MOST),
                    MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));
            int cw = child.getMeasuredWidth();
            int ch = child.getMeasuredHeight();
            if (x > 0 && x + cw > available) {
                y += rowHeight + vGap;
                x = 0;
                rowHeight = 0;
            }
            x += cw + hGap;
            rowHeight = Math.max(rowHeight, ch);
            maxWidth = Math.max(maxWidth, x - hGap);
        }
        int totalH = y + rowHeight + getPaddingTop() + getPaddingBottom();
        setMeasuredDimension(resolveSize(Math.max(maxWidth + getPaddingLeft() + getPaddingRight(), width),
                widthMeasureSpec), resolveSize(totalH, heightMeasureSpec));
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        int available = r - l - getPaddingLeft() - getPaddingRight();
        int x = getPaddingLeft();
        int y = getPaddingTop();
        int rowHeight = 0;
        int count = getChildCount();
        for (int i = 0; i < count; i++) {
            View child = getChildAt(i);
            if (child.getVisibility() == GONE) continue;
            int cw = child.getMeasuredWidth();
            int ch = child.getMeasuredHeight();
            if (x > getPaddingLeft() && x + cw > getPaddingLeft() + available) {
                x = getPaddingLeft();
                y += rowHeight + vGap;
                rowHeight = 0;
            }
            child.layout(x, y, x + cw, y + ch);
            x += cw + hGap;
            rowHeight = Math.max(rowHeight, ch);
        }
    }
}

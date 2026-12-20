package app.sumi.store;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/**
 * Screen scaffold: a scrolling content column plus a collapsing Material 3 top app bar.
 * The large title fades into the small bar title while scrolling (Google's large top bar).
 */
public final class Page {

    public final FrameLayout root;
    public final ScrollView scroll;
    public final LinearLayout content;
    public final Widgets.TopBar bar;
    public final FrameLayout barWrap;
    private final int barHeight;
    private final int statusBar;
    private View barBg;
    private Core.Call<Integer> scrollCb;
    private TextView largeTitle;
    private TextView largeSub;
    private float largeTitleHeight;

    public Page(Context a, String title, boolean back, final boolean withLargeTitle) {
        Context c = a;
        Theme t = Theme.get(c);
        statusBar = Core.statusBarHeight(c);
        barHeight = Core.dpi(c, 56);
        root = new FrameLayout(c);
        root.setBackgroundColor(t.surface);
        scroll = new ScrollView(c);
        scroll.setFillViewport(true);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setClipToPadding(false);
        scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        content = M3.column(c);
        content.setPadding(0, 0, 0, Core.dpi(c, 24));
        scroll.addView(content, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(scroll, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        barWrap = new FrameLayout(c);
        barWrap.setBackgroundColor(android.graphics.Color.TRANSPARENT);
        bar = new Widgets.TopBar(c, title, null, back);
        bar.title.setAlpha(withLargeTitle ? 0f : 1f);
        FrameLayout.LayoutParams bp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, barHeight);
        bp.topMargin = statusBar;
        barWrap.addView(bar, bp);
        barBg = new View(c);
        barBg.setBackgroundColor(t.surface);
        barBg.setAlpha(withLargeTitle ? 0f : 1f);
        barWrap.addView(barBg, 0, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        FrameLayout.LayoutParams wrapLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, barHeight + statusBar);
        root.addView(barWrap, wrapLp);

        content.setPadding(0, statusBar + barHeight + (withLargeTitle ? Core.dpi(c, 0) : 0), 0, Core.dpi(c, 24));
        scroll.setOnScrollChangeListener(new View.OnScrollChangeListener() {
            @Override
            public void onScrollChange(View v, int x, int y, int oldX, int oldY) {
                updateCollapse(y, withLargeTitle);
                if (scrollCb != null) scrollCb.on(y);
            }
        });
    }

    private void updateCollapse(int y, boolean large) {
        if (!large) {
            if (barBg != null) barBg.setAlpha(1f);
            bar.title.setAlpha(1f);
            return;
        }
        float travel = Math.max(1f, largeTitleHeight);
        float f = Math.max(0f, Math.min(1f, y / travel));
        if (barBg != null) barBg.setAlpha(f);
        bar.title.setAlpha(f);
        if (largeTitle != null) {
            largeTitle.setAlpha(1f - f * 0.9f);
            largeTitle.setTranslationY(-y * 0.28f);
        }
        if (largeSub != null) largeSub.setAlpha(1f - f);
    }

    /** Adds the big page title inside the scroll content. */
    public TextView largeTitle(String title, String sub) {
        Context c = root.getContext();
        Theme t = Theme.get(c);
        LinearLayout col = M3.column(c);
        col.setPadding(Core.dpi(c, 20), Core.dpi(c, 6), Core.dpi(c, 20), Core.dpi(c, 4));
        largeTitle = M3.text(c, title, Theme.T.headlineMedium, t.onSurface);
        largeTitle.setTypeface(Core.medium());
        col.addView(largeTitle);
        if (sub != null) {
            largeSub = M3.text(c, sub, Theme.T.bodyMedium, t.onSurfaceVariant);
            largeSub.setLineSpacing(0, 1.2f);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.topMargin = Core.dpi(c, 2);
            col.addView(largeSub, lp);
        }
        content.addView(col);
        col.post(new Runnable() {
            @Override
            public void run() {
                largeTitleHeight = Math.max(1, content.getPaddingTop() + largeTitle.getHeight());
            }
        });
        return largeTitle;
    }

    public void add(View v) {
        content.addView(v, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }

    public void add(View v, LinearLayout.LayoutParams lp) {
        content.addView(v, lp);
    }

    /** Extra scroll callback; used for infinite lists. */
    public void onScroll(Core.Call<Integer> cb) {
        scrollCb = cb;
    }

    public void scrollToTop() {
        scroll.scrollTo(0, 0);
    }

    public void setBarAction(View v) {
        bar.addAction(v);
    }

    public void showBar(boolean show) {
        barWrap.animate().alpha(show ? 1f : 0f).setDuration(180).start();
    }

    public int topInset() {
        return statusBar;
    }

    public static View padded(Context c, View v, float l, float t, float r, float b) {
        v.setPadding(Core.dpi(c, l), Core.dpi(c, t), Core.dpi(c, r), Core.dpi(c, b));
        return v;
    }

    /** Simple centred progress spinner used while a page loads. */
    public void showLoading(boolean loading) {
        // pages manage their own placeholders; kept for API symmetry
    }

    public static TextView centeredHint(Context c, String text) {
        Theme t = Theme.get(c);
        TextView tv = M3.text(c, text, Theme.T.bodyMedium, t.onSurfaceVariant);
        tv.setGravity(Gravity.CENTER);
        tv.setPadding(Core.dpi(c, 24), Core.dpi(c, 28), Core.dpi(c, 24), Core.dpi(c, 28));
        return tv;
    }
}

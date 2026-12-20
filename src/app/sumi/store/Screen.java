package app.sumi.store;

import android.view.View;

/** One navigable screen. Screens build their own view tree and manage their own loading. */
public abstract class Screen {

    protected final MainActivity act;
    public View root;
    private boolean built;

    protected Screen(MainActivity act) {
        this.act = act;
    }

    public final View view() {
        if (!built) {
            try {
                root = build();
            } catch (Throwable t) {
                Core.Logs.e("screen " + getClass().getSimpleName() + " failed: " + t);
                root = errorView(t);
            }
            built = true;
        }
        return root;
    }

    /** Keeps a broken screen from taking the whole app down. */
    private View errorView(Throwable t) {
        android.content.Context c = act;
        Theme th = Theme.get(c);
        android.widget.LinearLayout box = new android.widget.LinearLayout(c);
        box.setOrientation(android.widget.LinearLayout.VERTICAL);
        box.setBackgroundColor(th.surface);
        box.setPadding(Core.dpi(c, 24), Core.statusBarHeight(c) + Core.dpi(c, 40),
                Core.dpi(c, 24), Core.dpi(c, 24));
        android.widget.TextView title = Theme.text(c, "这个页面加载出错", Theme.T.titleLarge, th.onSurface);
        android.widget.TextView msg = Theme.text(c, android.util.Log.getStackTraceString(t),
                Theme.T.bodySmall, th.onSurfaceVariant);
        msg.setTextIsSelectable(true);
        box.addView(title);
        box.addView(msg);
        return box;
    }

    public boolean isBuilt() {
        return built;
    }

    protected abstract View build();

    public void onShow() {
    }

    public void onHide() {
    }

    /** Return true when the back press was consumed. */
    public boolean onBack() {
        return false;
    }

    public String label() {
        return "";
    }
}

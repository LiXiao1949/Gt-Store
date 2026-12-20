package app.sumi.store;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.Space;
import android.widget.TextView;

/** Material 3 building blocks written by hand (no AndroidX / AppCompat resources). */
public final class M3 {

    private M3() {
    }

    // ------------------------------------------------------------ layouts ---
    public static LinearLayout row(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    public static LinearLayout column(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    public static LinearLayout.LayoutParams lp(int w, int h) {
        return new LinearLayout.LayoutParams(w, h);
    }

    public static LinearLayout.LayoutParams lpdp(Context c, float w, float h) {
        return new LinearLayout.LayoutParams(w < 0 ? (int) w : Core.dpi(c, w), h < 0 ? (int) h : Core.dpi(c, h));
    }

    public static LinearLayout.LayoutParams weight(float w) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT);
        p.weight = w;
        return p;
    }

    public static void margin(View v, float l, float t, float r, float b) {
        ViewGroup.LayoutParams raw = v.getLayoutParams();
        if (raw instanceof ViewGroup.MarginLayoutParams) {
            ViewGroup.MarginLayoutParams m = (ViewGroup.MarginLayoutParams) raw;
            Context c = v.getContext();
            m.setMargins(Core.dpi(c, l), Core.dpi(c, t), Core.dpi(c, r), Core.dpi(c, b));
            v.setLayoutParams(m);
        }
    }

    public static View space(Context c, float h) {
        View v = new View(c);
        v.setLayoutParams(lp(ViewGroup.LayoutParams.MATCH_PARENT, Core.dpi(c, h)));
        return v;
    }

    public static View hspace(Context c, float w) {
        View v = new View(c);
        v.setLayoutParams(lp(Core.dpi(c, w), 1));
        return v;
    }

    public static View divider(Context c) {
        Theme t = Theme.get(c);
        View v = new View(c);
        v.setBackgroundColor(Core.alpha(t.outlineVariant, 0.7f));
        v.setLayoutParams(lp(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, Core.dpi(c, 0.7f))));
        return v;
    }

    // --------------------------------------------------------------- text ---
    public static TextView text(Context c, CharSequence s, Theme.T style, int color) {
        return Theme.text(c, s, style, color);
    }

    public static TextView wrap(TextView tv) {
        tv.setSingleLine(false);
        return tv;
    }

    public static TextView line(TextView tv) {
        tv.setSingleLine(true);
        tv.setEllipsize(TextUtils.TruncateAt.END);
        return tv;
    }

    public static TextView lines(TextView tv, int n) {
        tv.setSingleLine(false);
        tv.setMaxLines(n);
        tv.setEllipsize(TextUtils.TruncateAt.END);
        return tv;
    }

    // ------------------------------------------------------------ buttons ---
    public static TextView filledButton(Context c, String label) {
        Theme t = Theme.get(c);
        TextView tv = buttonBase(c, label, t.primary, t.onPrimary, Theme.rFull());
        return tv;
    }

    public static TextView filledButton(Context c, String label, int bg, int fg) {
        return buttonBase(c, label, bg, fg, Theme.rFull());
    }

    public static TextView tonalButton(Context c, String label) {
        Theme t = Theme.get(c);
        return buttonBase(c, label, t.secondaryContainer, t.onSecondaryContainer, Theme.rFull());
    }

    public static TextView outlinedButton(Context c, String label) {
        Theme t = Theme.get(c);
        TextView tv = buttonBase(c, label, Color.TRANSPARENT, t.primary, Theme.rFull());
        GradientDrawable d = Core.roundedStroke(Color.TRANSPARENT, Core.alpha(t.outline, 0.9f),
                Theme.rFull(), 1, c);
        tv.setBackground(new RippleDrawable(ColorStateList.valueOf(Core.alpha(t.primary, 0.12f)), d,
                roundMask(c, Theme.rFull())));
        return tv;
    }

    public static TextView textButton(Context c, String label) {
        Theme t = Theme.get(c);
        TextView tv = buttonBase(c, label, Color.TRANSPARENT, t.primary, Theme.rFull());
        tv.setBackground(new RippleDrawable(ColorStateList.valueOf(Core.alpha(t.primary, 0.12f)),
                null, roundMask(c, Theme.rFull())));
        return tv;
    }

    private static Drawable roundMask(Context c, float radiusDp) {
        GradientDrawable mask = new GradientDrawable();
        mask.setColor(0xFFFFFFFF);
        mask.setCornerRadius(Core.dp(c, radiusDp));
        return mask;
    }

    private static TextView buttonBase(Context c, String label, int bg, int fg, float radiusDp) {
        TextView tv = new TextView(c);
        tv.setText(label);
        Theme.apply(tv, Theme.T.labelLarge, fg);
        tv.setTypeface(Core.medium());
        tv.setGravity(Gravity.CENTER);
        tv.setPadding(Core.dpi(c, 22), Core.dpi(c, 12), Core.dpi(c, 22), Core.dpi(c, 12));
        tv.setMinHeight(Core.dpi(c, 44));
        tv.setIncludeFontPadding(false);
        GradientDrawable d = Core.roundRect(bg, radiusDp, c);
        tv.setBackground(new RippleDrawable(ColorStateList.valueOf(Core.alpha(fg, 0.18f)), d,
                roundMask(c, radiusDp)));
        tv.setClickable(true);
        tv.setFocusable(true);
        Core.pressable(tv, 0.96f);
        tv.setLayoutParams(lp(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return tv;
    }

    public static View iconButton(Context c, String icon, int tint) {
        FrameLayout box = new FrameLayout(c);
        Theme t = Theme.get(c);
        int size = Core.dpi(c, 44);
        box.setLayoutParams(lp(size, size));
        Icons.IconView iv = new Icons.IconView(c, icon, tint, 22);
        FrameLayout.LayoutParams flp = new FrameLayout.LayoutParams(
                Core.dpi(c, 24), Core.dpi(c, 24), Gravity.CENTER);
        iv.setLayoutParams(flp);
        box.addView(iv);
        box.setClickable(true);
        box.setFocusable(true);
        Drawable mask = roundMask(c, Theme.rFull());
        box.setBackground(new RippleDrawable(ColorStateList.valueOf(Core.alpha(t.onSurface, 0.12f)),
                null, mask));
        Core.pressable(box, 0.9f);
        return box;
    }

    public static View iconButtonFilled(Context c, String icon) {
        Theme t = Theme.get(c);
        FrameLayout box = new FrameLayout(c);
        int size = Core.dpi(c, 44);
        box.setLayoutParams(lp(size, size));
        Icons.IconView iv = new Icons.IconView(c, icon, t.onPrimaryContainer, 22);
        iv.setLayoutParams(new FrameLayout.LayoutParams(Core.dpi(c, 24), Core.dpi(c, 24), Gravity.CENTER));
        box.addView(iv);
        GradientDrawable d = Core.roundRect(t.primaryContainer, Theme.rFull(), c);
        box.setBackground(new RippleDrawable(ColorStateList.valueOf(Core.alpha(t.primary, 0.18f)), d,
                roundMask(c, Theme.rFull())));
        box.setClickable(true);
        Core.pressable(box, 0.9f);
        return box;
    }

    // -------------------------------------------------------------- cards ---
    public static FrameLayout card(Context c) {
        Theme t = Theme.get(c);
        FrameLayout f = new FrameLayout(c);
        GradientDrawable d = Core.roundRect(t.surfaceContainerLow, Theme.rL(), c);
        f.setBackground(new RippleDrawable(ColorStateList.valueOf(Core.alpha(t.onSurface, 0.10f)), d,
                roundMask(c, Theme.rL())));
        f.setClipToOutline(false);
        f.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return f;
    }

    public static FrameLayout cardOutlined(Context c) {
        Theme t = Theme.get(c);
        FrameLayout f = new FrameLayout(c);
        GradientDrawable d = Core.roundedStroke(t.surface, Core.alpha(t.outlineVariant, 0.9f), Theme.rL(), 1, c);
        f.setBackground(new RippleDrawable(ColorStateList.valueOf(Core.alpha(t.onSurface, 0.08f)), d,
                roundMask(c, Theme.rL())));
        return f;
    }

    // -------------------------------------------------------------- chips ---
    public static View chip(Context c, String label, boolean selected) {
        return new Widgets.Chip(c, label, selected, null);
    }

    public static View chip(Context c, final String label, boolean selected, final Core.Act onClick) {
        return new Widgets.Chip(c, label, selected, onClick);
    }

    public static HorizontalScrollView chipRow(Context c) {
        HorizontalScrollView h = new HorizontalScrollView(c);
        h.setHorizontalScrollBarEnabled(false);
        h.setClipToPadding(false);
        LinearLayout l = row(c);
        l.setPadding(Core.dpi(c, 16), 0, Core.dpi(c, 16), 0);
        h.addView(l, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
        h.setTag(l);
        return h;
    }

    public static void chipRowAdd(HorizontalScrollView row, View chip) {
        LinearLayout l = (LinearLayout) row.getTag();
        LinearLayout.LayoutParams p = lp(ViewGroup.LayoutParams.WRAP_CONTENT, Core.dpi(row.getContext(), 34));
        p.rightMargin = Core.dpi(row.getContext(), 8);
        l.addView(chip, p);
    }

    // ------------------------------------------------------------ sections ---
    public static LinearLayout headerRow(Context c, String title, View action) {
        LinearLayout l = row(c);
        l.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        l.setPadding(Core.dpi(c, 20), Core.dpi(c, 8), Core.dpi(c, 12), Core.dpi(c, 4));
        TextView tv = text(c, title, Theme.T.titleMedium, Theme.get(c).onSurface);
        tv.setTypeface(Core.medium());
        l.addView(tv, weight(1));
        if (action != null) l.addView(action);
        return l;
    }

    public static TextView sectionLabel(Context c, String text) {
        Theme t = Theme.get(c);
        TextView tv = text(c, text, Theme.T.labelLarge, t.primary);
        tv.setTypeface(Core.medium());
        tv.setPadding(Core.dpi(c, 20), Core.dpi(c, 14), Core.dpi(c, 20), Core.dpi(c, 6));
        return tv;
    }

    public static View emptyState(Context c, String icon, String title, String sub) {
        Theme t = Theme.get(c);
        LinearLayout l = column(c);
        l.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        l.setGravity(Gravity.CENTER);
        l.setPadding(Core.dpi(c, 32), Core.dpi(c, 56), Core.dpi(c, 32), Core.dpi(c, 56));
        Icons.IconView iv = new Icons.IconView(c, icon, Core.alpha(t.onSurfaceVariant, 0.6f), 46);
        LinearLayout.LayoutParams p = lp(Core.dpi(c, 46), Core.dpi(c, 46));
        p.gravity = Gravity.CENTER_HORIZONTAL;
        l.addView(iv, p);
        TextView tv = text(c, title, Theme.T.titleMedium, t.onSurface);
        tv.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams p2 = lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        p2.topMargin = Core.dpi(c, 16);
        l.addView(tv, p2);
        TextView st = text(c, sub, Theme.T.bodyMedium, t.onSurfaceVariant);
        st.setGravity(Gravity.CENTER);
        st.setLineSpacing(0, 1.25f);
        LinearLayout.LayoutParams p3 = lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        p3.topMargin = Core.dpi(c, 6);
        l.addView(st, p3);
        return l;
    }

    public static View tag(Context c, String label, int fg, int bg) {
        TextView tv = new TextView(c);
        tv.setText(label);
        Theme.apply(tv, Theme.T.labelSmall, fg);
        tv.setTypeface(Core.medium());
        tv.setPadding(Core.dpi(c, 8), Core.dpi(c, 3), Core.dpi(c, 8), Core.dpi(c, 4));
        tv.setBackground(Core.roundRect(bg, 7, c));
        return tv;
    }

    public static View badge(Context c, String label) {
        Theme t = Theme.get(c);
        TextView tv = new TextView(c);
        tv.setText(label);
        Theme.apply(tv, Theme.T.labelSmall, t.onError);
        tv.setTypeface(Core.medium());
        tv.setPadding(Core.dpi(c, 6), Core.dpi(c, 2), Core.dpi(c, 6), Core.dpi(c, 2));
        tv.setBackground(Core.roundRect(t.error, 8, c));
        return tv;
    }

    public static View dot(Context c, int color, float sizeDp) {
        View v = new View(c);
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.OVAL);
        d.setColor(color);
        v.setBackground(d);
        v.setLayoutParams(lp(Core.dpi(c, sizeDp), Core.dpi(c, sizeDp)));
        return v;
    }

    // ------------------------------------------------------------ avatars ---
    public static FrameLayout avatar(Context c, float sizeDp) {
        FrameLayout box = new FrameLayout(c);
        box.setLayoutParams(lp(Core.dpi(c, sizeDp), Core.dpi(c, sizeDp)));
        box.setClipToOutline(true);
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.OVAL);
        d.setColor(Theme.get(c).surfaceContainerHighest);
        box.setBackground(d);
        return box;
    }

    /** Clips the view with an outline so child bitmaps get rounded corners. */
    public static void roundClip(View v, final float radiusDp) {
        v.setClipToOutline(true);
        v.setOutlineProvider(new android.view.ViewOutlineProvider() {
            @Override
            public void getOutline(View view, android.graphics.Outline outline) {
                outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(),
                        Core.dp(view.getContext(), radiusDp));
            }
        });
    }

    public static Drawable circleMask(Context c) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.OVAL);
        d.setColor(0xFFFFFFFF);
        return d;
    }

    public static Drawable squircleMask(Context c) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.RECTANGLE);
        d.setCornerRadius(Core.dp(c, Theme.rM()));
        d.setColor(0xFFFFFFFF);
        return d;
    }

    public static void setRippleColor(View v, int color) {
        Drawable bg = v.getBackground();
        if (bg instanceof RippleDrawable) {
            ((RippleDrawable) bg).setColor(ColorStateList.valueOf(color));
        }
    }

    public static TextView letterAvatar(Context c, String letter, int bg, int fg, float sizeDp) {
        TextView tv = new TextView(c);
        tv.setText(letter == null || letter.isEmpty() ? "?" : letter.substring(0, 1).toUpperCase());
        Theme.apply(tv, Theme.T.headlineSmall, fg);
        tv.setTypeface(Core.medium());
        tv.setGravity(Gravity.CENTER);
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.OVAL);
        d.setColor(bg);
        tv.setBackground(d);
        tv.setLayoutParams(lp(Core.dpi(c, sizeDp), Core.dpi(c, sizeDp)));
        return tv;
    }
}

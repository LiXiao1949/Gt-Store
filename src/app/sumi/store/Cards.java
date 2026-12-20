package app.sumi.store;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Reusable cards: repo rows, hero cards, installed app rows, stat pills. */
public final class Cards {

    private Cards() {
    }

    public static void iconInto(FrameLayout box, String url, String fallback) {
        Context c = box.getContext();
        Theme t = Theme.get(c);
        M3.roundClip(box, 14);
        box.removeAllViews();
        int size = box.getLayoutParams() == null ? Core.dpi(c, 52) : box.getLayoutParams().width;
        if (size <= 0) size = Core.dpi(c, 52);
        // neutral placeholder, then the real avatar fades in over it
        box.setBackground(Core.roundRect(t.surfaceContainerHighest, 14, c));
        Images.AsyncImage img = new Images.AsyncImage(c);
        img.setLayoutParams(new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        img.circle(false);
        box.addView(img);
        img.setAlpha(0f);
        img.load(url, Math.max(96, size));
        img.animate().alpha(1f).setDuration(260).start();
    }

    public static View repoCard(final Context c, final Api.Repo repo, final Core.Act onClick) {
        Theme t = Theme.get(c);
        LinearLayout card = M3.column(c);
        card.setBackground(new RippleDrawable(ColorStateList.valueOf(Core.alpha(t.onSurface, 0.08f)),
                Core.roundRect(t.surfaceContainerLow, Theme.rL(), c), mask(c, Theme.rL())));
        card.setPadding(Core.dpi(c, 14), Core.dpi(c, 14), Core.dpi(c, 14), Core.dpi(c, 14));
        LinearLayout top = M3.row(c);
        FrameLayout icon = M3.avatar(c, 46);
        icon.setLayoutParams(M3.lp(Core.dpi(c, 46), Core.dpi(c, 46)));
        icon.setClipToOutline(true);
        iconInto(icon, repo.avatarUrl, repo.name);
        top.addView(icon);
        LinearLayout col = M3.column(c);
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        cp.leftMargin = Core.dpi(c, 12);
        TextView title = M3.text(c, repo.name, Theme.T.titleMedium, t.onSurface);
        title.setTypeface(Core.medium());
        M3.line(title);
        TextView meta = M3.text(c, repo.owner + " · ★ " + Core.fmtCount(repo.stars),
                Theme.T.bodySmall, t.onSurfaceVariant);
        M3.line(meta);
        col.addView(title);
        LinearLayout.LayoutParams mp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        mp.topMargin = Core.dpi(c, 2);
        col.addView(meta, mp);
        top.addView(col, cp);
        card.addView(top);
        if (repo.desc != null && !repo.desc.isEmpty()) {
            TextView desc = M3.text(c, repo.desc, Theme.T.bodyMedium, t.onSurfaceVariant);
            desc.setLineSpacing(0, 1.3f);
            LinearLayout.LayoutParams dp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            dp.topMargin = Core.dpi(c, 10);
            card.addView(M3.lines(desc, 3), dp);
        }
        final LinearLayout tags = M3.row(c);
        tags.setPadding(0, Core.dpi(c, 10), 0, 0);
        fillTags(tags, repo);
        card.addView(tags);
        final Context cardCtx = c;
        Platforms.resolve(repo, new Core.Call<java.util.List<String>>() {
            @Override
            public void on(java.util.List<String> value) {
                if (tags.getParent() == null) return;
                fillTags(tags, repo);
                Motion.fadeIn(tags, 0);
            }
        });
        card.setClickable(true);
        card.setFocusable(true);
        Core.pressable(card, 0.985f);
        card.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (onClick != null) onClick.run();
            }
        });
        return card;
    }

    public static View heroCard(final Context c, final Api.Repo repo, final Core.Act onClick) {
        Theme t = Theme.get(c);
        int w = Core.dpi(c, 268);
        LinearLayout card = M3.column(c);
        card.setLayoutParams(new LinearLayout.LayoutParams(w, ViewGroup.LayoutParams.WRAP_CONTENT));
        card.setBackground(new RippleDrawable(ColorStateList.valueOf(Core.alpha(t.onSurface, 0.08f)),
                Core.roundRect(t.primaryContainer, Theme.rXL(), c), mask(c, Theme.rXL())));
        card.setPadding(Core.dpi(c, 16), Core.dpi(c, 16), Core.dpi(c, 16), Core.dpi(c, 16));
        FrameLayout icon = M3.avatar(c, 52);
        icon.setLayoutParams(M3.lp(Core.dpi(c, 52), Core.dpi(c, 52)));
        icon.setClipToOutline(true);
        iconInto(icon, repo.avatarUrl, repo.name);
        card.addView(icon);
        TextView name = M3.text(c, repo.name, Theme.T.titleLarge, t.onPrimaryContainer);
        name.setTypeface(Core.medium());
        M3.line(name);
        LinearLayout.LayoutParams np = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        np.topMargin = Core.dpi(c, 12);
        card.addView(name, np);
        TextView owner = M3.text(c, repo.owner + " · ★ " + Core.fmtCount(repo.stars),
                Theme.T.bodySmall, Core.alpha(t.onPrimaryContainer, 0.8f));
        M3.line(owner);
        card.addView(owner);
        if (repo.desc != null && !repo.desc.isEmpty()) {
            TextView desc = M3.text(c, repo.desc, Theme.T.bodyMedium, Core.alpha(t.onPrimaryContainer, 0.9f));
            desc.setLineSpacing(0, 1.3f);
            LinearLayout.LayoutParams dp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            dp.topMargin = Core.dpi(c, 8);
            card.addView(M3.lines(desc, 2), dp);
        }
        card.setClickable(true);
        Core.pressable(card, 0.97f);
        card.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (onClick != null) onClick.run();
            }
        });
        return card;
    }

    static void fillTags(LinearLayout tags, Api.Repo repo) {
        Context c = tags.getContext();
        Theme t = Theme.get(c);
        tags.removeAllViews();
        int shown = 0;
        for (String p : Platforms.forRepo(repo)) {
            if (shown >= 3) break;
            View pill = tagPill(c, p, t.tertiaryContainer, t.onTertiaryContainer);
            if (shown > 0) M3.margin(pill, 6, 0, 0, 0);
            tags.addView(pill);
            shown++;
        }
        if (repo.lang != null && !repo.lang.isEmpty()) {
            View pill = tagPill(c, repo.lang, t.secondaryContainer, t.onSecondaryContainer);
            if (shown > 0) M3.margin(pill, 6, 0, 0, 0);
            tags.addView(pill);
            shown++;
        }
        if (!repo.license.isEmpty() && !"NOASSERTION".equals(repo.license) && shown < 4) {
            View pill = tagPill(c, repo.license, t.surfaceContainerHighest, t.onSurfaceVariant);
            if (shown > 0) M3.margin(pill, 6, 0, 0, 0);
            tags.addView(pill);
            shown++;
        }
        if (repo.archived) {
            View pill = tagPill(c, "已归档", Core.alpha(t.error, 0.18f), t.error);
            if (shown > 0) M3.margin(pill, 6, 0, 0, 0);
            tags.addView(pill);
        }
    }

    public static View tagPill(Context c, String text, int bg, int fg) {
        TextView tv = new TextView(c);
        tv.setText(text);
        Theme.apply(tv, Theme.T.labelSmall, fg);
        tv.setTypeface(Core.medium());
        tv.setPadding(Core.dpi(c, 9), Core.dpi(c, 4), Core.dpi(c, 9), Core.dpi(c, 5));
        tv.setBackground(Core.roundRect(bg, 8, c));
        return tv;
    }

    private static Drawable mask(Context c, float radiusDp) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(0xFFFFFFFF);
        d.setCornerRadius(Core.dp(c, radiusDp));
        return d;
    }

    /** Installed app row with a trailing action. */
    public static View appRow(final Context c, final Store.Installed inst, final String subtitle,
                              final String trailingText, final Core.Act onTrailing, final Core.Act onOpen) {
        Theme t = Theme.get(c);
        LinearLayout row = M3.row(c);
        row.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        row.setPadding(Core.dpi(c, 16), Core.dpi(c, 10), Core.dpi(c, 12), Core.dpi(c, 10));
        FrameLayout icon = M3.avatar(c, 46);
        icon.setLayoutParams(M3.lp(Core.dpi(c, 46), Core.dpi(c, 46)));
        icon.setClipToOutline(true);
        FrameLayout box = icon;
        if (!inst.iconUrl.isEmpty()) {
            iconInto(box, inst.iconUrl, inst.title);
        } else {
            Drawable d = IconLoader.load(c, inst.pkg);
            if (d != null) {
                android.widget.ImageView iv = new android.widget.ImageView(c);
                iv.setImageDrawable(d);
                iv.setLayoutParams(new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
                box.addView(iv);
            } else {
                box.addView(M3.letterAvatar(c, inst.title, t.primaryContainer, t.onPrimaryContainer, 46),
                        new FrameLayout.LayoutParams(Core.dpi(c, 46), Core.dpi(c, 46)));
            }
        }
        row.addView(box);
        LinearLayout col = M3.column(c);
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        cp.leftMargin = Core.dpi(c, 14);
        TextView title = M3.text(c, inst.title, Theme.T.titleMedium, t.onSurface);
        title.setTypeface(Core.medium());
        M3.line(title);
        TextView sub = M3.text(c, subtitle, Theme.T.bodySmall, t.onSurfaceVariant);
        M3.line(sub);
        col.addView(title);
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        sp.topMargin = Core.dpi(c, 2);
        col.addView(sub, sp);
        row.addView(col, cp);
        if (trailingText != null) {
            TextView btn = M3.tonalButton(c, trailingText);
            btn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (onTrailing != null) onTrailing.run();
                }
            });
            row.addView(btn);
        }
        row.setClickable(true);
        row.setBackground(new RippleDrawable(ColorStateList.valueOf(Core.alpha(t.onSurface, 0.06f)),
                null, new android.graphics.drawable.ColorDrawable(0xFFFFFFFF)));
        row.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (onOpen != null) onOpen.run();
            }
        });
        return row;
    }

    public static View infoBanner(Context c, String icon, String title, String body,
                                  String actionLabel, final Core.Act action, int container, int onContainer) {
        Theme t = Theme.get(c);
        LinearLayout box = M3.column(c);
        box.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        box.setBackground(Core.roundRect(container, Theme.rL(), c));
        box.setPadding(Core.dpi(c, 16), Core.dpi(c, 14), Core.dpi(c, 16), Core.dpi(c, 14));
        LinearLayout head = M3.row(c);
        Icons.IconView iv = new Icons.IconView(c, icon, onContainer, 20);
        head.addView(iv);
        TextView tv = M3.text(c, title, Theme.T.titleSmall, onContainer);
        tv.setTypeface(Core.medium());
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tp.leftMargin = Core.dpi(c, 10);
        head.addView(tv, tp);
        if (actionLabel != null) {
            TextView act = M3.text(c, actionLabel, Theme.T.labelLarge, onContainer);
            act.setTypeface(Core.medium());
            act.setPadding(Core.dpi(c, 10), Core.dpi(c, 4), Core.dpi(c, 4), Core.dpi(c, 4));
            act.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (action != null) action.run();
                }
            });
            head.addView(act);
        }
        box.addView(head);
        if (body != null) {
            TextView b = M3.text(c, body, Theme.T.bodySmall, Core.alpha(onContainer, 0.85f));
            b.setLineSpacing(0, 1.3f);
            LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            bp.topMargin = Core.dpi(c, 6);
            bp.leftMargin = Core.dpi(c, 30);
            box.addView(b, bp);
        }
        return box;
    }

    public static View skeletonCard(Context c) {
        Theme t = Theme.get(c);
        LinearLayout card = M3.column(c);
        card.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        card.setBackground(Core.roundRect(t.surfaceContainerLow, Theme.rL(), c));
        card.setPadding(Core.dpi(c, 14), Core.dpi(c, 14), Core.dpi(c, 14), Core.dpi(c, 14));
        LinearLayout top = M3.row(c);
        top.addView(Widgets.Skeleton.line(c, 46, 46));
        LinearLayout col = M3.column(c);
        col.addView(Widgets.Skeleton.line(c, 140, 16));
        View l2 = Widgets.Skeleton.line(c, 90, 12);
        M3.margin(l2, 0, 8, 0, 0);
        col.addView(l2);
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        cp.leftMargin = Core.dpi(c, 12);
        top.addView(col, cp);
        card.addView(top);
        View l3 = Widgets.Skeleton.line(c, 240, 12);
        M3.margin(l3, 0, 12, 0, 0);
        card.addView(l3);
        return card;
    }

    public static LinearLayout sectionTitle(Context c, String title, String action, final Core.Act onClick) {
        Theme t = Theme.get(c);
        LinearLayout row = M3.row(c);
        row.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        row.setPadding(Core.dpi(c, 20), Core.dpi(c, 14), Core.dpi(c, 16), Core.dpi(c, 6));
        TextView tv = M3.text(c, title, Theme.T.titleMedium, t.onSurface);
        tv.setTypeface(Core.medium());
        row.addView(tv, M3.weight(1));
        if (action != null) {
            TextView act = M3.text(c, action, Theme.T.labelLarge, t.primary);
            act.setTypeface(Core.medium());
            act.setPadding(Core.dpi(c, 8), Core.dpi(c, 2), Core.dpi(c, 2), Core.dpi(c, 2));
            act.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (onClick != null) onClick.run();
                }
            });
            row.addView(act);
        }
        return row;
    }
}

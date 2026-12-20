package app.sumi.store;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/** Repository page: header, install actions, README and release list. */
public class DetailScreen extends Screen {

    private final Api.Repo given;
    private final String key;
    private Api.Repo repo;
    private Page page;
    private LinearLayout header;
    private FrameLayout iconBox;
    private TextView primaryLabel;
    private View primaryButton;
    private LinearLayout actionRow;
    private LinearLayout tabContent;
    private Widgets.TabStrip tabs;
    private Api.Release latest;
    private final List<Api.Release> releases = new ArrayList<>();
    private boolean loading;
    private boolean loaded;
    private int tab = 0;
    private String translated;
    private boolean faving;
    private Icons.IconView starIcon;
    private boolean starred;
    private boolean starBusy;
    private TextView starCountView;
    private LinearLayout platformRow;
    private Icons.IconView favIcon;

    public DetailScreen(MainActivity act, Api.Repo repo) {
        super(act);
        this.given = repo;
        this.repo = repo;
        this.key = repo.key();
    }

    public DetailScreen(MainActivity act, String key) {
        super(act);
        this.given = null;
        this.key = key;
        String body = key.contains(":") ? key.substring(key.indexOf(':') + 1) : key;
        String forge = key.contains(":") ? key.substring(0, key.indexOf(':')) : Api.GITHUB;
        Api.Repo stub = new Api.Repo();
        stub.forge = forge;
        String[] parts = body.split("/");
        stub.owner = parts.length > 0 ? parts[0] : "";
        stub.name = parts.length > 1 ? parts[1] : "";
        stub.fullName = body;
        this.repo = stub;
    }

    @Override
    protected View build() {
        Context c = act;
        Theme t = Theme.get(c);
        page = new Page(c, repo.name, true, false);
        page.content.setPadding(0, Core.statusBarHeight(c) + Core.dpi(c, 56), 0, Core.dpi(c, 20));

        header = M3.column(c);
        header.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        header.setPadding(Core.dpi(c, 20), Core.dpi(c, 6), Core.dpi(c, 20), Core.dpi(c, 8));
        LinearLayout top = M3.row(c);
        top.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        top.setGravity(Gravity.TOP);
        iconBox = new FrameLayout(c);
        iconBox.setLayoutParams(M3.lp(Core.dpi(c, 66), Core.dpi(c, 66)));
        iconBox.setClipToOutline(true);
        iconBox.setBackground(Core.roundRect(t.primaryContainer, Theme.rM(), c));
        GradientDrawable mask = new GradientDrawable();
        mask.setColor(0xFFFFFFFF);
        mask.setCornerRadius(Core.dp(c, Theme.rM()));
        iconBox.setBackground(new RippleDrawable(ColorStateList.valueOf(Core.alpha(t.onSurface, 0.1f)),
                Core.roundRect(t.primaryContainer, Theme.rM(), c), mask));
        top.addView(iconBox);
        LinearLayout titleCol = M3.column(c);
        LinearLayout.LayoutParams tcp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tcp.leftMargin = Core.dpi(c, 16);
        TextView name = M3.text(c, repo.name, Theme.T.headlineSmall, t.onSurface);
        name.setTypeface(Core.medium());
        M3.lines(name, 2);
        TextView owner = M3.text(c, repo.owner + " · " + forgeLabel(repo.forge),
                Theme.T.bodySmall, t.onSurfaceVariant);
        M3.line(owner);
        titleCol.addView(name);
        LinearLayout.LayoutParams op = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        op.topMargin = Core.dpi(c, 3);
        titleCol.addView(owner, op);
        top.addView(titleCol, tcp);
        header.addView(top, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        if (repo.desc != null && !repo.desc.isEmpty()) {
            TextView desc = M3.text(c, repo.desc, Theme.T.bodyMedium, t.onSurfaceVariant);
            desc.setLineSpacing(0, 1.35f);
            LinearLayout.LayoutParams dp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            dp.topMargin = Core.dpi(c, 12);
            header.addView(desc, dp);
        }

        LinearLayout stats = M3.row(c);
        stats.setPadding(0, Core.dpi(c, 12), 0, 0);
        LinearLayout starStat = (LinearLayout) statPill(c, "star", Core.fmtCount(repo.stars) + " 星");
        starCountView = (TextView) starStat.getChildAt(1);
        stats.addView(starStat);
        stats.addView(statPill(c, "code", repo.lang == null || repo.lang.isEmpty() ? "未知语言" : repo.lang));
        if (!repo.license.isEmpty() && !"NOASSERTION".equals(repo.license)) {
            stats.addView(statPill(c, "tag", repo.license));
        }
        if (!repo.updatedAt.isEmpty()) {
            stats.addView(statPill(c, "clock", Core.ago(repo.updatedAt)));
        }
        header.addView(stats, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        platformRow = M3.row(c);
        platformRow.setPadding(0, Core.dpi(c, 10), 0, 0);
        header.addView(platformRow, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        actionRow = M3.row(c);
        actionRow.setPadding(0, Core.dpi(c, 16), 0, 0);
        primaryButton = M3.filledButton(c, "安装");
        primaryLabel = (TextView) primaryButton;
        primaryButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                onPrimaryAction();
            }
        });
        actionRow.addView(primaryButton);
        final View starBtn = M3.iconButton(c, "star_outline", t.onSurfaceVariant);
        starIcon = (Icons.IconView) ((FrameLayout) starBtn).getChildAt(0);
        starBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                onStarClicked(v);
            }
        });
        LinearLayout.LayoutParams sbp = M3.lp(Core.dpi(c, 44), Core.dpi(c, 44));
        sbp.leftMargin = Core.dpi(c, 8);
        actionRow.addView(starBtn, sbp);

        final View fav = M3.iconButton(c,
                Store.isFavorite(key) ? "heart" : "heart_outline", t.primary);
        favIcon = (Icons.IconView) ((FrameLayout) fav).getChildAt(0);
        fav.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                boolean added = Store.toggleFavorite(key);
                if (favIcon != null) {
                    favIcon.setIcon(added ? "heart" : "heart_outline");
                }
                act.snack(added ? "已收藏" : "已取消收藏");
                Motion.bounce(v);
            }
        });
        LinearLayout.LayoutParams fvp = M3.lp(Core.dpi(c, 44), Core.dpi(c, 44));
        fvp.leftMargin = Core.dpi(c, 8);
        actionRow.addView(fav, fvp);
        View share = M3.iconButton(c, "share", t.onSurfaceVariant);
        share.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                android.content.Intent i = new android.content.Intent(android.content.Intent.ACTION_SEND);
                i.setType("text/plain");
                i.putExtra(android.content.Intent.EXTRA_TEXT, repo.webUrl());
                act.startActivity(android.content.Intent.createChooser(i, "分享仓库"));
            }
        });
        actionRow.addView(share);
        View more = M3.iconButton(c, "more", t.onSurfaceVariant);
        more.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showMoreSheet();
            }
        });
        actionRow.addView(more);
        header.addView(actionRow, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        page.add(header);

        tabs = new Widgets.TabStrip(c, new String[]{"简介", "版本"}, 0, new Core.Call<Integer>() {
            @Override
            public void on(Integer index) {
                tab = index;
                renderTab();
            }
        });
        page.add(tabs);
        View divider = M3.divider(c);
        page.add(divider);

        tabContent = M3.column(c);
        page.add(tabContent);

        fillHeader();
        if (given != null && !repo.owner.isEmpty()) {
            load(false);
        } else {
            load(true);
        }
        return page.root;
    }

    private String forgeLabel(String forge) {
        if (Api.GITHUB.equals(forge)) return "GitHub";
        if (Api.CODEBERG.equals(forge)) return "Codeberg";
        if (forge != null && forge.startsWith("gitea:")) return forge.substring(6);
        return "Git";
    }

    private View statPill(Context c, String icon, String text) {
        Theme t = Theme.get(c);
        LinearLayout l = M3.row(c);
        l.setPadding(Core.dpi(c, 8), Core.dpi(c, 5), Core.dpi(c, 10), Core.dpi(c, 5));
        l.setBackground(Core.roundRect(t.surfaceContainerHigh, Theme.rFull(), c));
        l.addView(new Icons.IconView(c, icon, t.onSurfaceVariant, 15));
        TextView tv = M3.text(c, text, Theme.T.labelMedium, t.onSurfaceVariant);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.leftMargin = Core.dpi(c, 5);
        l.addView(tv, lp);
        LinearLayout.LayoutParams outer = M3.lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        outer.rightMargin = Core.dpi(c, 8);
        l.setLayoutParams(outer);
        return l;
    }

    private void fillHeader() {
        Context c = act;
        Theme t = Theme.get(c);
        iconBox.removeAllViews();
        iconBox.setBackground(Core.roundRect(t.primaryContainer, Theme.rM(), c));
        Images.AsyncImage img = new Images.AsyncImage(c);
        img.setLayoutParams(new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        iconBox.addView(img);
        img.load(repo.avatarUrl, 180);
        img.animate().alpha(1f).setDuration(240).start();
        updatePrimaryAction();
    }

    private Store.Installed installedForRepo() {
        for (Store.Installed i : Store.installed().values()) {
            if (key.equals(i.repoKey)) return i;
        }
        return null;
    }

    private void updatePrimaryAction() {
        if (primaryLabel == null) return;
        Theme t = Theme.get(act);
        Store.Installed inst = installedForRepo();
        if (inst != null) {
            boolean installedOnDevice = Installer.isInstalled(act, inst.pkg);
            boolean update = latest != null && Core.Version.compare(latest.tag, inst.version) > 0;
            if (update) {
                stylePrimary("更新", t.primary, t.onPrimary);
            } else if (installedOnDevice) {
                stylePrimary("打开", t.secondaryContainer, t.onSecondaryContainer);
            } else {
                stylePrimary("安装", t.primary, t.onPrimary);
            }
        } else {
            stylePrimary("安装", t.primary, t.onPrimary);
        }
    }

    private void onStarClicked(View v) {
        if (!Api.hasToken()) {
            Widgets.Snackbar.show((ViewGroup) page.root, "未登录 GitHub，登录后才能 Star",
                    "去登录", new Core.Act() {
                        @Override
                        public void run() {
                            act.selectTab(3, true);
                        }
                    });
            return;
        }
        if (starBusy) return;
        starBusy = true;
        final boolean target = !starred;
        Motion.bounce(v);
        Core.back(new Runnable() {
            @Override
            public void run() {
                final Api.Result<Boolean> res = Api.setStar(repo, target);
                Core.run(new Runnable() {
                    @Override
                    public void run() {
                        starBusy = false;
                        if (!res.isOk()) {
                            act.snack(res.error == null ? "操作失败" : res.error);
                            return;
                        }
                        applyStarState(target, true);
                        act.snack(target ? "已 Star" : "已取消 Star");
                    }
                });
            }
        });
    }

    private void applyStarState(boolean on, boolean adjustCount) {
        starred = on;
        Theme t = Theme.get(act);
        if (starIcon != null) {
            starIcon.setIcon(on ? "star" : "star_outline");
            starIcon.setIconColor(on ? t.primary : t.onSurfaceVariant);
            starIcon.setTag(on);
        }
        if (adjustCount) {
            repo.stars = Math.max(0, repo.stars + (on ? 1 : -1));
        }
        if (starCountView != null) {
            starCountView.setText(Core.fmtCount(repo.stars) + " 星");
        }
    }

    private void loadStarState() {
        if (!Api.hasToken()) return;
        Core.back(new Runnable() {
            @Override
            public void run() {
                final Api.Result<Boolean> res = Api.starState(repo);
                Core.run(new Runnable() {
                    @Override
                    public void run() {
                        if (res.isOk()) applyStarState(res.value, false);
                    }
                });
            }
        });
    }

    private void renderPlatforms() {
        if (platformRow == null) return;
        java.util.List<String> platforms = Platforms.fromAssets(latest == null
                ? new ArrayList<Api.Asset>() : latest.assets);
        if (platforms.isEmpty()) {
            platformRow.setVisibility(View.GONE);
            return;
        }
        Store.putPlatforms(key, platforms);
        platformRow.removeAllViews();
        platformRow.setVisibility(View.VISIBLE);
        Theme t = Theme.get(act);
        for (int i = 0; i < Math.min(4, platforms.size()); i++) {
            View pill = Cards.tagPill(act, platforms.get(i), t.tertiaryContainer, t.onTertiaryContainer);
            if (i > 0) M3.margin(pill, 6, 0, 0, 0);
            platformRow.addView(pill);
        }
    }

    private void stylePrimary(String label, int bg, int fg) {
        if (primaryLabel == null) return;
        primaryLabel.setText(label);
        primaryLabel.setTextColor(fg);
        android.graphics.drawable.GradientDrawable d = Core.roundRect(bg, Theme.rFull(), act);
        android.graphics.drawable.GradientDrawable mask = new android.graphics.drawable.GradientDrawable();
        mask.setColor(0xFFFFFFFF);
        mask.setCornerRadius(Core.dp(act, Theme.rFull()));
        primaryButton.setBackground(new RippleDrawable(
                ColorStateList.valueOf(Core.alpha(fg, 0.18f)), d, mask));
    }

    public void animateIn() {
        if (iconBox == null) return;
        iconBox.setScaleX(0.72f);
        iconBox.setScaleY(0.72f);
        iconBox.setAlpha(0f);
        iconBox.animate().scaleX(1f).scaleY(1f).alpha(1f).setDuration(560)
                .setInterpolator(Motion.spring(0.55f)).start();
        if (header != null) {
            header.setAlpha(0f);
            header.setTranslationY(Core.dp(act, 16));
            header.animate().alpha(1f).translationY(0f).setDuration(460)
                    .setInterpolator(Motion.expressiveSpatial()).start();
        }
    }

    // -------------------------------------------------------------- loading ---
    private void load(final boolean fetchRepo) {
        if (loading) return;
        loading = true;
        renderTab();
        Core.back(new Runnable() {
            @Override
            public void run() {
                Api.Result<Api.Repo> repoRes = null;
                if (fetchRepo || repo.avatarUrl.isEmpty()) {
                    repoRes = Api.repo(repo.forge, repo.owner, repo.name);
                }
                final Api.Result<List<Api.Release>> relRes =
                        Api.releases(repo.forge, repo.owner, repo.name);
                final Api.Result<Api.Repo> repoFinal = repoRes;
                Core.run(new Runnable() {
                    @Override
                    public void run() {
                        if (repoFinal != null && repoFinal.isOk()) {
                            repo = repoFinal.value;
                            fillHeader();
                            if (page != null) page.bar.setTitle(repo.name);
                        }
                        if (relRes.isOk()) {
                            releases.clear();
                            releases.addAll(relRes.value);
                            latest = null;
                            for (Api.Release r : releases) {
                                if (!r.draft && !r.prerelease) {
                                    latest = r;
                                    break;
                                }
                            }
                            if (latest == null && !releases.isEmpty()) latest = releases.get(0);
                        }
                        loading = false;
                        loaded = true;
                        updatePrimaryAction();
                        renderPlatforms();
                        renderTab();
                        loadReadme();
                        loadStarState();
                    }
                });
            }
        });
    }

    private void loadReadme() {
        final Context c = act;
        Core.back(new Runnable() {
            @Override
            public void run() {
                final Api.Result<String> md = Api.readme(repo);
                final String raw = md.isOk() ? md.value : null;
                Core.run(new Runnable() {
                    @Override
                    public void run() {
                        readmeText = raw;
                        readmeReady = true;
                        if (tab == 0) renderTab();
                    }
                });
            }
        });
    }

    private String readmeText;
    private boolean readmeReady;

    // ----------------------------------------------------------------- tabs ---
    private void renderTab() {
        if (tabContent == null) return;
        Context c = act;
        Theme t = Theme.get(c);
        tabContent.removeAllViews();
        tabContent.setPadding(0, Core.dpi(c, 4), 0, Core.dpi(c, 12));
        if (!loaded && !readmeReady) {
            LinearLayout sk = M3.column(c);
            sk.setPadding(Core.dpi(c, 20), Core.dpi(c, 10), Core.dpi(c, 20), 0);
            for (int i = 0; i < 5; i++) {
                View s = Widgets.Skeleton.line(c, 0, 14);
                s.setLayoutParams(new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, Core.dpi(c, 14)));
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, Core.dpi(c, 14));
                lp.topMargin = Core.dpi(c, 10);
                sk.addView(s, lp);
            }
            tabContent.addView(sk);
            return;
        }
        animateTabContent();
        if (tab == 0) {
            LinearLayout box = M3.column(c);
            box.setPadding(Core.dpi(c, 20), Core.dpi(c, 4), Core.dpi(c, 20), Core.dpi(c, 16));
            if (readmeText == null) {
                box.addView(M3.emptyState(c, "info", "没有 README",
                        "这个仓库没有可展示的介绍，可以打开网页查看"));
            } else {
                Markdown.render(c, readmeText, repo.rawBase(), box, new Markdown.LinkHandler() {
                    @Override
                    public void onLink(String url) {
                        Installer.openUrl(act, Markdown.resolve(repo.rawBase(), url));
                    }
                });
            }
            tabContent.addView(box);
        } else {
            if (releases.isEmpty()) {
                tabContent.addView(M3.emptyState(c, "download", "没有发布版本",
                        "仓库还没有发布任何 release"));
                return;
            }
            for (int i = 0; i < Math.min(12, releases.size()); i++) {
                tabContent.addView(releaseCard(releases.get(i), i == 0));
            }
        }
    }

    private void animateTabContent() {
        tabContent.setAlpha(0f);
        tabContent.setTranslationY(Core.dp(act, 10));
        tabContent.animate().alpha(1f).translationY(0f)
                .setDuration(Motion.effectsDuration() + 80)
                .setInterpolator(Motion.expressiveSpatial()).start();
    }

    private View releaseCard(Api.Release rel, boolean first) {
        final Context c = act;
        Theme t = Theme.get(c);
        LinearLayout card = M3.column(c);
        card.setBackground(Core.roundedStroke(t.surfaceContainerLowest, Core.alpha(t.outlineVariant, 0.8f),
                Theme.rL(), 1, c));
        card.setPadding(Core.dpi(c, 16), Core.dpi(c, 14), Core.dpi(c, 16), Core.dpi(c, 12));
        LinearLayout head = M3.row(c);
        LinearLayout col = M3.column(c);
        TextView title = M3.text(c, rel.title(), Theme.T.titleMedium, t.onSurface);
        title.setTypeface(Core.medium());
        M3.lines(title, 2);
        TextView meta = M3.text(c, rel.tag + " · " + Core.date(rel.publishedAt),
                Theme.T.bodySmall, t.onSurfaceVariant);
        col.addView(title);
        LinearLayout.LayoutParams mp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        mp.topMargin = Core.dpi(c, 2);
        col.addView(meta, mp);
        head.addView(col, M3.weight(1));
        if (first) head.addView(Cards.tagPill(c, "最新", t.primaryContainer, t.onPrimaryContainer));
        if (rel.prerelease) {
            View pre = Cards.tagPill(c, "预发布", Core.alpha(t.error, 0.16f), t.error);
            M3.margin(pre, 6, 0, 0, 0);
            head.addView(pre);
        }
        card.addView(head);

        final List<Api.Asset> assets = Api.pickAssets(rel.assets, false);
        if (!rel.body.isEmpty()) {
            final LinearLayout body = M3.column(c);
            body.setPadding(0, Core.dpi(c, 8), 0, 0);
            final String text = showTranslated ? (translatedFor(rel)) : rel.body;
            Markdown.render(c, text, repo.rawBase(), body, new Markdown.LinkHandler() {
                @Override
                public void onLink(String url) {
                    Installer.openUrl(act, url);
                }
            });
            card.addView(body);
            LinearLayout tools = M3.row(c);
            tools.setPadding(0, Core.dpi(c, 4), 0, 0);
            TextView toggle = M3.textButton(c, showTranslated ? "显示原文" : "翻译");
            toggle.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (!showTranslated) {
                        showTranslated = true;
                        translated = null;
                        renderTab();
                        Core.back(new Runnable() {
                            @Override
                            public void run() {
                                final String tr = Translate.translate(rel.body, rel.tag + repo.key());
                                Core.run(new Runnable() {
                                    @Override
                                    public void run() {
                                        translated = tr;
                                        if (tab == 1) renderTab();
                                    }
                                });
                            }
                        });
                    } else {
                        showTranslated = false;
                        renderTab();
                    }
                }
            });
            tools.addView(toggle);
            TextView copy = M3.textButton(c, "复制说明");
            copy.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    ClipboardManager cm = (ClipboardManager) act.getSystemService(Context.CLIPBOARD_SERVICE);
                    if (cm != null) {
                        cm.setPrimaryClip(ClipData.newPlainText("release", rel.body));
                        act.snack("已复制版本说明");
                    }
                }
            });
            tools.addView(copy);
            card.addView(tools);
        }

        if (!assets.isEmpty()) {
            for (int i = 0; i < Math.min(4, assets.size()); i++) {
                final Api.Asset a = assets.get(i);
                card.addView(assetRow(a, a.kind.equals("apk")));
            }
            if (assets.size() > 4) {
                TextView all = M3.textButton(c, "查看全部 " + assets.size() + " 个文件");
                all.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        showAssetSheet(rel, assets);
                    }
                });
                card.addView(all);
            }
        }
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(Core.dpi(c, 16), Core.dpi(c, 5), Core.dpi(c, 16), Core.dpi(c, 5));
        card.setLayoutParams(lp);
        return card;
    }

    private boolean showTranslated;

    private String translatedFor(Api.Release rel) {
        return translated == null || translated.isEmpty() ? rel.body : translated;
    }

    private View assetRow(final Api.Asset a, boolean primary) {
        final Context c = act;
        Theme t = Theme.get(c);
        LinearLayout row = M3.row(c);
        row.setPadding(0, Core.dpi(c, 8), 0, Core.dpi(c, 8));
        Icons.IconView ic = new Icons.IconView(c, a.kind.equals("apk") ? "download" : "external",
                primary ? t.primary : t.onSurfaceVariant, 19);
        row.addView(ic);
        LinearLayout col = M3.column(c);
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        cp.leftMargin = Core.dpi(c, 10);
        TextView name = M3.text(c, a.name, Theme.T.bodyMedium, t.onSurface);
        M3.line(name);
        col.addView(name);
        StringBuilder sub = new StringBuilder(Core.fmtBytes(a.size));
        if (a.arch != null) sub.append(" · ").append(archLabel(a.arch));
        sub.append(" · ").append(a.kind.toUpperCase(java.util.Locale.US));
        TextView meta = M3.text(c, sub.toString(), Theme.T.bodySmall, t.onSurfaceVariant);
        col.addView(meta);
        row.addView(col, cp);
        TextView get = M3.tonalButton(c, a.kind.equals("apk") ? "下载" : "下载");
        get.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startDownload(a);
            }
        });
        row.addView(get);
        return row;
    }

    private String archLabel(String arch) {
        if ("arm64".equals(arch)) return "arm64-v8a";
        if ("arm".equals(arch)) return "armeabi-v7a";
        if ("x86_64".equals(arch)) return "x86_64";
        if ("x86".equals(arch)) return "x86";
        if ("universal".equals(arch)) return "通用";
        return arch;
    }

    // --------------------------------------------------------------- actions ---
    private void onPrimaryAction() {
        Store.Installed inst = installedForRepo();
        if (inst != null && (latest == null || Core.Version.compare(latest.tag, inst.version) <= 0)
                && Installer.isInstalled(act, inst.pkg)) {
            if (!Installer.openApp(act, inst.pkg)) {
                act.snack("无法启动该应用");
            }
            return;
        }
        if (latest == null) {
            if (!loaded) {
                act.snack("还在加载版本信息…");
                return;
            }
            if (releases.isEmpty()) {
                act.snack("这个仓库还没有发布版本");
                return;
            }
            showAssetSheet(null, new ArrayList<Api.Asset>());
            return;
        }
        List<Api.Asset> apks = Api.pickAssets(latest.assets, true);
        if (apks.isEmpty()) {
            List<Api.Asset> all = Api.pickAssets(latest.assets, false);
            if (all.isEmpty()) {
                act.snack("这个版本没有可下载的文件");
            } else {
                act.snack("该版本没有 APK，请从列表中选择文件");
                showAssetSheet(latest, all);
            }
            return;
        }
        startDownload(apks.get(0));
    }

    private void startDownload(Api.Asset asset) {
        Store.Installed inst = installedForRepo();
        if (inst != null && asset.kind.equals("apk") && Installer.isInstalled(act, inst.pkg)) {
            // signature mismatch will be detected after download; warn early when possible
            Core.Logs.d("installing over " + inst.pkg);
        }
        Downloads.Item item = Downloads.create(repo.name, repo, latest, asset);
        if (inst != null) item.pkg = inst.pkg;
        if (item.pkg == null || item.pkg.isEmpty()) {
            // guess from a previously downloaded copy
            java.io.File dir = new java.io.File(act.getExternalFilesDir(null), "apk");
            String safe = asset.name.replaceAll("[^A-Za-z0-9._-]", "_");
            java.io.File cached = new java.io.File(dir, safe);
            if (cached.exists()) {
                String pkg = Installer.archivePackageName(act, cached);
                if (pkg != null) item.pkg = pkg;
            }
        }
        Downloads.enqueue(act, item);
        Widgets.Snackbar.show((ViewGroup) page.root, "已开始下载 " + asset.name, "查看", new Core.Act() {
            @Override
            public void run() {
                act.openDownloads();
            }
        });
    }

    private void showAssetSheet(final Api.Release rel, List<Api.Asset> assets) {
        Widgets.Sheet sheet = Widgets.Sheet.create(act);
        sheet.header(rel == null ? "选择文件" : "选择文件 · " + rel.tag,
                "为当前设备推荐 APK，其它平台的安装包也可以下载");
        for (final Api.Asset a : assets) {
            LinearLayout row = M3.row(act);
            row.setPadding(Core.dpi(act, 16), Core.dpi(act, 12), Core.dpi(act, 16), Core.dpi(act, 12));
            LinearLayout col = M3.column(act);
            TextView name = M3.text(act, a.name, Theme.T.bodyMedium, Theme.get(act).onSurface);
            M3.lines(name, 2);
            TextView meta = M3.text(act, Core.fmtBytes(a.size) + " · " + a.kind.toUpperCase(java.util.Locale.US)
                    + (a.arch == null ? "" : " · " + archLabel(a.arch)), Theme.T.bodySmall,
                    Theme.get(act).onSurfaceVariant);
            col.addView(name);
            col.addView(meta);
            row.addView(col, M3.weight(1));
            row.addView(M3.iconButton(act, "download", Theme.get(act).primary));
            row.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    sheet.dismiss();
                    startDownload(a);
                }
            });
            sheet.content.addView(row);
        }
        if (assets.isEmpty()) {
            sheet.content.addView(Page.centeredHint(act, "没有可下载的文件"));
        }
        sheet.show((ViewGroup) page.root);
    }

    private void showMoreSheet() {
        final Widgets.Sheet sheet = Widgets.Sheet.create(act);
        sheet.header(repo.name, repo.owner + " · " + forgeLabel(repo.forge));
        String[][] items = {
                {"open", "在浏览器打开"},
                {"copy", "复制仓库链接"},
                {"code", "复制克隆地址"},
                {"sync", "刷新数据"},
                {"bug", "查看接口日志"},
        };
        for (final String[] it : items) {
            LinearLayout row = M3.row(act);
            row.setPadding(Core.dpi(act, 20), Core.dpi(act, 14), Core.dpi(act, 20), Core.dpi(act, 14));
            row.addView(new Icons.IconView(act, it[0], Theme.get(act).onSurfaceVariant, 21));
            TextView tv = M3.text(act, it[1], Theme.T.bodyLarge, Theme.get(act).onSurface);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            lp.leftMargin = Core.dpi(act, 14);
            row.addView(tv, lp);
            row.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    sheet.dismiss();
                    onMore(it[1]);
                }
            });
            sheet.content.addView(row);
        }
        sheet.show((ViewGroup) page.root);
    }

    private void onMore(String label) {
        if (label.startsWith("在浏览器")) {
            Installer.openUrl(act, repo.webUrl());
        } else if (label.startsWith("复制仓库")) {
            copy(repo.webUrl());
        } else if (label.startsWith("复制克隆")) {
            copy(repo.webUrl() + ".git");
        } else if (label.startsWith("刷新")) {
            Core.Cache.clear();
            loading = false;
            loaded = false;
            readmeReady = false;
            load(true);
            act.snack("正在刷新");
        } else {
            act.push(new LogScreen(act));
        }
    }

    private void copy(String text) {
        ClipboardManager cm = (ClipboardManager) act.getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm != null) {
            cm.setPrimaryClip(ClipData.newPlainText("sumi", text));
            act.snack("已复制");
        }
    }

    @Override
    public void onShow() {
        updatePrimaryAction();
    }
}

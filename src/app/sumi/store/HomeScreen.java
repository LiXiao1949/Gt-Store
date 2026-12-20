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
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/** Storefront: trending rail, topic chips, discovery list, update banner. */
public class HomeScreen extends Screen {

    private Page page;
    private LinearLayout discover;
    private HorizontalScrollView rail;
    private LinearLayout railInner;
    private LinearLayout bannerHost;
    private boolean loading;
    private int loadedCount;
    private String topicQuery = "topic:android";
    private final List<String[]> topics = new ArrayList<>();
    private HorizontalScrollView chipRow;
    private int chipSelected = 0;
    private int discoverPage = 1;
    private boolean loadingMore;
    private boolean noMore;

    public HomeScreen(MainActivity act) {
        super(act);
        topics.add(new String[]{"全部", "topic:android"});
        topics.add(new String[]{"工具", "topic:android-app"});
        topics.add(new String[]{"游戏", "topic:game"});
        topics.add(new String[]{"开发", "topic:developer-tools"});
        topics.add(new String[]{"设计", "topic:material-design"});
    }

    @Override
    protected View build() {
        Context c = act;
        Theme t = Theme.get(c);
        page = new Page(c, "Gt Store", false, true);
        page.largeTitle("Gt Store", "开源应用商店 · GitHub / Codeberg");

        // top bar actions
        View dl = M3.iconButton(c, "download", t.onSurface);
        dl.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                act.openDownloads();
            }
        });
        View refresh = M3.iconButton(c, "refresh", t.onSurface);
        refresh.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Core.Cache.clear();
                discoverPage = 1;
                noMore = false;
                load(true);
                act.snack("正在刷新");
            }
        });
        page.setBarAction(dl);
        page.setBarAction(refresh);

        // search pill
        FrameLayout searchWrap = new FrameLayout(c);
        LinearLayout search = M3.row(c);
        search.setBackground(Core.roundRect(t.surfaceContainerHigh, Theme.rFull(), c));
        search.setPadding(Core.dpi(c, 16), 0, Core.dpi(c, 8), 0);
        search.addView(new Icons.IconView(c, "search", t.onSurfaceVariant, 21));
        TextView hint = M3.text(c, "搜索 GitHub / Codeberg 上的应用", Theme.T.bodyLarge, t.onSurfaceVariant);
        LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        hp.leftMargin = Core.dpi(c, 12);
        search.addView(hint, hp);
        search.setLayoutParams(new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                Core.dpi(c, 54)));
        searchWrap.addView(search);
        search.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                act.selectTab(1, true);
            }
        });
        search.setClickable(true);
        GradientDrawable mask = new GradientDrawable();
        mask.setColor(0xFFFFFFFF);
        mask.setCornerRadius(Core.dp(c, Theme.rFull()));
        search.setBackground(new RippleDrawable(ColorStateList.valueOf(Core.alpha(t.onSurface, 0.1f)),
                Core.roundRect(t.surfaceContainerHigh, Theme.rFull(), c), mask));
        LinearLayout.LayoutParams swp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        swp.setMargins(Core.dpi(c, 16), Core.dpi(c, 10), Core.dpi(c, 16), Core.dpi(c, 4));
        page.add(searchWrap, swp);

        // banner host (updates / rate limit)
        bannerHost = M3.column(c);
        page.add(bannerHost);

        // chips
        chipRow = M3.chipRow(c);
        page.add(chipRow, M3.lp(ViewGroup.LayoutParams.MATCH_PARENT, Core.dpi(c, 40)));
        rebuildChips();

        // trending rail
        View railTitle = Cards.sectionTitle(c, "本周热门", null, null);
        page.add(railTitle);
        rail = new HorizontalScrollView(c);
        rail.setHorizontalScrollBarEnabled(false);
        rail.setClipToPadding(false);
        rail.setPadding(Core.dpi(c, 16), 0, Core.dpi(c, 8), Core.dpi(c, 8));
        railInner = M3.row(c);
        rail.addView(railInner, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        page.add(rail, M3.lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        for (int i = 0; i < 3; i++) {
            View sk = Cards.skeletonCard(c);
            LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(Core.dpi(c, 268),
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            sp.rightMargin = Core.dpi(c, 10);
            railInner.addView(sk, sp);
        }

        page.add(Cards.sectionTitle(c, "发现应用", null, null));
        discover = M3.column(c);
        page.add(discover);
        discover.addView(Page.centeredHint(c, "正在加载…"));

        page.onScroll(new Core.Call<Integer>() {
            @Override
            public void on(Integer y) {
                if (loadingMore || noMore) return;
                int viewport = page.scroll.getHeight();
                int contentH = page.content.getHeight();
                if (contentH <= 0 || viewport <= 0) return;
                if (y + viewport >= contentH - Core.dpi(act, 320)) loadMore();
            }
        });

        load(false);
        return page.root;
    }

    private void rebuildChips() {
        Context c = act;
        LinearLayout inner = (LinearLayout) chipRow.getTag();
        inner.removeAllViews();
        for (int i = 0; i < topics.size(); i++) {
            final int idx = i;
            View chip = M3.chip(c, topics.get(i)[0], idx == chipSelected, new Core.Act() {
                @Override
                public void run() {
                    if (chipSelected == idx) return;
                    chipSelected = idx;
                    topicQuery = topics.get(idx)[1];
                    discoverPage = 1;
                    noMore = false;
                    rebuildChips();
                    load(true);
                }
            });
            M3.chipRowAdd(chipRow, chip);
        }
        page.root.postDelayed(new Runnable() {
            @Override
            public void run() {
                View target = ((LinearLayout) chipRow.getTag()).getChildAt(chipSelected);
                if (target != null) chipRow.smoothScrollTo(Math.max(0, target.getLeft() - Core.dpi(act, 16)), 0);
            }
        }, 60);
    }

    // -------------------------------------------------------------- loading ---
    private void load(final boolean showSkeleton) {
        if (loading) return;
        loading = true;
        final Context c = act;
        Core.back(new Runnable() {
            @Override
            public void run() {
                final Api.Result<List<Api.Repo>> trending =
                        Api.search(Api.GITHUB, topicQuery + " stars:>150 fork:false", "stars", 1);
                final Api.Result<List<Api.Repo>> fresh = Api.search(Api.GITHUB,
                        topicQuery + " stars:>20 fork:false", "updated", 1);
                Core.run(new Runnable() {
                    @Override
                    public void run() {
                        loading = false;
                        render(trending, fresh);
                    }
                });
            }
        });
    }

    private void render(Api.Result<List<Api.Repo>> trending, Api.Result<List<Api.Repo>> fresh) {
        Context c = act;
        Theme t = Theme.get(c);
        railInner.removeAllViews();
        List<Api.Repo> list = trending.isOk() ? trending.value : new ArrayList<Api.Repo>();
        int railCount = Math.min(6, list.size());
        for (int i = 0; i < railCount; i++) {
            final Api.Repo repo = list.get(i);
            View card = Cards.heroCard(c, repo, new Core.Act() {
                @Override
                public void run() {
                    act.openRepo(repo);
                }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Core.dpi(c, 268),
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.rightMargin = Core.dpi(c, 10);
            railInner.addView(card, lp);
        }
        Motion.enterList(railInner);

        discover.removeAllViews();
        loadedCount = 0;
        List<Api.Repo> results = fresh.isOk() ? fresh.value : list;
        if (results.isEmpty()) {
            if (trending.error != null) {
                discover.addView(Cards.infoBanner(c, "bug", "加载失败", trending.error,
                        "重试", new Core.Act() {
                            @Override
                            public void run() {
                                load(true);
                            }
                        }, t.errorContainer, t.onErrorContainer));
                View btn = M3.textButton(c, "填入 GitHub Token");
                btn.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        act.selectTab(3, true);
                    }
                });
                LinearLayout wrap = M3.row(c);
                wrap.setPadding(Core.dpi(c, 12), Core.dpi(c, 8), 0, 0);
                wrap.addView(btn);
                discover.addView(wrap);
            } else {
                discover.addView(M3.emptyState(c, "search", "没有找到应用",
                        "换一个分类或者到搜索页直接搜索仓库"));
            }
        } else {
            for (int i = 0; i < Math.min(8, results.size()); i++) {
                addCard(results.get(i), i);
            }
            loadedCount = Math.min(8, results.size());
        }
        renderBanners();
    }

    private void addCard(final Api.Repo repo, int index) {
        Context c = act;
        View card = Cards.repoCard(c, repo, new Core.Act() {
            @Override
            public void run() {
                act.openRepo(repo);
            }
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(Core.dpi(c, 16), Core.dpi(c, 4), Core.dpi(c, 16), Core.dpi(c, 4));
        discover.addView(card, lp);
        Motion.enter(card, 30 + index * 40);
    }

    private void loadMore() {
        loadingMore = true;
        final int next = ++discoverPage;
        final Context c = act;
        final View spinner = Page.centeredHint(c, "加载中…");
        discover.addView(spinner, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Core.dpi(c, 56)));
        Core.back(new Runnable() {
            @Override
            public void run() {
                final Api.Result<List<Api.Repo>> res =
                        Api.search(Api.GITHUB, topicQuery + " stars:>20 fork:false", "updated", next);
                Core.run(new Runnable() {
                    @Override
                    public void run() {
                        loadingMore = false;
                        discover.removeView(spinner);
                        if (!res.isOk() || res.value == null || res.value.isEmpty()) {
                            noMore = true;
                            if (res.error != null && !res.rateLimited) {
                                act.snack(res.error);
                            }
                            return;
                        }
                        if (res.value.size() < 20) noMore = true;
                        for (Api.Repo repo : res.value) appendCard(repo);
                    }
                });
            }
        });
    }

    private void appendCard(final Api.Repo repo) {
        Context c = act;
        View card = Cards.repoCard(c, repo, new Core.Act() {
            @Override
            public void run() {
                act.openRepo(repo);
            }
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(Core.dpi(c, 16), Core.dpi(c, 4), Core.dpi(c, 16), Core.dpi(c, 4));
        discover.addView(card, lp);
        card.setAlpha(0f);
        card.animate().alpha(1f).setDuration(240).setInterpolator(Motion.effects()).start();
    }

    private void renderBanners() {
        Context c = act;
        Theme t = Theme.get(c);
        bannerHost.removeAllViews();
        List<Store.Installed> updates = Updater.withUpdates();
        if (!updates.isEmpty()) {
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMargins(Core.dpi(c, 16), Core.dpi(c, 6), Core.dpi(c, 16), Core.dpi(c, 6));
            View banner = Cards.infoBanner(c, "arrow_down",
                    updates.size() + " 个应用可更新",
                    updates.get(0).title + (updates.size() > 1 ? " 等" : "") + " 有新版本",
                    "查看", new Core.Act() {
                        @Override
                        public void run() {
                            act.openLibrary();
                        }
                    }, t.primaryContainer, t.onPrimaryContainer);
            bannerHost.addView(banner, lp);
            Motion.enter(banner, 80);
        }
        List<Downloads.Item> active = Downloads.active();
        if (!active.isEmpty()) {
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMargins(Core.dpi(c, 16), Core.dpi(c, 6), Core.dpi(c, 16), Core.dpi(c, 6));
            Downloads.Item it = active.get(0);
            View banner = Cards.infoBanner(c, "download",
                    "正在下载 " + it.title,
                    it.assetName + " · " + Core.fmtBytes(it.done) + " / " + Core.fmtBytes(it.total),
                    "查看", new Core.Act() {
                        @Override
                        public void run() {
                            act.openDownloads();
                        }
                    }, t.secondaryContainer, t.onSecondaryContainer);
            bannerHost.addView(banner, lp);
        }
    }

    @Override
    public void onShow() {
        if (page != null) renderBanners();
    }
}

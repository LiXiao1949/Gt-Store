package app.sumi.store;

import android.content.Context;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/** Search across GitHub and Codeberg with sort + forge filters. */
public class SearchScreen extends Screen {

    private Page page;
    private Widgets.SearchBarView bar;
    private LinearLayout results;
    private String forge = Api.GITHUB;
    private String sort = "stars";
    private int pageIndex = 1;
    private boolean loading;
    private String lastQuery = "";
    private Runnable debounce;
    private LinearLayout sortRow;
    private final String[] hot = {"音乐", "阅读", "下载器", "笔记", "启动器", "漫画", "kodi", "proxy"};

    public SearchScreen(MainActivity act) {
        super(act);
    }

    @Override
    protected View build() {
        Context c = act;
        Theme t = Theme.get(c);
        page = new Page(c, "搜索", false, false);
        page.content.setPadding(0, Core.statusBarHeight(c) + Core.dpi(c, 56), 0, Core.dpi(c, 24));

        LinearLayout head = M3.column(c);
        head.setPadding(Core.dpi(c, 16), Core.dpi(c, 4), Core.dpi(c, 16), Core.dpi(c, 4));
        bar = new Widgets.SearchBarView(c, "搜索应用或仓库");
        head.addView(bar);
        bar.input.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            @Override
            public boolean onEditorAction(TextView v, int actionId, android.view.KeyEvent event) {
                if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                    doSearch(true);
                    return true;
                }
                return false;
            }
        });
        bar.input.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void onTextChanged(CharSequence s, int a, int b, int c) {
                if (debounce != null) Core.MAIN.removeCallbacks(debounce);
                debounce = new Runnable() {
                    @Override
                    public void run() {
                        doSearch(true);
                    }
                };
                Core.MAIN.postDelayed(debounce, 520);
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        Widgets.Segmented seg = new Widgets.Segmented(c,
                new String[]{"GitHub", "Codeberg"}, 0, new Core.Call<Integer>() {
            @Override
            public void on(Integer index) {
                forge = index == 0 ? Api.GITHUB : Api.CODEBERG;
                if (!lastQuery.isEmpty()) doSearch(true);
            }
        });
        LinearLayout.LayoutParams segLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Core.dpi(c, 40));
        segLp.topMargin = Core.dpi(c, 12);
        head.addView(seg, segLp);

        sortRow = M3.row(c);
        sortRow.setPadding(0, Core.dpi(c, 10), 0, 0);
        head.addView(sortRow);
        rebuildSort();
        page.add(head);

        results = M3.column(c);
        page.add(results);

        showSuggestions();
        return page.root;
    }

    private void rebuildSort() {
        Context c = act;
        sortRow.removeAllViews();
        final String[] labels = {"最热", "最近更新", "关注最多"};
        final String[] keys = {"stars", "updated", "forks"};
        for (int i = 0; i < labels.length; i++) {
            final int idx = i;
            View chip = M3.chip(c, labels[i], keys[i].equals(sort), new Core.Act() {
                @Override
                public void run() {
                    if (sort.equals(keys[idx])) return;
                    sort = keys[idx];
                    rebuildSort();
                    if (!lastQuery.isEmpty()) doSearch(true);
                }
            });
            LinearLayout.LayoutParams lp = M3.lp(ViewGroup.LayoutParams.WRAP_CONTENT, Core.dpi(c, 34));
            lp.rightMargin = Core.dpi(c, 8);
            sortRow.addView(chip, lp);
        }
    }

    private void showSuggestions() {
        Context c = act;
        Theme t = Theme.get(c);
        results.removeAllViews();
        LinearLayout box = M3.column(c);
        box.setPadding(Core.dpi(c, 20), Core.dpi(c, 8), Core.dpi(c, 20), Core.dpi(c, 8));
        TextView title = M3.text(c, "热门搜索", Theme.T.titleMedium, t.onSurface);
        title.setTypeface(Core.medium());
        box.addView(title);
        FlowLayout flow = new FlowLayout(c, Core.dpi(c, 8), Core.dpi(c, 8));
        for (final String q : hot) {
            View chip = M3.chip(c, q, false, new Core.Act() {
                @Override
                public void run() {
                    bar.input.setText(q);
                    doSearch(true);
                }
            });
            chip.setLayoutParams(M3.lp(ViewGroup.LayoutParams.WRAP_CONTENT, Core.dpi(c, 34)));
            flow.addView(chip);
        }
        LinearLayout.LayoutParams flowLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        flowLp.topMargin = Core.dpi(c, 10);
        box.addView(flow, flowLp);

        List<String> recents = Store.recentSearches();
        if (!recents.isEmpty()) {
            LinearLayout head = M3.row(c);
            head.setPadding(0, Core.dpi(c, 20), 0, 0);
            TextView label = M3.text(c, "最近搜索", Theme.T.titleMedium, t.onSurface);
            label.setTypeface(Core.medium());
            head.addView(label, M3.weight(1));
            TextView clear = M3.textButton(c, "清空");
            clear.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Store.clearRecentSearches();
                    showSuggestions();
                }
            });
            head.addView(clear);
            box.addView(head);
            FlowLayout recentFlow = new FlowLayout(c, Core.dpi(c, 8), Core.dpi(c, 8));
            for (final String q : recents) {
                View chip = M3.chip(c, q, false, new Core.Act() {
                    @Override
                    public void run() {
                        bar.input.setText(q);
                        bar.input.setSelection(bar.input.getText().length());
                        doSearch(true);
                    }
                });
                chip.setLayoutParams(M3.lp(ViewGroup.LayoutParams.WRAP_CONTENT, Core.dpi(c, 34)));
                recentFlow.addView(chip);
            }
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rlp.topMargin = Core.dpi(c, 10);
            box.addView(recentFlow, rlp);
        }
        TextView hint = M3.text(c, "提示：直接输入 owner/repo 也能打开具体仓库，例如 Termux/termux-app",
                Theme.T.bodySmall, t.onSurfaceVariant);
        hint.setLineSpacing(0, 1.3f);
        LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hp.topMargin = Core.dpi(c, 18);
        box.addView(hint, hp);
        results.addView(box);
    }

    private void doSearch(boolean reset) {
        String q = bar.input.getText().toString().trim();
        if (q.isEmpty()) {
            showSuggestions();
            return;
        }
        lastQuery = q;
        Store.pushRecentSearch(q);
        if (loading && !reset) return;
        loading = true;
        if (reset) pageIndex = 1;
        final int pageToLoad = pageIndex;
        Context c = act;
        results.removeAllViews();
        results.addView(loadingRow(c));
        final String forgeAtStart = forge;
        final String sortAtStart = sort;
        // allow "owner/repo" direct hit
        final String direct = q.matches("^[\\w.-]+/[\\w.-]+$") ? q : null;
        Core.back(new Runnable() {
            @Override
            public void run() {
                final Api.Result<List<Api.Repo>> res;
                if (direct != null) {
                    String[] parts = direct.split("/");
                    Api.Result<Api.Repo> one = Api.repo(forgeAtStart, parts[0], parts[1]);
                    List<Api.Repo> list = new ArrayList<>();
                    if (one.isOk()) list.add(one.value);
                    res = Api.Result.ok(list);
                    if (!one.isOk()) {
                        res.error = one.error;
                    }
                } else {
                    res = Api.search(forgeAtStart, lastQuery + " fork:false", sortAtStart, pageToLoad);
                }
                Core.run(new Runnable() {
                    @Override
                    public void run() {
                        loading = false;
                        renderResults(res, pageToLoad == 1);
                    }
                });
            }
        });
    }

    private View loadingRow(Context c) {
        LinearLayout l = M3.column(c);
        l.setPadding(Core.dpi(c, 16), Core.dpi(c, 10), Core.dpi(c, 16), 0);
        for (int i = 0; i < 3; i++) {
            View sk = Cards.skeletonCard(c);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.topMargin = Core.dpi(c, 8);
            l.addView(sk, lp);
        }
        return l;
    }

    private void renderResults(Api.Result<List<Api.Repo>> res, boolean firstPage) {
        Context c = act;
        Theme t = Theme.get(c);
        if (firstPage) results.removeAllViews();
        if (res.value == null) {
            results.addView(Cards.infoBanner(c, "bug", "搜索失败", res.error == null ? "未知错误" : res.error,
                    "重试", new Core.Act() {
                        @Override
                        public void run() {
                            doSearch(true);
                        }
                    }, t.errorContainer, t.onErrorContainer));
            return;
        }
        if (res.value.isEmpty()) {
            results.addView(M3.emptyState(c, "search", "没有结果", "试试英文关键词，或者切换 GitHub / Codeberg"));
            return;
        }
        int start = firstPage ? 0 : results.getChildCount();
        for (int i = 0; i < res.value.size(); i++) {
            final Api.Repo repo = res.value.get(i);
            View card = Cards.repoCard(c, repo, new Core.Act() {
                @Override
                public void run() {
                    act.openRepo(repo);
                }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMargins(Core.dpi(c, 16), Core.dpi(c, 4), Core.dpi(c, 16), Core.dpi(c, 4));
            results.addView(card, lp);
            if (firstPage) Motion.enter(card, 20 + i * 26);
        }
        if (res.value.size() >= 20) {
            TextView more = M3.outlinedButton(c, "加载下一页");
            more.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    pageIndex++;
                    doSearch(false);
                }
            });
            LinearLayout wrap = M3.row(c);
            wrap.setGravity(Gravity.CENTER);
            wrap.setPadding(0, Core.dpi(c, 12), 0, Core.dpi(c, 12));
            wrap.addView(more);
            results.addView(wrap);
        }
    }

    @Override
    public boolean onBack() {
        if (page != null && bar != null && bar.input.getText().length() > 0) {
            bar.input.setText("");
            showSuggestions();
            return true;
        }
        return false;
    }

    @Override
    public void onShow() {
        if (page != null && bar != null && bar.input.getText().length() == 0) {
            showSuggestions();
        }
    }
}

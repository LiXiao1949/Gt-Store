package app.sumi.store;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Installed apps, updates, favourites and history. */
public class LibraryScreen extends Screen {

    private Page page;
    private LinearLayout body;
    private TextView largeTitle;

    public LibraryScreen(MainActivity act) {
        super(act);
    }

    @Override
    protected View build() {
        Context c = act;
        Theme t = Theme.get(c);
        page = new Page(c, "应用库", false, true);
        largeTitle = page.largeTitle("应用库", "已安装应用、更新与收藏");
        View check = M3.iconButton(c, "sync", t.onSurface);
        check.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Motion.bounce(v);
                checkUpdates();
            }
        });
        page.setBarAction(check);
        body = M3.column(c);
        page.add(body);
        render();
        return page.root;
    }

    private void checkUpdates() {
        act.snack("正在检查更新…");
        Updater.checkAllAsync(act, new Core.Call<Integer>() {
            @Override
            public void on(Integer n) {
                render();
                act.snack(n == 0 ? "全部都是最新版本" : ("发现 " + n + " 个更新"));
            }
        });
    }

    private void render() {
        Context c = act;
        Theme t = Theme.get(c);
        body.removeAllViews();
        Map<String, Store.Installed> installed = Store.installed();
        List<Store.Installed> updates = new ArrayList<>();
        List<Store.Installed> normal = new ArrayList<>();
        for (Store.Installed i : installed.values()) {
            if (!Installer.isInstalled(c, i.pkg)) continue;
            if (i.hasUpdate()) updates.add(i);
            else normal.add(i);
        }

        if (!updates.isEmpty()) {
            body.addView(Cards.sectionTitle(c, "可更新", "全部更新", new Core.Act() {
                @Override
                public void run() {
                    updateAll();
                }
            }));
            for (final Store.Installed i : updates) {
                View row = Cards.appRow(c, i, i.version + " → " + i.latestTag,
                        "更新", new Core.Act() {
                            @Override
                            public void run() {
                                openInstalled(i);
                            }
                        }, new Core.Act() {
                            @Override
                            public void run() {
                                openInstalled(i);
                            }
                        });
                body.addView(row);
                Motion.enter(row, 40 + body.getChildCount() * 18);
            }
        }

        body.addView(Cards.sectionTitle(c, "已安装", installed.isEmpty() ? null : String.valueOf(normal.size()),
                null));
        if (normal.isEmpty() && updates.isEmpty()) {
            body.addView(M3.emptyState(c, "grid", "应用库还是空的",
                    "在首页或搜索里找到应用，点「安装」后会记录在这里，之后可以检查更新"));
            View browse = M3.filledButton(c, "去逛逛");
            browse.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    act.selectTab(0, true);
                }
            });
            LinearLayout wrap = M3.row(c);
            wrap.setGravity(Gravity.CENTER);
            wrap.setPadding(0, 0, 0, Core.dpi(c, 20));
            wrap.addView(browse);
            body.addView(wrap);
        } else {
            for (final Store.Installed i : normal) {
                String sub = "v" + (i.version.isEmpty() ? "?" : i.version)
                        + (i.checkedAt > 0 ? " · 检查于 " + Core.ago(isoOf(i.checkedAt)) : "");
                View row = Cards.appRow(c, i, sub, IconLoader.hasLauncher(c, i.pkg) ? "打开" : null,
                        new Core.Act() {
                            @Override
                            public void run() {
                                if (!Installer.openApp(act, i.pkg)) act.snack("该应用没有启动入口");
                            }
                        }, new Core.Act() {
                            @Override
                            public void run() {
                                showAppSheet(i);
                            }
                        });
                body.addView(row);
            }
        }

        List<String> favs = Store.favorites();
        if (!favs.isEmpty()) {
            body.addView(Cards.sectionTitle(c, "收藏", null, null));
            for (final String key : favs) body.addView(repoKeyRow(key));
        }
        List<String> recents = Store.recents();
        if (!recents.isEmpty()) {
            body.addView(Cards.sectionTitle(c, "最近浏览", null, null));
            for (int i = 0; i < Math.min(8, recents.size()); i++) body.addView(repoKeyRow(recents.get(i)));
        }
    }

    private String isoOf(long ms) {
        java.text.SimpleDateFormat f = new java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", java.util.Locale.US);
        f.setTimeZone(java.util.TimeZone.getTimeZone("UTC"));
        return f.format(new java.util.Date(ms)) + "Z";
    }

    private View repoKeyRow(final String key) {
        Context c = act;
        Theme t = Theme.get(c);
        String body = key.contains(":") ? key.substring(key.indexOf(':') + 1) : key;
        String forge = key.contains(":") ? key.substring(0, key.indexOf(':')) : Api.GITHUB;
        String[] parts = body.split("/");
        LinearLayout row = M3.row(c);
        row.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        row.setPadding(Core.dpi(c, 20), Core.dpi(c, 12), Core.dpi(c, 12), Core.dpi(c, 12));
        Icons.IconView iv = new Icons.IconView(c, "code", t.onSurfaceVariant, 20);
        row.addView(iv);
        LinearLayout col = M3.column(c);
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        cp.leftMargin = Core.dpi(c, 12);
        TextView title = M3.text(c, parts.length > 1 ? parts[1] : body, Theme.T.bodyLarge, t.onSurface);
        M3.line(title);
        TextView sub = M3.text(c, (parts.length > 0 ? parts[0] : "") + " · "
                + (Api.GITHUB.equals(forge) ? "GitHub" : "Codeberg"), Theme.T.bodySmall, t.onSurfaceVariant);
        col.addView(title);
        col.addView(sub);
        row.addView(col, cp);
        row.addView(M3.iconButton(c, "chevron", t.onSurfaceVariant));
        row.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                act.push(new DetailScreen(act, key));
            }
        });
        return row;
    }

    private void openInstalled(Store.Installed i) {
        act.push(new DetailScreen(act, i.repoKey));
    }

    private void updateAll() {
        final List<Store.Installed> updates = Updater.withUpdates();
        if (updates.isEmpty()) {
            act.snack("没有需要更新的应用");
            return;
        }
        act.snack("正在准备更新 " + updates.size() + " 个应用…");
        Core.back(new Runnable() {
            @Override
            public void run() {
                int queued = 0;
                for (Store.Installed i : updates) {
                    Api.Result<Api.Release> r = Api.latest(i.forge, i.owner, i.name);
                    if (!r.isOk() || r.value == null) continue;
                    List<Api.Asset> apks = Api.pickAssets(r.value.assets, true);
                    if (apks.isEmpty()) continue;
                    Api.Repo stub = new Api.Repo();
                    stub.forge = i.forge;
                    stub.owner = i.owner;
                    stub.name = i.name;
                    stub.fullName = i.owner + "/" + i.name;
                    stub.avatarUrl = i.iconUrl;
                    Downloads.Item item = Downloads.create(i.title, stub, r.value, apks.get(0));
                    item.pkg = i.pkg;
                    Downloads.enqueue(act, item);
                    queued++;
                }
                final int q = queued;
                Core.run(new Runnable() {
                    @Override
                    public void run() {
                        act.snack(q == 0 ? "没有找到可更新的安装包" : ("已开始更新 " + q + " 个应用"));
                        render();
                    }
                });
            }
        });
    }

    private void showAppSheet(final Store.Installed inst) {
        Widgets.Sheet sheet = Widgets.Sheet.create(act);
        sheet.header(inst.title, "已安装 v" + inst.version + (inst.latestTag.isEmpty() ? ""
                : " · 最新 " + inst.latestTag));
        String[][] items = {
                {"open", "打开应用"},
                {"info", "仓库详情"},
                {"delete", "卸载"},
        };
        for (final String[] it : items) {
            LinearLayout row = M3.row(act);
            row.setPadding(Core.dpi(act, 20), Core.dpi(act, 14), Core.dpi(act, 20), Core.dpi(act, 14));
            row.addView(new Icons.IconView(act, it[0], "卸载".equals(it[1])
                    ? Theme.get(act).error : Theme.get(act).onSurfaceVariant, 21));
            TextView tv = M3.text(act, it[1], Theme.T.bodyLarge, "卸载".equals(it[1])
                    ? Theme.get(act).error : Theme.get(act).onSurface);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            lp.leftMargin = Core.dpi(act, 14);
            row.addView(tv, lp);
            row.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    sheet.dismiss();
                    if (it[1].equals("打开应用")) {
                        if (!Installer.openApp(act, inst.pkg)) act.snack("无法启动");
                    } else if (it[1].equals("卸载")) {
                        Installer.uninstall(act, inst.pkg);
                    } else {
                        openInstalled(inst);
                    }
                }
            });
            sheet.content.addView(row);
        }
        sheet.show((ViewGroup) page.root);
    }

    @Override
    public void onShow() {
        if (body != null) render();
    }
}

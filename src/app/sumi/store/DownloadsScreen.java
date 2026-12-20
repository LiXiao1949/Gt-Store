package app.sumi.store;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Live download queue. Rows are updated in place so the progress bars never flicker. */
public class DownloadsScreen extends Screen {

    private Page page;
    private LinearLayout list;
    private final Map<Long, Row> rows = new LinkedHashMap<>();
    private final Core.Act listener = new Core.Act() {
        @Override
        public void run() {
            sync();
        }
    };

    public DownloadsScreen(MainActivity act) {
        super(act);
    }

    @Override
    protected View build() {
        Context c = act;
        Theme t = Theme.get(c);
        page = new Page(c, "下载", true, false);
        page.content.setPadding(Core.dpi(c, 8), Core.statusBarHeight(c) + Core.dpi(c, 56),
                Core.dpi(c, 8), Core.dpi(c, 24));
        View clear = M3.iconButton(c, "delete", t.onSurfaceVariant);
        clear.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Downloads.clearFinished();
                sync();
            }
        });
        page.setBarAction(clear);
        list = M3.column(c);
        page.add(list);
        sync();
        return page.root;
    }

    // --------------------------------------------------------------- rows ---
    private static final class Row {
        long id;
        View root;
        TextView title;
        TextView sub;
        TextView state;
        TextView error;
        Widgets.LinearProgress bar;
        LinearLayout actions;
        int boundState = -1;
        boolean boundError;
    }

    private void sync() {
        if (list == null) return;
        List<Downloads.Item> items = Downloads.snapshot();
        boolean sameSet = items.size() == rows.size();
        if (sameSet) {
            for (Downloads.Item item : items) {
                if (!rows.containsKey(item.id)) {
                    sameSet = false;
                    break;
                }
            }
        }
        if (!sameSet) {
            rebuild(items);
            return;
        }
        for (Downloads.Item item : items) {
            Row row = rows.get(item.id);
            if (row != null) bind(row, item);
        }
    }

    private void rebuild(List<Downloads.Item> items) {
        list.removeAllViews();
        rows.clear();
        if (items.isEmpty()) {
            list.addView(M3.emptyState(act, "download", "没有下载任务",
                    "在应用详情页点「安装」后会出现在这里"));
            return;
        }
        int delay = 0;
        for (int i = items.size() - 1; i >= 0; i--) {
            Downloads.Item item = items.get(i);
            Row row = createRow();
            rows.put(item.id, row);
            bind(row, item);
            list.addView(row.root, rowParams());
            Motion.enter(row.root, delay);
            delay += 26;
        }
    }

    private LinearLayout.LayoutParams rowParams() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(Core.dpi(act, 8), Core.dpi(act, 5), Core.dpi(act, 8), Core.dpi(act, 5));
        return lp;
    }

    private Row createRow() {
        Context c = act;
        Theme t = Theme.get(c);
        Row row = new Row();
        LinearLayout card = M3.column(c);
        card.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        card.setBackground(Core.roundRect(t.surfaceContainerLow, Theme.rL(), c));
        card.setPadding(Core.dpi(c, 16), Core.dpi(c, 14), Core.dpi(c, 16), Core.dpi(c, 12));

        LinearLayout head = M3.row(c);
        LinearLayout titleCol = M3.column(c);
        row.title = M3.text(c, "", Theme.T.titleMedium, t.onSurface);
        row.title.setTypeface(Core.medium());
        M3.line(row.title);
        row.sub = M3.text(c, "", Theme.T.bodySmall, t.onSurfaceVariant);
        M3.line(row.sub);
        titleCol.addView(row.title);
        titleCol.addView(row.sub);
        head.addView(titleCol, M3.weight(1));
        row.state = M3.text(c, "", Theme.T.labelMedium, t.primary);
        head.addView(row.state);
        card.addView(head);

        row.bar = new Widgets.LinearProgress(c, t.primary, t.surfaceContainerHighest);
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Core.dpi(c, 4));
        bp.topMargin = Core.dpi(c, 12);
        card.addView(row.bar, bp);

        LinearLayout footer = M3.row(c);
        footer.setPadding(0, Core.dpi(c, 8), 0, 0);
        row.error = M3.text(c, "", Theme.T.bodySmall, t.error);
        M3.lines(row.error, 2);
        footer.addView(row.error, M3.weight(1));
        row.actions = M3.row(c);
        row.actions.setGravity(Gravity.END);
        footer.addView(row.actions);
        card.addView(footer);

        row.root = card;
        return row;
    }

    private void bind(final Row row, final Downloads.Item item) {
        Theme t = Theme.get(act);
        row.id = item.id;
        row.title.setText(item.title);
        String subText = item.assetName;
        if (item.total > 0) subText += " · " + Core.fmtBytes(item.total);
        if (item.state == Downloads.DONE && item.savedPath != null && !item.savedPath.isEmpty()) {
            subText += " · " + item.savedPath;
        }
        row.sub.setText(subText);
        row.state.setText(stateLabel(item));
        row.state.setTextColor(item.state == Downloads.FAILED ? t.error : t.primary);

        if (item.state == Downloads.RUNNING || item.state == Downloads.DONE) {
            row.bar.setProgress(item.progress());
            row.bar.setColors(item.state == Downloads.FAILED ? t.error : t.primary,
                    t.surfaceContainerHighest);
        } else if (item.state == Downloads.QUEUED) {
            row.bar.setProgress(0f);
        } else {
            row.bar.setProgress(item.state == Downloads.CANCELED ? 0f : 0f);
            row.bar.setColors(t.error, t.surfaceContainerHighest);
        }

        boolean hasError = item.error != null && !item.error.isEmpty();
        if (hasError != row.boundError || !hasError) {
            row.error.setText(hasError ? item.error : "");
            row.boundError = hasError;
        }

        if (row.boundState != item.state) {
            row.boundState = item.state;
            fillActions(row, item);
        }
    }

    private void fillActions(Row row, final Downloads.Item item) {
        Context c = act;
        row.actions.removeAllViews();
        if (item.state == Downloads.RUNNING || item.state == Downloads.QUEUED) {
            TextView cancel = M3.textButton(c, "取消");
            cancel.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Downloads.cancel(item.id);
                }
            });
            row.actions.addView(cancel);
        } else if (item.state == Downloads.FAILED || item.state == Downloads.CANCELED) {
            TextView retry = M3.textButton(c, "重试");
            retry.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Downloads.retry(act, item.id);
                }
            });
            row.actions.addView(retry);
        } else if (item.state == Downloads.DONE && item.path != null && !item.path.isEmpty()) {
            TextView install = M3.tonalButton(c, "安装");
            install.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    java.io.File f = new java.io.File(item.path);
                    if (!f.exists()) {
                        act.snack("文件已不存在，请重新下载");
                        return;
                    }
                    if (!Installer.canInstall(act)) {
                        Installer.openInstallPermission(act);
                        act.snack("请先允许安装未知来源应用");
                        return;
                    }
                    Installer.install(act, f);
                }
            });
            row.actions.addView(install);
        }
    }

    private String stateLabel(Downloads.Item item) {
        switch (item.state) {
            case Downloads.RUNNING:
                return item.total > 0 ? (int) (item.progress() * 100) + "%" : "下载中";
            case Downloads.DONE:
                return "完成";
            case Downloads.FAILED:
                return "失败";
            case Downloads.CANCELED:
                return "已取消";
            default:
                return "排队中";
        }
    }

    @Override
    public void onShow() {
        Downloads.addListener(listener);
        sync();
    }

    @Override
    public void onHide() {
        Downloads.removeListener(listener);
    }
}

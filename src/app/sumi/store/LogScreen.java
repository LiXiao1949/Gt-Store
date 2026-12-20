package app.sumi.store;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.os.Build;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Runtime log viewer, also used as the about page. */
public class LogScreen extends Screen {

    private final boolean about;
    private Page page;
    private TextView logView;

    public LogScreen(MainActivity act) {
        this(act, false);
    }

    public LogScreen(MainActivity act, boolean about) {
        super(act);
        this.about = about;
    }

    @Override
    protected View build() {
        Context c = act;
        Theme t = Theme.get(c);
        page = new Page(c, about ? "关于" : "运行日志", true, false);
        page.content.setPadding(0, Core.statusBarHeight(c) + Core.dpi(c, 56), 0, Core.dpi(c, 30));

        if (about) {
            LinearLayout box = M3.column(c);
            box.setPadding(Core.dpi(c, 20), Core.dpi(c, 8), Core.dpi(c, 20), Core.dpi(c, 8));
            LinearLayout mark = M3.row(c);
            Icons.IconView icon = new Icons.IconView(c, "download", t.onPrimary, 30);
            LinearLayout logo = M3.row(c);
            logo.setBackground(Core.roundRect(t.primary, Theme.rM(), c));
            logo.setPadding(Core.dpi(c, 12), Core.dpi(c, 12), Core.dpi(c, 12), Core.dpi(c, 12));
            logo.addView(icon);
            mark.addView(logo);
            LinearLayout col = M3.column(c);
            LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            cp.leftMargin = Core.dpi(c, 14);
            TextView name = M3.text(c, "Gt Store", Theme.T.headlineSmall, t.onSurface);
            name.setTypeface(Core.medium());
            col.addView(name);
            col.addView(M3.text(c, "版本 " + SumiApp.Build.VERSION_STRING + " · Android 开源应用商店",
                    Theme.T.bodySmall, t.onSurfaceVariant));
            mark.addView(col, cp);
            box.addView(mark);

            box.addView(bodyPara(c, "从 GitHub 与 Codeberg 发现、下载并安装开源应用。界面按 Material 3 "
                    + "编写，动效全部由弹簧动画驱动；数据来自各平台的公共 API，本应用不上传任何个人数据。"));

            box.addView(bodyPara(c, "功能：\n• 首页趋势与分类浏览\n• 仓库搜索、README 渲染、版本列表\n"
                    + "• APK 按 ABI 自动挑选，多镜像断点续传\n• 已安装应用更新检查、签名一致性校验\n"
                    + "• 收藏、最近浏览、备份导入导出\n• 版本说明一键翻译"));

            box.addView(subTitle(c, "运行环境"));
            box.addView(bodyPara(c, "设备：" + Build.MANUFACTURER + " " + Build.MODEL + "\n"
                    + "Android：" + Build.VERSION.RELEASE + " (API " + Build.VERSION.SDK_INT + ")\n"
                    + "ABI：" + Api.deviceAbi() + "\n"
                    + "屏幕：" + c.getResources().getDisplayMetrics().widthPixels + "×"
                    + c.getResources().getDisplayMetrics().heightPixels));

            box.addView(subTitle(c, "作者"));
            LinearLayout author = M3.column(c);
            author.setBackground(Core.roundRect(t.surfaceContainerLow, Theme.rL(), c));
            author.setPadding(Core.dpi(c, 16), Core.dpi(c, 14), Core.dpi(c, 16), Core.dpi(c, 14));
            author.addView(M3.text(c, "李晓", Theme.T.titleMedium, t.onSurface));
            TextView qq = M3.text(c, "QQ：1640444672", Theme.T.bodyMedium, t.onSurfaceVariant);
            TextView bili = M3.text(c, "bilibili：李晓科技", Theme.T.bodyMedium, t.onSurfaceVariant);
            LinearLayout.LayoutParams pl = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            pl.topMargin = Core.dpi(c, 4);
            author.addView(qq, pl);
            LinearLayout.LayoutParams pl2 = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            pl2.topMargin = Core.dpi(c, 2);
            author.addView(bili, pl2);
            TextView group = M3.text(c, "反馈 QQ 群：1106205868", Theme.T.bodyMedium, t.onSurfaceVariant);
            LinearLayout.LayoutParams pl3 = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            pl3.topMargin = Core.dpi(c, 2);
            author.addView(group, pl3);
            LinearLayout btns = M3.row(c);
            btns.setPadding(0, Core.dpi(c, 8), 0, 0);
            TextView copyQq = M3.textButton(c, "复制 QQ");
            copyQq.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    ClipboardManager cm = (ClipboardManager) act.getSystemService(Context.CLIPBOARD_SERVICE);
                    if (cm != null) {
                        cm.setPrimaryClip(ClipData.newPlainText("qq", "1640444672"));
                        act.snack("QQ 号已复制");
                    }
                }
            });
            TextView copyGroup = M3.textButton(c, "复制群号");
            copyGroup.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    ClipboardManager cm = (ClipboardManager) act.getSystemService(Context.CLIPBOARD_SERVICE);
                    if (cm != null) {
                        cm.setPrimaryClip(ClipData.newPlainText("qq-group", "1106205868"));
                        act.snack("QQ 群号已复制");
                    }
                }
            });
            btns.addView(copyGroup);
            TextView openBili = M3.textButton(c, "打开 B 站");
            openBili.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Installer.openUrl(act, "https://search.bilibili.com/all?keyword="
                            + Core.Http.urlEncode("李晓科技"));
                }
            });
            btns.addView(copyQq);
            btns.addView(openBili);
            author.addView(btns);
            LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            alp.topMargin = Core.dpi(c, 8);
            box.addView(author, alp);

            box.addView(subTitle(c, "更新内容"));
            box.addView(bodyPara(c, "1.1.0\n"
                    + "• 下载默认保存到系统 Download 目录\n"
                    + "• 设置 → 下载位置，可自选任意文件夹（系统文件选择器授权）\n"
                    + "• 默认强调色改为「云蓝」\n"
                    + "• 关于页新增更新内容\n\n"
                    + "1.0.1\n"
                    + "• 启动图标更新为抠图版\n\n"
                    + "1.0.0\n"
                    + "• 首个正式版"));

            box.addView(subTitle(c, "开源许可"));
            box.addView(bodyPara(c, "本应用以 Apache-2.0 许可发布。应用数据来自 GitHub REST API 与 "
                    + "Codeberg API，其内容版权归各仓库作者所有。翻译使用 Google 翻译公共接口。"));
            page.add(box);
            return page.root;
        }

        View copy = M3.iconButton(c, "copy", t.onSurface);
        copy.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ClipboardManager cm = (ClipboardManager) act.getSystemService(Context.CLIPBOARD_SERVICE);
                if (cm != null && logView != null) {
                    cm.setPrimaryClip(ClipData.newPlainText("log", logView.getText()));
                    act.snack("日志已复制");
                }
            }
        });
        View clear = M3.iconButton(c, "delete", t.onSurface);
        clear.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Core.Logs.clear();
                refresh();
                act.snack("日志已清空");
            }
        });
        View refresh = M3.iconButton(c, "refresh", t.onSurface);
        refresh.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                refresh();
            }
        });
        page.setBarAction(copy);
        page.setBarAction(clear);
        page.setBarAction(refresh);

        logView = new TextView(c);
        logView.setTextSize(11.5f);
        logView.setTypeface(android.graphics.Typeface.MONOSPACE);
        logView.setTextColor(t.onSurfaceVariant);
        logView.setLineSpacing(0, 1.25f);
        logView.setText(Core.Logs.dump());
        logView.setPadding(Core.dpi(c, 16), Core.dpi(c, 12), Core.dpi(c, 16), Core.dpi(c, 12));
        page.add(logView);
        return page.root;
    }

    private TextView subTitle(Context c, String text) {
        Theme t = Theme.get(c);
        TextView tv = M3.text(c, text, Theme.T.titleSmall, t.primary);
        tv.setTypeface(Core.medium());
        tv.setPadding(0, Core.dpi(c, 18), 0, Core.dpi(c, 4));
        return tv;
    }

    private TextView bodyPara(Context c, String text) {
        Theme t = Theme.get(c);
        TextView tv = M3.text(c, text, Theme.T.bodyMedium, t.onSurfaceVariant);
        tv.setLineSpacing(0, 1.45f);
        tv.setPadding(0, Core.dpi(c, 8), 0, 0);
        return tv;
    }

    private void refresh() {
        if (logView != null) logView.setText(Core.Logs.dump());
    }

    @Override
    public void onShow() {
        if (!about) refresh();
    }
}

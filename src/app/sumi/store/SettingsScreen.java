package app.sumi.store;

import android.content.Context;
import android.content.SharedPreferences;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Settings: appearance, downloads, mirrors, account, data, diagnostics. */
public class SettingsScreen extends Screen {

    private Page page;
    private LinearLayout body;

    public SettingsScreen(MainActivity act) {
        super(act);
    }

    @Override
    protected View build() {
        page = new Page(act, "设置", false, true);
        page.largeTitle("设置", "外观、下载与更新偏好");
        body = M3.column(act);
        page.add(body);
        render();
        return page.root;
    }

    private void render() {
        Context c = act;
        Theme t = Theme.get(c);
        body.removeAllViews();

        // ---------------------------------------------------------- appearance
        body.addView(sectionHeader("外观"));
        LinearLayout themeRow = M3.column(c);
        themeRow.setPadding(Core.dpi(c, 20), Core.dpi(c, 8), Core.dpi(c, 20), Core.dpi(c, 4));
        themeRow.addView(M3.text(c, "主题模式", Theme.T.bodyLarge, t.onSurface));
        final Widgets.Segmented seg = new Widgets.Segmented(c,
                new String[]{"跟随系统", "浅色", "深色"},
                Theme.followSystemDark ? 0 : (Theme.forceDark ? 2 : 1), new Core.Call<Integer>() {
            @Override
            public void on(Integer index) {
                SharedPreferences.Editor e = Core.prefs(act).edit();
                if (index == 0) {
                    e.putBoolean("follow_system_dark", true);
                } else {
                    e.putBoolean("follow_system_dark", false);
                    e.putBoolean("force_dark", index == 2);
                }
                e.apply();
                Theme.load();
                act.recreate();
            }
        });
        LinearLayout.LayoutParams segLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Core.dpi(c, 40));
        segLp.topMargin = Core.dpi(c, 8);
        themeRow.addView(seg, segLp);
        body.addView(themeRow);

        LinearLayout accentRow = M3.column(c);
        accentRow.setPadding(Core.dpi(c, 20), Core.dpi(c, 12), Core.dpi(c, 12), Core.dpi(c, 6));
        accentRow.addView(M3.text(c, "强调色", Theme.T.bodyLarge, t.onSurface));
        HorizontalScrollView hs = new HorizontalScrollView(c);
        hs.setHorizontalScrollBarEnabled(false);
        LinearLayout chips = M3.row(c);
        chips.setPadding(0, Core.dpi(c, 10), 0, 0);
        for (int i = 0; i < Theme.ACCENT_IDS.length; i++) {
            final int idx = i;
            boolean sel = Theme.ACCENT_IDS[i].equals(Theme.accentId);
            LinearLayout chip = M3.row(c);
            chip.setPadding(Core.dpi(c, 10), Core.dpi(c, 7), Core.dpi(c, 12), Core.dpi(c, 7));
            chip.setBackground(Core.roundedStroke(sel ? Core.alpha(Theme.accentColor(i), 0.16f)
                            : android.graphics.Color.TRANSPARENT,
                    Theme.accentColor(i), Theme.rFull(), 1, c));
            View dot = M3.dot(c, Theme.accentColor(i), 14);
            chip.addView(dot);
            TextView tv = M3.text(c, Theme.ACCENT_NAMES[i], Theme.T.labelLarge, t.onSurface);
            LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            tp.leftMargin = Core.dpi(c, 7);
            chip.addView(tv, tp);
            if (sel) {
                Icons.IconView check = new Icons.IconView(c, "check", Theme.accentColor(i), 15);
                LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                cp.leftMargin = Core.dpi(c, 6);
                chip.addView(check, cp);
            }
            chip.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Core.prefs(act).edit().putString("accent", Theme.ACCENT_IDS[idx]).apply();
                    Theme.load();
                    act.recreate();
                }
            });
            Core.pressable(chip, 0.94f);
            LinearLayout.LayoutParams lp = M3.lp(ViewGroup.LayoutParams.WRAP_CONTENT, Core.dpi(c, 36));
            lp.rightMargin = Core.dpi(c, 8);
            chips.addView(chip, lp);
        }
        hs.addView(chips);
        accentRow.addView(hs);
        body.addView(accentRow);

        body.addView(switchRow("palette", "表达性动效", "更弹的弹簧动画与更大的圆角",
                Theme.expressive, new Core.Call<Boolean>() {
                    @Override
                    public void on(Boolean value) {
                        Core.prefs(act).edit().putBoolean("expressive", value).apply();
                        Theme.load();
                        act.recreate();
                    }
                }));

        // ----------------------------------------------------------- downloads
        body.addView(sectionHeader("下载"));
        body.addView(actionRow("download", "下载镜像", mirrorSummary(), new Core.Act() {
            @Override
            public void run() {
                showMirrorSheet();
            }
        }));
        body.addView(actionRow("folder", "下载位置", Storage.currentLabel(act), new Core.Act() {
            @Override
            public void run() {
                showStorageSheet();
            }
        }));
        body.addView(switchRow("wifi", "仅 Wi-Fi 下载", "移动网络下暂停下载任务",
                Core.prefs(act).getBoolean("wifi_only", false), new Core.Call<Boolean>() {
                    @Override
                    public void on(Boolean value) {
                        Core.prefs(act).edit().putBoolean("wifi_only", value).apply();
                    }
                }));
        body.addView(switchRow("open", "下载完自动安装", "关闭后需要在下载页手动点安装",
                Core.prefs(act).getBoolean("auto_install", true), new Core.Call<Boolean>() {
                    @Override
                    public void on(Boolean value) {
                        Core.prefs(act).edit().putBoolean("auto_install", value).apply();
                    }
                }));
        body.addView(actionRow("delete", "清理已下载的安装包", "只删除文件，不影响已安装的应用",
                new Core.Act() {
                    @Override
                    public void run() {
                        java.io.File dir = new java.io.File(act.getExternalFilesDir(null), "apk");
                        FileUtils.deleteRecursive(dir);
                        act.snack("已清理");
                    }
                }));

        // ------------------------------------------------------------- updates
        body.addView(sectionHeader("更新"));
        body.addView(switchRow("sync", "自动检查更新", "每 12 小时检查一次已安装应用",
                Core.prefs(act).getBoolean("auto_check", true), new Core.Call<Boolean>() {
                    @Override
                    public void on(Boolean value) {
                        Core.prefs(act).edit().putBoolean("auto_check", value).apply();
                        if (value) Updater.scheduleAutoCheck(act);
                        else Updater.cancel(act);
                    }
                }));
        body.addView(actionRow("refresh", "立即检查更新", null, new Core.Act() {
            @Override
            public void run() {
                Updater.checkAllAsync(act, new Core.Call<Integer>() {
                    @Override
                    public void on(Integer n) {
                        act.snack(n == 0 ? "全部都是最新版本" : ("发现 " + n + " 个更新"));
                    }
                });
            }
        }));

        // ----------------------------------------------------------- language
        body.addView(sectionHeader("内容与语言"));
        body.addView(switchRow("translate", "翻译版本说明", "把 release 说明翻译成中文",
                Core.prefs(act).getBoolean("translate", false), new Core.Call<Boolean>() {
                    @Override
                    public void on(Boolean value) {
                        Core.prefs(act).edit().putBoolean("translate", value).apply();
                    }
                }));

        // -------------------------------------------------------------- account
        body.addView(sectionHeader("账号与接口"));
        String token = Core.prefs(act).getString("gh_token", "");
        body.addView(actionRow("code", "GitHub Token",
                token == null || token.isEmpty() ? "未设置 · 未登录时每小时 60 次请求" : "已设置 " + mask(token),
                new Core.Act() {
                    @Override
                    public void run() {
                        showTokenSheet();
                    }
                }));
        body.addView(actionRow("external", "GitHub API 地址",
                Core.prefs(act).getString("gh_api_base", "https://api.github.com"),
                new Core.Act() {
                    @Override
                    public void run() {
                        showApiBaseSheet();
                    }
                }));

        // ----------------------------------------------------------------- data
        body.addView(sectionHeader("数据"));
        body.addView(actionRow("backup", "导出备份", "收藏、已安装记录与设置", new Core.Act() {
            @Override
            public void run() {
                act.saveBackup();
            }
        }));
        body.addView(actionRow("folder", "导入备份", "选择之前导出的 JSON", new Core.Act() {
            @Override
            public void run() {
                act.loadBackup();
            }
        }));
        body.addView(actionRow("delete", "清空本地记录", "收藏、最近浏览、下载历史", new Core.Act() {
            @Override
            public void run() {
                confirmClear();
            }
        }));

        // ---------------------------------------------------------- diagnostics
        body.addView(sectionHeader("诊断"));
        body.addView(actionRow("bug", "运行日志", "查看最近的请求与错误", new Core.Act() {
            @Override
            public void run() {
                act.push(new LogScreen(act));
            }
        }));
        body.addView(actionRow("info", "关于 Gt Store", "版本 " + SumiApp.Build.VERSION_STRING,
                new Core.Act() {
                    @Override
                    public void run() {
                        act.push(new LogScreen(act, true));
                    }
                }));

        Motion.fadeIn(body, 0);
        View footer = M3.text(c, "Gt Store " + SumiApp.Build.VERSION_STRING
                        + " · Material 3 界面，自研实现\n"
                        + "数据来自 GitHub / Codeberg 公共 API，应用本身不上传你的任何信息",
                Theme.T.bodySmall, Core.alpha(t.onSurfaceVariant, 0.8f));
        footer.setPadding(Core.dpi(c, 20), Core.dpi(c, 24), Core.dpi(c, 20), Core.dpi(c, 32));
        body.addView(footer);
    }

    private String mask(String token) {
        if (token.length() <= 8) return "****";
        return token.substring(0, 4) + "****" + token.substring(token.length() - 4);
    }

    private String mirrorSummary() {
        String pref = Core.prefs(act).getString("mirror_order", "direct,ghfast,ghproxy,moeyy,ghps");
        int n = 0;
        for (String s : pref.split(",")) if (!s.trim().isEmpty()) n++;
        return n + " 个镜像 · 失败自动切换";
    }

    private View sectionHeader(String title) {
        Context c = act;
        Theme t = Theme.get(c);
        TextView tv = M3.text(c, title, Theme.T.labelLarge, t.primary);
        tv.setTypeface(Core.medium());
        tv.setPadding(Core.dpi(c, 20), Core.dpi(c, 20), Core.dpi(c, 20), Core.dpi(c, 4));
        tv.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return tv;
    }

    private View actionRow(String icon, String title, String subtitle, final Core.Act onClick) {
        Context c = act;
        Theme t = Theme.get(c);
        LinearLayout row = M3.row(c);
        row.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        row.setPadding(Core.dpi(c, 20), Core.dpi(c, 13), Core.dpi(c, 14), Core.dpi(c, 13));
        row.addView(new Icons.IconView(c, icon, t.onSurfaceVariant, 21));
        LinearLayout col = M3.column(c);
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        cp.leftMargin = Core.dpi(c, 14);
        col.addView(M3.text(c, title, Theme.T.bodyLarge, t.onSurface));
        if (subtitle != null) {
            TextView sub = M3.text(c, subtitle, Theme.T.bodySmall, t.onSurfaceVariant);
            sub.setLineSpacing(0, 1.2f);
            col.addView(sub);
        }
        row.addView(col, cp);
        row.addView(new Icons.IconView(c, "chevron", Core.alpha(t.onSurfaceVariant, 0.6f), 18));
        row.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Motion.bounce(v);
                onClick.run();
            }
        });
        row.setBackground(new android.graphics.drawable.RippleDrawable(
                android.content.res.ColorStateList.valueOf(Core.alpha(t.onSurface, 0.06f)), null,
                new android.graphics.drawable.ColorDrawable(0xFFFFFFFF)));
        return row;
    }

    private View switchRow(String icon, String title, String subtitle, boolean checked,
                           final Core.Call<Boolean> onChange) {
        Context c = act;
        Theme t = Theme.get(c);
        LinearLayout row = M3.row(c);
        row.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        row.setPadding(Core.dpi(c, 20), Core.dpi(c, 12), Core.dpi(c, 16), Core.dpi(c, 12));
        row.addView(new Icons.IconView(c, icon, t.onSurfaceVariant, 21));
        LinearLayout col = M3.column(c);
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        cp.leftMargin = Core.dpi(c, 14);
        col.addView(M3.text(c, title, Theme.T.bodyLarge, t.onSurface));
        if (subtitle != null) {
            TextView sub = M3.text(c, subtitle, Theme.T.bodySmall, t.onSurfaceVariant);
            sub.setLineSpacing(0, 1.2f);
            col.addView(sub);
        }
        row.addView(col, cp);
        final Widgets.SwitchView sw = new Widgets.SwitchView(c, checked);
        sw.setOnChange(onChange);
        row.addView(sw);
        row.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                sw.setChecked(!sw.isOn(), true);
            }
        });
        return row;
    }

    // ---------------------------------------------------------------- sheets
    private void showStorageSheet() {
        final Widgets.Sheet sheet = Widgets.Sheet.create(act);
        sheet.header("下载位置", "安装包下载完成后保存到这里；默认是系统 Download 目录");
        final boolean custom = Storage.isCustom(act);

        LinearLayout def = M3.row(act);
        def.setPadding(Core.dpi(act, 20), Core.dpi(act, 14), Core.dpi(act, 20), Core.dpi(act, 14));
        def.addView(new Icons.IconView(act, "download", Theme.get(act).primary, 21));
        LinearLayout defCol = M3.column(act);
        defCol.addView(M3.text(act, "系统 Download 目录（默认）", Theme.T.bodyLarge, Theme.get(act).onSurface));
        defCol.addView(M3.text(act, "保存到手机存储的 Download 文件夹", Theme.T.bodySmall,
                Theme.get(act).onSurfaceVariant));
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        dlp.leftMargin = Core.dpi(act, 14);
        def.addView(defCol, dlp);
        if (!custom) def.addView(new Icons.IconView(act, "check", Theme.get(act).primary, 20));
        def.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Storage.resetDefault(act);
                sheet.dismiss();
                act.snack("已恢复默认下载位置");
                act.refreshVisible();
            }
        });
        sheet.content.addView(def);

        LinearLayout pick = M3.row(act);
        pick.setPadding(Core.dpi(act, 20), Core.dpi(act, 14), Core.dpi(act, 20), Core.dpi(act, 14));
        pick.addView(new Icons.IconView(act, "folder", Theme.get(act).onSurfaceVariant, 21));
        LinearLayout pickCol = M3.column(act);
        pickCol.addView(M3.text(act, "选择文件夹…", Theme.T.bodyLarge, Theme.get(act).onSurface));
        pickCol.addView(M3.text(act, "用系统文件选择器挑一个目录，授权后长期有效",
                Theme.T.bodySmall, Theme.get(act).onSurfaceVariant));
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        plp.leftMargin = Core.dpi(act, 14);
        pick.addView(pickCol, plp);
        pick.addView(new Icons.IconView(act, "chevron", Core.alpha(Theme.get(act).onSurfaceVariant, 0.6f), 18));
        pick.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                sheet.dismiss();
                act.selectDownloadFolder();
            }
        });
        sheet.content.addView(pick);

        if (custom) {
            LinearLayout cur = M3.row(act);
            cur.setPadding(Core.dpi(act, 20), Core.dpi(act, 10), Core.dpi(act, 20), Core.dpi(act, 14));
            cur.addView(M3.text(act, "当前：" + Storage.currentLabel(act), Theme.T.bodySmall,
                    Theme.get(act).onSurfaceVariant));
            sheet.content.addView(cur);
        }
        sheet.show((ViewGroup) page.root);
    }

    private void showMirrorSheet() {
        final Widgets.Sheet sheet = Widgets.Sheet.create(act);
        sheet.header("下载镜像", "直连始终在列表里，下载失败会自动尝试下一个");
        final String[] pref = {Core.prefs(act).getString("mirror_order", "direct,ghfast,ghproxy,moeyy,ghps")};
        for (final Api.Mirror m : Api.MIRRORS) {
            if (m.template == null) {
                LinearLayout row = M3.row(act);
                row.setPadding(Core.dpi(act, 20), Core.dpi(act, 14), Core.dpi(act, 20), Core.dpi(act, 14));
                row.addView(new Icons.IconView(act, "check", Theme.get(act).primary, 20));
                TextView tv = M3.text(act, "直连 GitHub（始终启用）", Theme.T.bodyLarge,
                        Theme.get(act).onSurface);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                lp.leftMargin = Core.dpi(act, 14);
                row.addView(tv, lp);
                sheet.content.addView(row);
                continue;
            }
            final boolean on = pref[0].contains(m.id);
            final Widgets.SwitchView sw = new Widgets.SwitchView(act, on);
            LinearLayout row = M3.row(act);
            row.setPadding(Core.dpi(act, 20), Core.dpi(act, 10), Core.dpi(act, 20), Core.dpi(act, 10));
            TextView tv = M3.text(act, m.name, Theme.T.bodyLarge, Theme.get(act).onSurface);
            row.addView(tv, M3.weight(1));
            row.addView(sw);
            sw.setOnChange(new Core.Call<Boolean>() {
                @Override
                public void on(Boolean value) {
                    StringBuilder sb = new StringBuilder("direct");
                    for (Api.Mirror mm : Api.MIRRORS) {
                        if (mm.template == null) continue;
                        boolean enabled = mm.id.equals(m.id) ? value : pref[0].contains(mm.id);
                        if (enabled) sb.append(',').append(mm.id);
                    }
                    pref[0] = sb.toString();
                    Core.prefs(act).edit().putString("mirror_order", pref[0]).apply();
                }
            });
            row.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    sw.setChecked(!sw.isOn(), true);
                }
            });
            sheet.content.addView(row);
        }
        sheet.show((ViewGroup) page.root);
    }

    private void showTokenSheet() {
        final Widgets.Sheet sheet = Widgets.Sheet.create(act);
        sheet.header("GitHub Token", "填入个人访问令牌后搜索与更新检查不再受限流影响，只需要 public_repo 权限");
        final EditText input = new EditText(act);
        input.setHint("ghp_...");
        input.setSingleLine(true);
        input.setText(Core.prefs(act).getString("gh_token", ""));
        Theme t = Theme.get(act);
        input.setTextColor(t.onSurface);
        input.setHintTextColor(t.onSurfaceVariant);
        input.setBackground(Core.roundRect(t.surfaceContainerHigh, Theme.rS(), act));
        input.setPadding(Core.dpi(act, 14), Core.dpi(act, 12), Core.dpi(act, 14), Core.dpi(act, 12));
        LinearLayout box = M3.column(act);
        box.setPadding(Core.dpi(act, 16), Core.dpi(act, 4), Core.dpi(act, 16), Core.dpi(act, 8));
        box.addView(input);
        LinearLayout btns = M3.row(act);
        btns.setGravity(Gravity.END);
        TextView save = M3.filledButton(act, "保存");
        save.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Core.prefs(act).edit().putString("gh_token", input.getText().toString().trim()).apply();
                Core.Cache.clear();
                sheet.dismiss();
                act.snack("Token 已保存");
                render();
            }
        });
        TextView open = M3.textButton(act, "去获取");
        open.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Installer.openUrl(act, "https://github.com/settings/tokens/new?scopes=public_repo&description=Sumi%20Store");
            }
        });
        btns.addView(open);
        btns.addView(save);
        box.addView(btns);
        sheet.body(box);
        sheet.show((ViewGroup) page.root);
    }

    private void showApiBaseSheet() {
        final Widgets.Sheet sheet = Widgets.Sheet.create(act);
        sheet.header("GitHub API 地址", "可填入反向代理地址，例如 https://gh-proxy.com/https://api.github.com 之类的镜像");
        final EditText input = new EditText(act);
        input.setSingleLine(true);
        input.setText(Core.prefs(act).getString("gh_api_base", "https://api.github.com"));
        Theme t = Theme.get(act);
        input.setTextColor(t.onSurface);
        input.setBackground(Core.roundRect(t.surfaceContainerHigh, Theme.rS(), act));
        input.setPadding(Core.dpi(act, 14), Core.dpi(act, 12), Core.dpi(act, 14), Core.dpi(act, 12));
        LinearLayout box = M3.column(act);
        box.setPadding(Core.dpi(act, 16), Core.dpi(act, 4), Core.dpi(act, 16), Core.dpi(act, 8));
        box.addView(input);
        LinearLayout btns = M3.row(act);
        btns.setGravity(Gravity.END);
        TextView save = M3.filledButton(act, "保存");
        save.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Core.prefs(act).edit().putString("gh_api_base", input.getText().toString().trim()).apply();
                Core.Cache.clear();
                sheet.dismiss();
                act.snack("已保存");
                render();
            }
        });
        btns.addView(save);
        box.addView(btns);
        sheet.body(box);
        sheet.show((ViewGroup) page.root);
    }

    private void confirmClear() {
        final Widgets.Sheet sheet = Widgets.Sheet.create(act);
        sheet.header("清空本地记录？", "收藏、最近浏览、下载历史会被删除，已安装应用记录保留");
        LinearLayout btns = M3.row(act);
        btns.setGravity(Gravity.END);
        btns.setPadding(Core.dpi(act, 16), Core.dpi(act, 8), Core.dpi(act, 16), Core.dpi(act, 8));
        TextView cancel = M3.textButton(act, "取消");
        cancel.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                sheet.dismiss();
            }
        });
        TextView ok = M3.textButton(act, "清空");
        ok.setTextColor(Theme.get(act).error);
        ok.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Core.prefs(act).edit().putString("favorites", "[]")
                        .putString("recents", "[]").putString("download_history", "[]").apply();
                sheet.dismiss();
                act.snack("已清空");
                render();
            }
        });
        btns.addView(cancel);
        btns.addView(ok);
        sheet.body(btns);
        sheet.show((ViewGroup) page.root);
    }

    @Override
    public void onShow() {
        if (body != null) render();
    }

    /** Small recursive delete helper. */
    static final class FileUtils {
        static void deleteRecursive(java.io.File f) {
            if (f == null || !f.exists()) return;
            if (f.isDirectory()) {
                java.io.File[] kids = f.listFiles();
                if (kids != null) for (java.io.File k : kids) deleteRecursive(k);
            }
            //noinspection ResultOfMethodCallIgnored
            f.delete();
        }
    }
}

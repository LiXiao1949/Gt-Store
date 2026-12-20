package app.sumi.store;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowInsetsController;
import android.widget.FrameLayout;

import java.util.ArrayList;
import java.util.List;

/**
 * Single activity shell: bottom navigation, a screen stack and Material 3 transitions
 * (fade-through between tabs, shared axis X for pushes, spring driven).
 */
public class MainActivity extends Activity {

    private FrameLayout root;
    private FrameLayout host;
    private FrameLayout navHost;
    private Widgets.NavBar nav;

    private final Screen[] tabs = new Screen[4];
    private int currentTab = 0;
    private final List<Screen> stack = new ArrayList<>();
    private boolean navVisible = true;
    private boolean transitioning;
    private long lastBackAt;
    private final java.util.ArrayDeque<Runnable> pendingNav = new java.util.ArrayDeque<>();

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Theme.load();
        Images.init(this);
        Notify.init(this);
        if (Installer.statusListener == null) {
            Installer.statusListener = new Core.Call<String>() {
                @Override
                public void on(String value) {
                    Core.post(new Runnable() {
                        @Override
                        public void run() {
                            refreshVisible();
                        }
                    });
                }
            };
        }
        try {
            buildShell();
            requestNotificationPermission();
            present(tab(0), false, 0, false, true);
            applySystemBars();
            Updater.scheduleAutoCheck(this);
        } catch (Throwable t) {
            Core.Logs.e("startup failed: " + t);
            android.widget.TextView tv = new android.widget.TextView(this);
            tv.setText("Sumi Store 启动失败\n\n" + android.util.Log.getStackTraceString(t));
            tv.setTextSize(12);
            tv.setTextIsSelectable(true);
            tv.setPadding(Core.dpi(this, 20), Core.statusBarHeight(this) + Core.dpi(this, 20),
                    Core.dpi(this, 20), Core.dpi(this, 20));
            setContentView(tv);
        }
    }

    // --------------------------------------------------------------- shell ---
    private void buildShell() {
        Theme t = Theme.get(this);
        root = new FrameLayout(this);
        root.setBackgroundColor(t.surface);
        host = new FrameLayout(this);
        host.setClipChildren(false);
        root.addView(host, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        navHost = new FrameLayout(this);
        navHost.setBackgroundColor(t.surfaceContainer);
        nav = new Widgets.NavBar(this,
                new String[]{"home", "search", "grid", "tune"},
                new String[]{"首页", "搜索", "应用库", "设置"}, 0,
                new Core.Call<Integer>() {
                    @Override
                    public void on(Integer index) {
                        selectTab(index, true);
                    }
                });
        FrameLayout.LayoutParams np = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        np.gravity = Gravity.BOTTOM;
        navHost.addView(nav, np);
        if (Build.VERSION.SDK_INT >= 30) {
            navHost.setPadding(0, 0, 0, Core.navBarHeight(this));
        }
        FrameLayout.LayoutParams navLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        navLp.gravity = Gravity.BOTTOM;
        root.addView(navHost, navLp);
        setContentView(root);

        final Runnable padHost = new Runnable() {
            @Override
            public void run() {
                int h = navVisible ? nav.getHeight() : 0;
                if (host.getPaddingBottom() != h) host.setPadding(0, 0, 0, h);
            }
        };
        nav.addOnLayoutChangeListener(new View.OnLayoutChangeListener() {
            @Override
            public void onLayoutChange(View v, int l, int t, int r, int b, int ol, int ot, int or, int ob) {
                padHost.run();
            }
        });
        nav.post(padHost);
    }

    private void requestNotificationPermission() {
        if (Build.VERSION.SDK_INT < 29) {
            try {
                if (checkSelfPermission(android.Manifest.permission.WRITE_EXTERNAL_STORAGE)
                        != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                    requestPermissions(new String[]{android.Manifest.permission.WRITE_EXTERNAL_STORAGE}, 72);
                }
            } catch (Throwable ignored) {
            }
        }
        if (Build.VERSION.SDK_INT < 33) return;
        try {
            if (checkSelfPermission("android.permission.POST_NOTIFICATIONS")
                    != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 71);
            }
        } catch (Throwable ignored) {
        }
    }

    private void applySystemBars() {
        Window w = getWindow();
        w.addFlags(android.view.WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
        w.setStatusBarColor(Color.TRANSPARENT);
        w.setNavigationBarColor(Color.TRANSPARENT);
        View decor = w.getDecorView();
        int flags = View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_STABLE;
        Theme t = Theme.get(this);
        if (!t.dark) {
            flags |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
        }
        decor.setSystemUiVisibility(flags);
        if (Build.VERSION.SDK_INT >= 30) {
            try {
                w.setDecorFitsSystemWindows(false);
                WindowInsetsController c = w.getInsetsController();
                if (c != null) {
                    int appearance = t.dark ? 0 : WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                            | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
                    c.setSystemBarsAppearance(appearance,
                            WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                                    | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS);
                }
            } catch (Throwable ignored) {
            }
        }
        if (Build.VERSION.SDK_INT >= 33) {
            try {
                getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                        android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT,
                        new android.window.OnBackInvokedCallback() {
                            @Override
                            public void onBackInvoked() {
                                handleBack();
                            }
                        });
            } catch (Throwable ignored) {
            }
        }
    }

    // ------------------------------------------------------------ presenting ---
    /**
     * Puts {@code next} on top of the host and animates every other screen away.
     * Reused screens are detached first and stripped of previous transforms, which is
     * what used to crash (duplicate parent) and to leave pages offset.
     */
    /** Runs a navigation action now, or right after the running transition finished. */
    private void runNav(Runnable action) {
        if (transitioning) {
            if (pendingNav.size() < 2) pendingNav.add(action);
            return;
        }
        action.run();
    }

    private void finishTransitionSoon() {
        Core.postDelayed(new Runnable() {
            @Override
            public void run() {
                transitioning = false;
                Runnable next = pendingNav.poll();
                if (next != null) next.run();
            }
        }, Motion.spatialDuration());
    }

    private void present(final Screen next, final boolean axis, final int dir,
                         boolean animate, boolean showNav) {
        final View incoming = next.view();
        if (incoming.getParent() instanceof ViewGroup) {
            ((ViewGroup) incoming.getParent()).removeView(incoming);
        }
        Motion.reset(incoming);

        setNavVisible(showNav);

        if (!animate) {
            host.removeAllViews();
            host.addView(incoming, match());
            next.onShow();
            return;
        }

        if (Widgets.Sheet.top != null) Widgets.Sheet.top.dismiss();
        transitioning = true;
        host.addView(incoming, match());
        if (axis) {
            Motion.sharedAxisInX(incoming, dir);
        } else {
            Motion.fadeThroughIn(incoming);
        }
        for (int i = host.getChildCount() - 1; i >= 0; i--) {
            final View child = host.getChildAt(i);
            if (child == incoming) continue;
            Runnable remove = new Runnable() {
                @Override
                public void run() {
                    if (child.getParent() == host) host.removeView(child);
                    Motion.reset(child);
                }
            };
            if (axis) Motion.sharedAxisOutX(child, dir, remove);
            else Motion.fadeThroughOut(child, remove);
        }
        next.onShow();
        finishTransitionSoon();
    }

    private FrameLayout.LayoutParams match() {
        return new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
    }

    private Screen tab(int index) {
        if (tabs[index] == null) {
            switch (index) {
                case 1:
                    tabs[index] = new SearchScreen(this);
                    break;
                case 2:
                    tabs[index] = new LibraryScreen(this);
                    break;
                case 3:
                    tabs[index] = new SettingsScreen(this);
                    break;
                default:
                    tabs[index] = new HomeScreen(this);
                    break;
            }
        }
        return tabs[index];
    }

    // ---------------------------------------------------------------- tabs ---
    public void selectTab(final int index, final boolean animate) {
        runNav(new Runnable() {
            @Override
            public void run() {
                doSelectTab(index, animate);
            }
        });
    }

    private void doSelectTab(int index, boolean animate) {
        Screen next = tab(index);
        boolean sameTab = index == currentTab && stack.isEmpty();
        if (!stack.isEmpty()) {
            for (Screen s : new ArrayList<>(stack)) {
                if (s.view().getParent() == host) host.removeView(s.view());
                Motion.reset(s.view());
                s.onHide();
            }
            stack.clear();
        }
        if (sameTab) {
            nav.select(index);
            return;
        }
        Screen prev = tabs[currentTab];
        currentTab = index;
        nav.select(index);
        if (prev != null && prev != next && prev.isBuilt()) prev.onHide();
        present(next, false, 0, animate, true);
    }

    // --------------------------------------------------------------- stack ---
    public void push(final Screen screen) {
        if (screen == null) return;
        runNav(new Runnable() {
            @Override
            public void run() {
                doPush(screen);
            }
        });
    }

    private void doPush(Screen screen) {
        Screen current = currentScreen();
        stack.add(screen);
        if (current != null && current != screen) current.onHide();
        present(screen, true, 1, true, false);
    }

    public void pop() {
        runNav(new Runnable() {
            @Override
            public void run() {
                doPop();
            }
        });
    }

    private void doPop() {
        if (stack.isEmpty()) return;
        Screen top = stack.remove(stack.size() - 1);
        top.onHide();
        Screen below = stack.isEmpty() ? tab(currentTab) : stack.get(stack.size() - 1);
        present(below, true, -1, true, stack.isEmpty());
    }

    private void setNavVisible(boolean visible) {
        if (navVisible == visible) return;
        navVisible = visible;
        navHost.animate().cancel();
        navHost.setVisibility(View.VISIBLE);
        navHost.animate()
                .translationY(visible ? 0 : navHost.getHeight() + Core.dp(this, 24))
                .alpha(visible ? 1f : 0f)
                .setDuration(visible ? Motion.spatialDuration() : Motion.effectsDuration())
                .setInterpolator(visible ? Motion.expressiveSpatial() : Motion.effects())
                .withEndAction(new Runnable() {
                    @Override
                    public void run() {
                        if (!navVisible) navHost.setVisibility(View.GONE);
                        host.setPadding(0, 0, 0, navVisible ? nav.getHeight() : 0);
                    }
                }).start();
    }

    // -------------------------------------------------------------- public ---
    public void openRepo(Api.Repo repo) {
        if (repo == null) return;
        Store.pushRecent(repo.key());
        push(new DetailScreen(this, repo));
    }

    public void openDownloads() {
        push(new DownloadsScreen(this));
    }

    public void openLibrary() {
        selectTab(2, true);
    }

    public void snack(String message) {
        Widgets.Snackbar.show(root, message, null, null);
    }

    public void snack(String message, String action, Core.Act act) {
        Widgets.Snackbar.show(root, message, action, act);
    }

    public void reloadTheme() {
        recreate();
    }

    public void refreshVisible() {
        for (Screen s : stack) s.onShow();
        Screen t = tabs[currentTab];
        if (t != null) t.onShow();
    }

    // ---------------------------------------------------------------- back ---
    public void goBack() {
        handleBack();
    }

    private void handleBack() {
        long now = System.currentTimeMillis();
        if (now - lastBackAt < 220) return;
        lastBackAt = now;

        Widgets.Sheet sheet = Widgets.Sheet.top;
        if (sheet != null && sheet.isOpen()) {
            sheet.dismiss();
            return;
        }
        if (transitioning) return;
        if (!stack.isEmpty()) {
            Screen top = stack.get(stack.size() - 1);
            if (top.onBack()) return;
            pop();
            return;
        }
        Screen tab = tabs[currentTab];
        if (tab != null && tab.onBack()) return;
        if (currentTab != 0) {
            selectTab(0, true);
            return;
        }
        finish();
    }

    @Override
    public void onBackPressed() {
        handleBack();
    }

    public Screen currentScreen() {
        return stack.isEmpty() ? tabs[currentTab] : stack.get(stack.size() - 1);
    }

    public Screen[] tabScreens() {
        return tabs;
    }

    // -------------------------------------------------------------- backup ---
    private static final int REQ_SAVE = 41;
    private static final int REQ_OPEN = 42;
    private static final int REQ_TREE = 43;

    public void selectDownloadFolder() {
        try {
            startActivityForResult(Storage.pickFolderIntent(), REQ_TREE);
        } catch (Throwable t) {
            snack("无法打开文件夹选择器");
        }
    }

    public void saveBackup() {
        try {
            Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT);
            i.addCategory(Intent.CATEGORY_OPENABLE);
            i.setType("application/json");
            i.putExtra(Intent.EXTRA_TITLE, "sumi-backup-" + System.currentTimeMillis() + ".json");
            startActivityForResult(i, REQ_SAVE);
        } catch (Throwable t) {
            snack("无法打开文件选择器");
        }
    }

    public void loadBackup() {
        try {
            Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            i.addCategory(Intent.CATEGORY_OPENABLE);
            i.setType("*/*");
            startActivityForResult(i, REQ_OPEN);
        } catch (Throwable t) {
            snack("无法打开文件选择器");
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null || data.getData() == null) return;
        android.net.Uri uri = data.getData();
        try {
            if (requestCode == REQ_TREE) {
                try {
                    getContentResolver().takePersistableUriPermission(uri,
                            Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
                } catch (Throwable ignored) {
                }
                Storage.setCustomTree(this, uri);
                snack("下载位置已更新：" + Storage.currentLabel(this));
                refreshVisible();
            } else if (requestCode == REQ_SAVE) {
                java.io.OutputStream os = getContentResolver().openOutputStream(uri);
                if (os == null) {
                    snack("写入失败");
                    return;
                }
                os.write(Store.backup().getBytes(Core.UTF8));
                os.close();
                snack("备份已导出");
            } else if (requestCode == REQ_OPEN) {
                java.io.InputStream is = getContentResolver().openInputStream(uri);
                if (is == null) {
                    snack("读取失败");
                    return;
                }
                String json = Core.Http.readAll(is);
                String result = Store.restore(json);
                Theme.load();
                snack(result);
                recreate();
            }
        } catch (Throwable t) {
            snack("操作失败：" + t.getMessage());
        }
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        if (intent != null && intent.getData() != null) {
            Core.Logs.d("deep link " + intent.getData());
        }
    }
}

# Gt Store

一个 Material 3 风格的 Android 开源应用商店：聚合 GitHub 与 Codeberg 上「带安装包」的开源项目，在手机里直接浏览、下载、校验签名、安装，并跟踪更新。

<p align="center">
  <a href="https://github.com/LiXiao1949/gt-store/releases/latest/download/Gt-Store-1.0.0.apk">
    <img alt="下载 Gt Store 1.0.0" src="https://img.shields.io/badge/%E4%B8%8B%E8%BD%BD-Gt%20Store%201.0.0-7C6CFF?style=for-the-badge&logo=android&logoColor=white">
  </a>
  <a href="https://github.com/LiXiao1949/gt-store/releases">
    <img alt="Releases" src="https://img.shields.io/badge/%E5%85%A8%E9%83%A8%E7%89%88%E6%9C%AC-Releases-FF6FA5?style=for-the-badge">
  </a>
</p>

## 下载

**直接点这个链接就能下**（手机浏览器打开，下拉通知栏看进度）：

```
https://github.com/LiXiao1949/gt-store/releases/latest/download/Gt-Store-1.0.0.apk
```

| 项 | 值 |
| --- | --- |
| 文件 | `Gt-Store-1.0.0.apk` |
| 体积 | 345,217 字节（约 340 KB） |
| 版本 | 1.0.0 · versionCode 204 |
| 包名 | `app.sumi.store` |
| 系统要求 | Android 6.0 及以上（minSdk 23 / targetSdk 35） |
| 页面 | [Releases · v1.0.0](https://github.com/LiXiao1949/gt-store/releases/tag/v1.0.0) |

安装时系统会提示「未知来源应用」，允许一次即可。

**下载慢或者打不开 GitHub 时**，在链接前面套一个加速前缀（任选其一，不一定长期有效）：

```
https://ghfast.top/https://github.com/LiXiao1949/gt-store/releases/latest/download/Gt-Store-1.0.0.apk
https://gh-proxy.com/https://github.com/LiXiao1949/gt-store/releases/latest/download/Gt-Store-1.0.0.apk
```

**校验安装包没被改过**：

```bash
sha256sum Gt-Store-1.0.0.apk
# 期望：f26073b1b5263b2b84dceab86ba51783df566c11f8888b85cb385b93fe3be27e
```

---

- **版本 1.0.0**（首个正式版）
- 体积约 340 KB · `minSdk 23`（Android 6.0+）· `targetSdk 35`
- 包名 `app.sumi.store` · 版本号 204
- 无广告、无统计、无账号体系；GitHub Token 只保存在本机

---

## 功能

### 发现
- 首页大标题随滚动收进顶栏，趋势卡片横向滑动
- 分类标签：全部 / 工具 / 游戏 / 开发 / 设计
- 「发现应用」列表滚动到底自动加载下一页（触底前 320dp 预取）
- 每张卡片显示头像、星数、简介、**平台标签**（Android / Windows / macOS / Linux / iOS）
- 有更新或正在下载时，首页顶部出现对应横幅

### 搜索
- GitHub / Codeberg 双源切换
- 排序：最热 / 最近更新 / 关注最多
- 热门搜索 + **最近搜索**（最多 10 条、自动去重、点击即搜、可清空）
- 支持直接输入 `owner/repo` 打开仓库

### 应用详情
- 仓库头像、星数、语言、许可、更新时间、归档状态
- 安装 / 更新 / 打开 主按钮，**Star**、收藏、分享、更多
- README 渲染：标题、列表、代码块、表格、图片、链接
- 版本列表：每个 release 的资源文件按 ABI 排序，可单独下载
- 版本说明一键翻译（公共翻译接口，结果缓存）

### 下载与安装
- 多镜像：直连 + ghfast / gh-proxy / moeyy / ghps / 99988866，失败自动切换
- 断点续传、前台服务通知、失败重试、取消
- 下载页进度**原地刷新**，不会闪
- PackageInstaller 会话安装；覆盖安装前做**签名一致性校验**，不一致直接拦下
- 可设置「仅 Wi-Fi 下载」「下载完自动安装」

### 应用库
- 已安装记录、版本对比、「可更新」分组、一键全部更新
- 打开 / 卸载 / 跳转详情
- 收藏列表、最近浏览

### 设置
- 主题：跟随系统 / 浅色 / 深色，6 套强调色，表达性动效开关
- 下载镜像开关、仅 Wi-Fi、自动安装
- 自动更新检查（12 小时，开机恢复）、立即检查
- 版本说明翻译开关
- GitHub Token、GitHub API 地址
- 备份导出 / 导入（JSON，含收藏、记录、设置）
- 运行日志、关于

---

## 界面与动效

界面按 Material 3 规范用原生 View 手写（无 AndroidX / Compose 依赖），动效参照 YunX 的弹簧风格：

| 场景 | 行为 |
| --- | --- |
| 切换底部标签 | Material 3 fade-through：0.96→1 缩放 + 淡入 + 10dp 上浮 |
| 进入 / 返回详情 | shared axis X：44dp 位移 + 0.98 缩放，退场用 emphasized 曲线 |
| 滚动 | 大标题收进顶栏，顶栏底色同步淡入 |
| 底部导航 | 高亮胶囊弹性缩放、图标换色、标签字重切换 |
| 点按 | 卡片 / 按钮 / 芯片 0.96 缩放 + ripple |
| 列表 | 逐项入场（间隔 34ms） |
| 加载 | shimmer 骨架屏 |
| 详情页 | 图标 0.72→1 弹簧弹出、头部上浮、标签内容切换淡入 |
| 弹层 | 自底部弹簧滑入，遮罩淡入 |

所有位移与缩放使用阻尼弹簧插值；透明度与颜色走 Material effects 曲线。

---

## 平台标签是怎么来的

与 Komi Store 的 `assetPlatformOf` 保持一致：**看最新 release 里资源文件的后缀**，而不是猜。

| 文件后缀 | 平台 |
| --- | --- |
| `.apk`（排除 Alpine 包）、`.aab` | Android |
| `.ipa` | iOS |
| `.exe`、`.msi` | Windows |
| `.dmg`、`.pkg` | macOS |
| `.deb`、`.rpm`、`.appimage`、`.snap`、`.flatpakref`、`.pkg.tar.zst` | Linux |

Alpine 的包也用 `.apk` 后缀，但文件名里带 `linux` / `amd64` / `armhf` / `riscv` / `ppc64le` 等标记，会被判为 Linux。

卡片先显示关键词推测的标签，后台解析到真实 release 后就地替换并缓存；解析有进程内次数上限，遇到限流会自动停止。

---

## Star 与收藏的区别

| | Star | 收藏 |
| --- | --- | --- |
| 存哪儿 | GitHub / Codeberg 账号 | 本机 |
| 需要登录 | 是（设置里填 Token） | 否 |
| 效果 | 给仓库加星，星数同步 +1 | 只影响「应用库 → 收藏」列表 |

未登录时点 Star 会提示「未登录 GitHub，登录后才能 Star」，并给出跳转设置的入口；收藏随时可用。

---

## 安装

1. 打开 `GtStore-1.0.0.apk`，允许「安装未知应用」；
2. 首次启动允许通知权限（下载进度、更新提醒用）；
3. 建议进 **设置 → 账号与接口 → GitHub Token** 填一个 `public_repo` 权限的 PAT：
   未登录时 GitHub 搜索与平台解析合计只有 60 次/小时，翻几页就会触发限流。

> 版本号说明：显示版本为 1.0.0，`versionCode` 是 200。`versionCode` 比之前的测试包大，可以直接覆盖安装，不需要先卸载。

### 权限说明

| 权限 | 用途 |
| --- | --- |
| `INTERNET` / `ACCESS_NETWORK_STATE` | 访问 GitHub / Codeberg API、下载安装包 |
| `POST_NOTIFICATIONS` | 下载进度与更新提醒 |
| `FOREGROUND_SERVICE` / `_DATA_SYNC` | 后台下载 |
| `REQUEST_INSTALL_PACKAGES` | 调用系统安装器 |
| `QUERY_ALL_PACKAGES` | 判断应用是否已安装、读取图标与版本 |
| `RECEIVE_BOOT_COMPLETED` | 开机恢复更新检查 |
| `WAKE_LOCK` | 下载时保持唤醒 |

---

## 技术实现

不依赖 Gradle / AGP：整个 APK 在手机端用一套自建流水线产出。

```
aapt2 compile → aapt2 link → javac → d8 → apksig(v1+v2+v3)
```

- `aapt2` 是 Google 官方 x86_64 二进制，通过 `qemu-user` + amd64 运行库在 arm64 上执行，保证清单与 `resources.arsc` 和标准构建完全一致；
- `d8` 来自 r8，`apksig` 负责 V1/V2/V3 签名与校验；
- 图标直接使用原图，不缩放也不裁边：自适应图标把整张图作为背景层、前景留空，系统只按自己的形状裁掉最外圈深色边框；5 档密度图是同一张图加 22% 圆角。

### 自建组件库

`Theme`（6 套强调色 + 明暗双套 tonal 色板）、`M3`（按钮 / 卡片 / 芯片 / 图标按钮）、
`Widgets`（芯片、开关、圆形与线性进度、骨架屏、底部导航、标签栏、弹层、Snackbar、搜索框、分段控件）、
`Motion`（弹簧插值、fade-through、shared axis、按压反馈）。

### 目录

```
assets/app_icon.png          图标源文件
build/src/AndroidManifest.xml 清单源文件（aapt2 编译）
build/src/res/               资源源文件（values / mipmap / xml）
build/aapt_build.py          构建入口
build/binres.py              早期手写二进制资源的实现（不再用于出包）
src/app/sumi/store/          30 个 Java 源文件
```

---

## 已知限制

- 未登录 GitHub 时接口额度只有 60 次/小时，会限制搜索与平台解析；
- 只有 release 中带安装包的项目能直接安装，纯源码仓库只能看 README；
- Star 目前支持 GitHub 与 Codeberg，自建 Gitea 实例的 Star 未适配；
- 版本说明翻译依赖公共翻译接口，长文本首次翻译需要几秒；
- 应用体积很小，未内置图片库与 WebView，README 中的复杂 HTML 会退化为文本。

---

## 作者

- 李晓
- QQ：1640444672
- bilibili：李晓科技
- 反馈 QQ 群：**1106205868**

---

## 更新日志

### 1.0.0 — 首个正式版

- 首页趋势、分类浏览、滚动自动加载、页面内更新/下载横幅
- GitHub / Codeberg 搜索、热门与最近搜索、`owner/repo` 直达
- 仓库详情：README 渲染、版本与资产列表、平台标签
- Star（账号态）与收藏（本地）分离
- 多镜像断点续传下载、前台通知、签名校验、系统安装器
- 应用库：更新检查、批量更新、卸载、最近浏览
- 备份导入导出、运行日志、诊断
- Material 3 界面与弹簧动效；浅色 / 深色 / 6 套强调色 / 表达性动效开关

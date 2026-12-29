# Gt Store

一个 iOS 风格的 Android 开源应用商店：聚合 **GitHub** 与 **Codeberg** 上带发布包的开源项目，在手机里浏览、搜索、下载 APK 并安装。

**2.1.0 起完全重写**：Kotlin + Jetpack Compose，界面采用开源框架 **[Glasmio](https://github.com/NEORUAA/Glasmio)**（Apache-2.0）的 Liquid Glass 材质与 iOS 27 风格控件。

## 功能

- **首页**：热门开源应用推荐（玻璃卡片 + 真实项目头像 + 星标/语言）、分类快捷入口（横向滚动玻璃胶囊）、玻璃胶囊搜索框
- **搜索**：同时支持 GitHub 与 Codeberg（Gitea API），玻璃胶囊搜索框，可随时切换平台
- **详情**：仓库信息、版本列表、README 预览、收藏 / 打开仓库；发布文件列表（APK 与任意附件）；长文件名中间截断，可「展开 / 收起」查看完整名称与大小
- **下载**：后台下载与实时进度、取消 / 重试、下载完自动安装（仅 APK，PackageInstaller）；按扩展名设置 MIME；非 APK 文件不会触发安装
- **应用库**：收藏的仓库（项目头像）、已安装应用（真实应用图标、版本、包名）
- **设置**：
  - 深色模式：跟随系统 / 深色 / 浅色
  - 强调色：云蓝（默认）/ 星紫 / 樱粉 / 暖橙 / 青绿 / 湖青
  - 仅 Wi-Fi 下载、下载完自动安装、**下载非 APK 文件**（默认开启）
  - 下载位置：默认系统 `Download/GtStore`，可通过系统文件选择器自选文件夹（SAF 持久授权）
  - GitHub 访问令牌（可选，提高 API 限额）
  - 关于：玻璃覆盖面板（圆形 Logo、更新内容、Glasmio 致谢）

## 界面

- 整体 iOS 风格，基于 Glasmio 的 `GlasmioTheme`、`GlasmioBackdropHost`、`GlassSurface`、`GlasmioCard`、`GlasmioButton`、`GlasmioTextField`、`GlasmioSwitch` 与 SF Symbols 图标
- 液态玻璃背景宿主 + 随主题变化的彩色渐变壁纸，玻璃面板真实采样背景（模糊、折射、高光）
- 底部导航使用 **Glasmio 原生 `GlasmioNavigationBar`**（液态玻璃胶囊 + 透镜切换动画），5 个标签：首页 / 搜索 / 下载 / 应用库 / 设置
- 分类标签、分节标题、搜索框、关于面板均为玻璃胶囊；长文件名中间截断可展开

## 构建

环境：JDK 21、Android SDK Platform 37.1、Build-Tools 37.0.0、Gradle 9.6。

```bash
gradle :app:assembleRelease     # Gradle 9.6 + JDK 21 + Android SDK 37.1 + Build-Tools 37.0.0
```

主要版本：

- AGP 9.4.1 / Kotlin Compose 插件 2.4.21
- Compose BOM 2026.09.00 / activity-compose 1.13.0
- Glasmio 0.1.7（glasmio-core / glass / ui / scaffold / icons / preference）
- minSdk 31（Android 12+），targetSdk 37

## 开源与致谢

- **[NEORUAA/Glasmio](https://github.com/NEORUAA/Glasmio)** — Apache-2.0，iOS 27 Liquid Glass for Jetpack Compose
- 数据来自 GitHub REST API 与 Codeberg API，内容版权归各仓库作者所有

## 更新日志

### 2.1.3 — 2026-12-29

- 应用库中已安装应用显示真实应用图标（PackageManager，失败回退首字母）
- 设置新增「下载非 APK 文件」开关，默认开启；开启后版本里的所有文件都可下载
- 下载按扩展名设置 MIME 类型；非 APK 文件不会触发自动安装
- 长文件名默认中间截断（MiddleEllipsis），带展开/收起按钮

### 2.1.2 — 2026-12-29

- 分节标题左对齐玻璃胶囊
- 底部导航改用 Glasmio 原生 GlasmioNavigationBar
- 搜索框与关于面板玻璃胶囊化

### 2.1.1 — 2026-12-29

- 热门应用卡片改为液态玻璃风格，左侧显示 GitHub / Codeberg 项目头像（网络加载，失败回退首字母）
- 分类标签改为横向滚动的胶囊，单行显示不再竖排
- 首页搜索框改为胶囊液态玻璃；分类、热门等分节标题用胶囊包裹并居中
- 底部导航加入液态玻璃滑块的弹性动画，支持在导航栏上左右拖动切换
- 关于弹窗加入圆形 Logo，设置作者栏加入圆形头像

### 2.1.0 — 2026-12-29

- 完全重写为 Kotlin + Jetpack Compose
- 接入 Glasmio，全新 iOS 风格液态玻璃界面
- 悬浮胶囊底部导航，选中项大胶囊
- 保留浏览、搜索、详情、下载、安装、收藏、应用库、设置等功能
- 下载位置支持系统 Download 与自选文件夹
- 关于页列出更新内容与 Glasmio 致谢

### 1.1.0

- 下载保存到系统 Download，可自选文件夹
- 默认强调色改为云蓝
- 关于页更新内容

### 1.0.0

- 首个正式版（纯 Java 自绘界面，已归档到 `legacy-java` 分支）

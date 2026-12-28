# MatchdaySiu Android

[简体中文](README.md) | [English](README_EN.md)

[![Platform](https://img.shields.io/badge/Platform-Android%208.0%2B-green)](https://github.com/FakeCarinoS/MatchdaySiu-Android)
[![Language](https://img.shields.io/badge/Language-Kotlin-blue)](https://github.com/FakeCarinoS/MatchdaySiu-Android)
[![UI](https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4)](https://github.com/FakeCarinoS/MatchdaySiu-Android)
[![License](https://img.shields.io/badge/License-Apache%202.0-lightgrey)](LICENSE)

MatchdaySiu 的 Android 版本，使用 **Kotlin + Jetpack Compose** 原生实现，作为 HarmonyOS（ArkTS + ArkUI）版本的独立移植工程维护。

> 当前已对齐 HarmonyOS 版全部主要页面与能力：主页、赛程日历、排名、阵容、主队数据、主队信息、动态、我的与设置中心，含联网刷新、本地缓存、系统日历提醒、`.ics` 导出与中英双语。

## 姊妹项目 · HarmonyOS 版

**[MatchdaySiu（HarmonyOS 版）](https://github.com/FakeCarinoS/MatchdaySiu)** —— 使用 **ArkTS + ArkUI** 原生开发的 HarmonyOS 26（API 26）版本，本项目是其独立 Android 移植工程。

两端共享同一份 2026/27 赛季数据快照（五大联赛 + 英冠 + 欧冠 2448 场、120 支球队），功能互相对齐：全量赛程与积分榜、主队阵容与球员资料、主队数据、俱乐部信息、主队动态、探索（球员/教练/俱乐部）、中英双语、联网刷新与本地缓存、`.ics` 导出等；HarmonyOS 端另提供桌面服务卡片、实况窗（Live View）与系统级提醒。

## 已实现

- **数据层**：直接读取与 HarmonyOS 版相同的内嵌 2026/27 赛季 JSON 快照（2448 场五大联赛 + 英冠 + 欧冠、积分榜、队徽与联赛标志），完全离线可用；联网时通过 ESPN / 镜像源增量刷新并写入本地缓存
- **主页**：主队信息头部、下一场比赛（倒计时 / 日历 / 讲解 / 复制）、最近战报、积分榜、射手榜、阵容卡与可编辑快捷入口
- **赛程日历**：列表 / 月历双视图、日期分组与吸顶筛选、联赛 / 状态 / 焦点 / 月份 / 关键词筛选、收藏（左滑或长按）、比赛详情与事件时间线、`.ics` 导出
- **排名**：七项赛事积分榜切换（含英冠升级/附加赛/降级分区），主队行高亮与分区图例
- **探索**：球员 / 教练 / 俱乐部的别名与模糊搜索、筛选排序、详情、对比、改名与关注
- **阵容**：球场站位图（常规首发 / 上一场首发）、球员卡片与替补席
- **主队数据 / 主队信息 / 动态**：积分榜、榜单、转会、俱乐部资料与荣誉、新闻列表与收藏
- **我的**：头像与昵称、关注球队、收藏比赛与动态、设置入口
- **设置中心**：主题与语言、字号、壁纸与主队、磨砂与材质、通知与提醒、底栏、数据更新与数据源、缓存与导出、重置与关于
- **系统能力**：联网刷新与 Restore 缓存、开赛 / 比分 / 新闻通知、免打扰、系统日历写入提醒、`.ics` 导出
- **适配**：三档断点（手机 / 中等 / 扩展屏），宽屏侧边栏布局与悬浮底栏，沉浸式状态栏 / 导航栏，中英双语

## 技术栈

| 项目 | 说明 |
|---|---|
| 语言 | Kotlin 2.3.21 |
| UI | Jetpack Compose（BOM 2026.05.01）+ Material 3 |
| 构建 | Gradle 8.14.3 + Android Gradle Plugin 8.13.2 |
| 图片加载 | Coil 3.5.0（Compose + OkHttp） |
| 最低版本 | Android 8.0（API 26） |
| 目标版本 | Android 16（API 36） |
| 应用包名 | `com.fctools.matchdaysiu` |

## 项目结构

```text
MatchdaySiu-Android/
├── app/src/main/
│   ├── assets/
│   │   ├── data/            # 内嵌赛季 JSON 快照（与 HarmonyOS 版同源）
│   │   ├── logos/           # 120 支球队队徽
│   │   ├── logos_small/     # 小尺寸队徽
│   │   └── leagues/         # 联赛标志
│   ├── java/com/fctools/matchdaysiu/
│   │   ├── MainActivity.kt
│   │   ├── data/            # 数据模型与 JSON 解析仓库
│   │   └── ui/              # 主题、通用组件与各页面
│   └── res/                 # 字符串、主题、图标资源
├── gradle/                  # Gradle Wrapper
└── build.gradle.kts
```

## 环境要求

- JDK 17
- Android SDK：`platforms;android-36`、`build-tools;35.0.0`、`platform-tools`
- Android Studio（可选，用于模拟器 / 真机调试）或命令行 Gradle

## 构建

首次构建前确保 `local.properties` 指向本机 Android SDK（Android Studio 会自动生成）：

```properties
sdk.dir=C\:\\Users\\<your-name>\\AppData\\Local\\Android\\Sdk
```

然后执行：

```bash
./gradlew assembleDebug
```

Windows：

```powershell
.\gradlew.bat assembleDebug
```

产物位于 `app/build/outputs/apk/debug/app-debug.apk`。

连接 Android 设备后可直接安装：

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## 后续计划

- [x] 主队阵容（球场站位图与球员资料）
- [x] 主队数据 / 主队信息 / 主队动态
- [x] 设置中心（中英双语、主题、主队切换、背景图、`.ics` 导出）
- [x] 系统日历与比赛提醒
- [x] ESPN 联网刷新与本地缓存
- [x] 中英文完整国际化与平板 / 横屏适配
- [ ] 持续跟随 HarmonyOS 版交互细节与新特性

## 数据来源与声明

- 内嵌数据与资源来自 [MatchdaySiu](https://github.com/FakeCarinoS/MatchdaySiu)（HarmonyOS 版），数据原始来源为 ESPN 公开页面 / 接口。
- 球队名称、队徽、联赛标志、球员照片与新闻内容版权归 ESPN、各俱乐部、联赛及相关权利人所有，本项目仅用于学习与个人使用。
- 界面与交互设计参考自 [HyperPML](https://github.com/HyperPML) 的 [MatchdaySiuuu](https://github.com/HyperPML/MatchdaySiuuu)（HTML 版），感谢原作者。

## 许可证

本项目基于 [Apache License 2.0](LICENSE) 开源。

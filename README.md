# MatchdaySiu Android

[简体中文](README.md) | [English](README_EN.md)

[![Platform](https://img.shields.io/badge/Platform-Android%208.0%2B-green)](https://github.com/FakeCarinoS/MatchdaySiu-Android)
[![Language](https://img.shields.io/badge/Language-Kotlin-blue)](https://github.com/FakeCarinoS/MatchdaySiu-Android)
[![UI](https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4)](https://github.com/FakeCarinoS/MatchdaySiu-Android)
[![License](https://img.shields.io/badge/License-Apache%202.0-lightgrey)](LICENSE)

MatchdaySiu 的 Android 版本，使用 **Kotlin + Jetpack Compose** 原生实现，作为 HarmonyOS（ArkTS + ArkUI）版本的独立移植工程维护。

> 当前处于第一阶段：工程骨架、数据层、构建流程已跑通，已实现「主页 / 赛程 / 排名」三个核心页面；阵容、数据、俱乐部、动态、设置等页面正在逐步移植中。

## 已实现

- **数据层**：直接读取与 HarmonyOS 版相同的内嵌 2026/27 赛季 JSON 快照（1896 场五大联赛 + 欧冠、积分榜、队徽与联赛标志），完全离线可用
- **主页**：主队信息头部、下一场比赛、最近战报、快捷入口
- **赛程**：完整赛程列表，支持「全部 / 未开赛 / 已结束」筛选
- **排名**：六项赛事积分榜切换，主队行高亮
- **主题**：Material 3 浅色 / 深色主题，跟随系统
- **底部导航**：主页 / 赛程 / 排名 / 动态 / 我的（后两项为占位，后续补齐）

## 技术栈

| 项目 | 说明 |
|---|---|
| 语言 | Kotlin 2.0.21 |
| UI | Jetpack Compose + Material 3 |
| 构建 | Gradle 8.9 + Android Gradle Plugin 8.7.3 |
| 最低版本 | Android 8.0（API 26） |
| 目标版本 | Android 15（API 35） |
| 应用包名 | `com.fctools.matchdaysiu` |

## 项目结构

```text
MatchdaySiu-Android/
├── app/src/main/
│   ├── assets/
│   │   ├── data/            # 内嵌赛季 JSON 快照（与 HarmonyOS 版同源）
│   │   ├── logos/           # 111 支球队队徽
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
- Android SDK：`platforms;android-35`、`build-tools;35.0.0`、`platform-tools`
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

- [ ] 主队阵容（球场站位图与球员资料）
- [ ] 主队数据 / 主队信息 / 主队动态
- [ ] 设置中心（中英双语、主题、主队切换、背景图、`.ics` 导出）
- [ ] 系统日历与比赛提醒
- [ ] ESPN 联网刷新与本地缓存
- [ ] 中英文完整国际化与平板 / 横屏适配

## 数据来源与声明

- 内嵌数据与资源来自 [MatchdaySiu](https://github.com/FakeCarinoS/MatchdaySiu)（HarmonyOS 版），数据原始来源为 ESPN 公开页面 / 接口。
- 球队名称、队徽、联赛标志、球员照片与新闻内容版权归 ESPN、各俱乐部、联赛及相关权利人所有，本项目仅用于学习与个人使用。
- 界面与交互设计参考自 [HyperPML](https://github.com/HyperPML) 的 [MatchdaySiuuu](https://github.com/HyperPML/MatchdaySiuuu)（HTML 版），感谢原作者。

## 许可证

本项目基于 [Apache License 2.0](LICENSE) 开源。

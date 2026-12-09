# 🤖 vLLM 学习助手 · Android APK 获取指南

## 为什么不能直接给你 .apk 文件？

编译 APK 需要 Android SDK 的 `aapt2`（资源编译器），它只发布在 Google Maven（dl.google.com）。本机实测：dl.google.com / dl.google.cn / 各国内镜像均不可达或 404，所以**这台电脑上无法现场编译出 APK**。

**已为你配好两条获取 APK 的路**，任选其一：

---

## 🚀 路线 A：GitHub Actions 云端自动构建（推荐，约 5 分钟，无需装任何软件）

1. 打开 [github.com/new](https://github.com/new) 新建仓库（Public，随意取名如 `vllm-tutor-apk`）
2. 把本目录（`android/`）里的**全部内容**上传为仓库根目录：
   - 网页端直接把 `android/` 文件夹**拖拽**到上传页即可（含隐藏的 `.github` 文件夹，macOS 拖拽会自动带上）
   - 关键结构：仓库根下要有 `.github/workflows/build-apk.yml`、`settings.gradle`、`app/`
3. 打开仓库的 **Actions** 标签页 → 等待 "Build APK" 工作流跑完（约 2–3 分钟，绿勾）
4. 进入该次运行 → 底部 **Artifacts** → 下载 `vLLM学习助手-APK`（zip 内含 `app-debug.apk`）
5. 把 apk 传到手机 → 点击安装（允许"未知来源"即可）
6. 以后更新内容：改 `app/src/main/assets/vllm-tutor.html` 或在 App 设置里填内容源 URL 远程刷新（见下）

> 调试签名由 AGP 自动生成，自装自用完全没问题；要上架商店需改 release 签名。

## 💻 路线 B：本地构建（需要 Android Studio）

1. 安装 [Android Studio](https://developer.android.com/studio)（或确保 `ANDROID_HOME` 指向 SDK，且 JDK 17 可用）
2. 用 Android Studio 打开本目录 → 等 Gradle Sync 完成
3. 菜单 **Build → Build Bundle(s)/APK(s) → Build APK(s)** → 产物在 `app/build/outputs/apk/debug/app-debug.apk`

或命令行：`gradle assembleDebug`（本目录也有 `build-apk-local.sh` 一键脚本，供装好 SDK 后使用）。

---

## 📱 安装兼容性

| 机型 | 能否安装本 APK |
|---|---|
| 各品牌安卓手机（Android 5.0+） | ✅ |
| HarmonyOS 2.x / 3.x / 4.x（安卓双框架，如 Mate 40/50、P50、nova 等） | ✅ |
| **HarmonyOS NEXT 5.0+** 原生机型（Mate 60/70、Pura 70 等出厂即原生鸿蒙） | ❌ 请改用 `harmonyos/VllmTutor/` 工程构建 HAP |

## 🔄 App 内远程更新内容

与鸿蒙版/网页版同一套机制：App 打开 → 右上角 ⚙️ → 填内容源 URL（GitHub raw 的 `content.json`）→ 检查更新。`content.json` 已在本工作区根目录生成（v2026.12.09）。

## 文件结构

```
android/                    ← 整个文件夹 = 一个 GitHub 仓库的内容
├─ .github/workflows/build-apk.yml   ← 云端自动构建工作流
├─ settings.gradle / build.gradle / gradle.properties
├─ build-apk-local.sh                ← 本地一键构建脚本（需先装 SDK）
└─ app/
   ├─ build.gradle
   └─ src/main/
      ├─ AndroidManifest.xml
      ├─ java/com/example/vllmtutor/MainActivity.java   ← WebView 壳（无第三方依赖）
      ├─ assets/vllm-tutor.html                          ← 离线学习应用本体
      └─ res/（strings / mipmap 图标）
```

# 如何获得可安装的 APK

> 说明：APK 需要用 Android 工具链编译。受当前运行环境限制（单条命令最长 45 秒、后台进程不持续、内存 2.8G），无法在这里直接跑完一次完整的 Android 构建，因此为你准备了两种可靠的出包方式。任选其一即可。

## 方式一：用 GitHub Actions 云端自动出包（推荐，无需装任何东西）

项目里已内置流水线 `.github/workflows/build-apk.yml`，推送代码后会自动编译并产出 APK。

1. 在 GitHub 网页 Fork 原项目，得到 `你的用户名/LearnHelper`。
2. 把本地 `LearnHelper/` 推到你的 fork：
   ```bash
   cd LearnHelper
   git init
   git add -A
   git commit -m "支持 docx/txt 题库导入 + CI 自动出包"
   git remote add origin https://github.com/你的用户名/LearnHelper.git
   git branch -M main
   git push -u origin main
   ```
3. 打开你的仓库 → 顶部 **Actions** 标签 → 选中 **Build APK** 这次运行 → 等几分钟变绿。
4. 在该运行页面底部 **Artifacts** 里下载 `LearnHelper-debug-apk`，解压即得 `app-debug.apk`。
   - 进阶：若推送一个 tag（如 `git tag v1.02 && git push origin v1.02`），APK 会自动发布到仓库的 **Releases**，可直接下载。

## 方式二：本地用 Android Studio 出包

1. 安装 [Android Studio](https://developer.android.com/studio)（自带 JDK 与 SDK）。
2. 打开 `LearnHelper/` 项目，等待 Gradle 同步完成。
3. 菜单 **Build → Build App Bundle(s) / APK(s) → Build APK(s)**。
4. 完成后点提示里的 **locate**，得到：
   `app/build/outputs/apk/debug/app-debug.apk`

或命令行（已装 JDK17 + Android SDK 时）：
```bash
cd LearnHelper
./gradlew :app:assembleDebug
# 产物：app/build/outputs/apk/debug/app-debug.apk
```

## 安装到手机
- 这是 **debug 版 APK**，已用调试签名，可直接安装。
- 把 `app-debug.apk` 传到安卓手机，点击安装；首次需在系统设置里允许「安装未知来源应用」。

## 关于签名
debug APK 适合自己测试使用。若要长期使用或分发，建议生成正式签名的 release 包（Android Studio：Build → Generate Signed Bundle / APK，按向导创建 keystore）。需要的话我可以再帮你把 release 签名配置加到 `build.gradle.kts` 里。

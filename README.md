<p align="center">
  <img src="app_icon.png" width="128" height="128" alt="LearnHelper Icon">
</p>

<h1 align="center">LearnHelper - 刷题助手</h1>

<p align="center">一款 Android 刷题应用，支持多题库管理、智能刷题、AI 答疑和刷题分析。</p>

---

> [!NOTE]
> **本仓库是 [qyn1126/LearnHelper](https://github.com/qyn1126/LearnHelper) 的二次开发分支。**
> 在上游基础上增加了 **Word/文本题库导入**、**题目目录跳转**、**顺序刷题修复**、**移除内置题库**，并配置了 **GitHub Actions 自动打包 APK**。详见下方「本分支改动」。

## 本分支改动

相比上游 [qyn1126/LearnHelper](https://github.com/qyn1126/LearnHelper)，本分支做了以下改进：

| 改动 | 说明 |
|------|------|
| 📄 **Word/文本题库导入** | 除 JSON 外，新增支持直接导入 `.docx` 和 `.txt` 结构化题库（单选/多选/判断题自动识别），导入时按内容自动判别格式 |
| 🔢 **顺序刷题修复** | 「顺序」模式改为按**导入顺序**（文档原始顺序）从第 1 题开始，不再被标签字母序打乱 |
| 📑 **题目目录跳转** | 刷题页和错题复习页新增「目录」按钮：可搜索（题号/关键词）、输入序号直接跳转、浏览全部题目并一键跳转 |
| 🎯 **判断题定向练习** | 刷题页可选择全部判断题，也可分别只练标准答案为「正确」或「错误」的判断题 |
| 🗑️ **移除内置题库** | 删除了预装的「系统架构设计师」题库，应用初始为空，由用户自行导入 |
| ⚙️ **GitHub Actions 自动构建** | 推送代码自动云端编译 APK，无需本地 Android 环境；推送版本 tag 自动发布到 Releases |
| 🔧 **CI 维护** | Actions 全部升级到最新版，消除 Node.js 弃用警告 |

## 功能特性

### 刷题模式
- **顺序/随机刷题** — 顺序模式按导入顺序从第 1 题开始；随机模式基于持久化种子，关闭 App 重开进度不丢失
- **题目目录** — 顶栏「目录」按钮，支持序号跳转、题号/关键词搜索、全题列表一键跳转（刷题页与错题复习页均可用）
- **判断题筛选** — 可选择全部判断题，或只练标准答案为「正确」/「错误」的判断题
- **背诵模式** — 直接展示正确答案和解析，适合快速复习
- **单选/多选/判断** — 自动识别题型，多选题需确认后提交，判断题以「正确/错误」呈现
- **题库切换** — 顶部下拉快速切换题库，多题库时支持混合模式
- **结束统计** — 随时结束刷题，查看正确率和答题详情

### 错题本
- 答错自动收录，复习模式下答对自动移除
- 展开查看选项、答案、解析
- 支持编辑、删除、问 AI、一键复习

### AI 答疑
- 接入 OpenAI 兼容 API（支持所有主流大模型）
- **流式输出** — 逐字显示，输出完成后渲染 Markdown
- 聊天记录按题目持久化保存
- 可将 AI 回答设为题目解析

### 刷题分析
- 结束刷题后展示正确率、正确/错误题目列表
- **AI 智能分析** — 流式生成总体评价、薄弱知识点、错误原因分析、学习建议

### 题库管理
- **多题库** — 导入题库文件，支持多个题库并存（应用初始为空，需自行导入）
- **多格式导入** — 支持 Word(`.docx`)、文本(`.txt`)、JSON(`.json`)，导入时自动识别
- **题库内浏览** — 搜索、编辑、删除、新增题目
- **导入/导出** — 导入外部题库，导出任意题库为 JSON
- **题目编辑** — 完整编辑器，支持标签、题号、题型、动态选项增删、答案、解析
- 刷题页面也可直接编辑/删除当前题目

### 大模型配置
- **多配置管理** — 添加多个大模型配置，随时切换
- **提供商模板** — 内置 OpenAI、Claude、Gemini、阿里云百炼、腾讯混元、DeepSeek、Grok、硅基流动、零一万物、Moonshot、智谱 AI 等模板，一键填充
- **参数调节** — 每个配置可设置 max_tokens、temperature、top_p 默认值
- **提示词管理** — 自定义答疑和分析提示词，支持参数覆盖（优先级高于配置默认值）
- **Token 统计** — 按 API 地址 + 模型名分组统计输入/输出/缓存 Token 消耗

## 题库导入格式

应用支持三种格式，导入时**按内容自动识别**，无需手动指定。

### 一、Word / 文本格式（`.docx` / `.txt`）

按行书写，题型标记独立成行，对其后的题目生效：

```
单选题
1、本机构应当建立健全并落实生产安全事故隐患排查治理制度，及时（）。
A、整改
B、消除隐患
C、报告
D、发现并消除事故隐患
答案：D
归属条线及标识：安全保卫部-安全管理

多选题
2、安全保卫考核应坚持（）的原则。
A、预防为主、防治结合
B、突出重点、保障安全
C、谁主管、谁负责
答案：ABC
归属条线及标识：安全保卫部-安全管理

判断题
3、本机构设立安全保卫部，专职负责安全保卫工作。
答案：正确
归属条线及标识：安全保卫部-安全管理
```

**规则说明：**

| 元素 | 写法 | 说明 |
|------|------|------|
| 题型标记 | `单选题` / `多选题` / `判断题` | 独立成行，作用于其后的题目，直到下一个标记 |
| 题目 | `数字、题干` | 如 `1、题干内容（）。`，数字为题号 |
| 选项 | `字母、选项内容` | 如 `A、整改`；判断题无需选项 |
| 答案 | `答案：X` | 单选如 `答案：D`；多选连写 `答案：ABE`；判断题 `答案：正确` 或 `答案：错误` |
| 分类标签 | `归属条线及标识：xxx` | 作为题目的分类标签（tag） |

> 判断题会**自动转换为单选题**（A=正确、B=错误），无需额外处理。

### 二、JSON 格式（`.json`）

```json
[
  {
    "tag": "计算机网络",
    "number": 1,
    "question": "在 OSI 参考模型中，负责数据加密/解密的是（ ）。",
    "options": { "A": "应用层", "B": "表示层", "C": "会话层", "D": "传输层" },
    "answer": "B",
    "type": "single",
    "explanation": "表示层负责数据格式转换、加密解密、压缩解压缩等功能。"
  },
  {
    "tag": "数据库",
    "number": 2,
    "question": "以下属于非关系型数据库的有（ ）。",
    "options": { "A": "MySQL", "B": "MongoDB", "C": "Redis", "D": "Oracle" },
    "answer": "BC",
    "type": "multi",
    "explanation": "MongoDB 是文档型数据库，Redis 是键值对数据库。"
  }
]
```

| 字段 | 必填 | 说明 |
|------|------|------|
| tag | 否 | 标签/分类 |
| number | 否 | 题号 |
| question | 是 | 题目内容 |
| options | 是 | 选项，如 `{"A": "...", "B": "..."}` |
| answer | 是 | 答案，单选 `"B"`，多选 `"BC"` |
| type | 否 | `"single"` 或 `"multi"`，默认单选 |
| explanation | 否 | 解析 |

> App 内「导出示例题库」可获取完整 JSON 示例文件作为参考。

## 获取 APK

### 方式一：GitHub Actions 云端构建（无需本地环境）

本仓库已内置 `.github/workflows/build-apk.yml`，自动编译 APK：

- **每次推送到 main**：在对应 Actions 运行页的 **Artifacts** 下载（zip 压缩包，解压得 apk）
- **推送版本 tag**：自动发布到 **Releases**，可直接下载 `app-debug.apk`

```bash
# 发布一个版本到 Releases
git tag v1.0.0
git push origin v1.0.0
```

### 方式二：本地构建

使用 Android Studio 打开项目，Sync Gradle 后：
- 菜单 **Build → Build App Bundle(s) / APK(s) → Build APK(s)**

或命令行（需 JDK 17 + Android SDK）：

```bash
./gradlew :app:assembleDebug
# 产物：app/build/outputs/apk/debug/app-debug.apk
```

> 产出为 debug 版 APK，已用调试签名，可直接安装（首次需在手机设置中允许「安装未知来源应用」）。

## 技术栈

- Kotlin + Jetpack Compose + Material3
- Room (SQLite) + KSP
- OkHttp (SSE 流式请求)
- Gson
- `.docx` 解析：基于 Android 内置 `ZipInputStream` 提取，无第三方重依赖

## 构建环境

- minSdk: 24
- targetSdk: 36
- Kotlin: 2.0.21
- AGP: 8.13.2
- JDK: 17

## 截图
![15e2b1176fcc401d74c60b0ebc8c1dea.jpg](image/15e2b1176fcc401d74c60b0ebc8c1dea.jpg)
![1c96732ac9294ad4091522b2cbe1ac21.jpg](image/1c96732ac9294ad4091522b2cbe1ac21.jpg)
![7bed0dbd5895a58f72cf716b450b60ba.jpg](image/7bed0dbd5895a58f72cf716b450b60ba.jpg)
![11468c6c7a6e37efd0812da4732e7a83.jpg](image/11468c6c7a6e37efd0812da4732e7a83.jpg)
![37514fa85b7bfddf93ac7afe76b1add8.jpg](image/37514fa85b7bfddf93ac7afe76b1add8.jpg)
![c7dcecaeb03e1c1d9ff0c3ba1be0b1ab.jpg](image/c7dcecaeb03e1c1d9ff0c3ba1be0b1ab.jpg)

## 致谢

本项目基于 [qyn1126/LearnHelper](https://github.com/qyn1126/LearnHelper) 二次开发，感谢原作者的开源贡献。

## License

[Apache License 2.0](LICENSE)

# 如何发布 APK 到 Releases

## 当前策略
- 每次推送到 main 分支：Actions 自动构建，APK 在 **Artifacts** 里（需下载压缩包解压）。
- 推送 **tag**（版本标签）：Actions 自动构建 + 把 APK 发布到 **Releases**（可直接下载 `.apk` 文件，无需解压）。

## 如何推 tag 触发 Release

假设你刚完成一轮改动并提交推送，想把这个版本发布到 Releases：

```bash
cd "C:\Users\admin\Claude\Projects\刷题\LearnHelper"

# 1. 确保代码已提交并推送
git add -A
git commit -m "你的改动说明"
git push

# 2. 打一个版本 tag（版本号自己定，如 v1.03, v1.1.0 等）
git tag v1.03

# 3. 推送这个 tag
git push origin v1.03
```

推送 tag 后，到仓库的 **Actions** 标签等构建变绿，然后在 **Releases** 页就能看到新版本，点击直接下载 `app-debug.apk`。

## tag 命名建议
- 遵循语义化版本：`v主版本.次版本.修订号`，如 `v1.0.0`、`v1.2.1`
- 或简单递增：`v1.02`、`v1.03` ...
- tag 一旦推送就是永久的（删除需特殊操作），所以推前确认代码无误

## 如果推错了 tag 想删除

```bash
# 删除本地 tag
git tag -d v1.03

# 删除远端 tag
git push origin :refs/tags/v1.03
```

## 其它说明
- Artifacts 和 Releases 的 APK 内容相同，只是下载方式不同（Artifacts 是 zip、Releases 是裸 apk）。
- 如果以后想改成「每次推送都自动发 Release」，告诉我一声，我改一下流水线即可。

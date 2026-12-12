# 微博极速版液态玻璃 · WeiboLiteLG

为 Android 微博极速版的首页、探索、消息和我的四个标签添加悬浮玻璃底栏。支持按住放大、横向拖动、松手吸附和切页回弹。原有图标、文字、点击事件和未读角标由微博绘制和处理。

[下载 v1.0.0 测试版 APK](https://github.com/mikoto0418/WeiboLite-LiquidGlass/releases/tag/v1.0.0) · [反馈兼容性问题](https://github.com/mikoto0418/WeiboLite-LiquidGlass/issues)

## 预览

下图来自雷电 14 上的模块设置页，使用与宿主相同的玻璃和液滴渲染代码。山景、示例图标和角标由预览页绘制。微博实际页面会显示当前信息流背景，标签文字沿用宿主的显示状态。

<p>
  <img src="screenshots/light.png" width="24%" alt="跟随系统，浅色预览">
  <img src="screenshots/drag.png" width="24%" alt="从首页向探索拖动">
  <img src="screenshots/dark.png" width="24%" alt="深色预览">
  <img src="screenshots/pressed.png" width="24%" alt="深色按压放大">
</p>

## 安装

1. 使用支持 libxposed API 102 的框架，例如 [Vector 2.2](https://github.com/JingMatrix/Vector/releases/tag/v2.2)。完整透镜效果需要 Android 13 或更高版本及硬件加速，Android 12 支持 GPU 模糊，旧系统使用半透明底色。
2. 安装 WeiboLiteLG APK。打开模块即可离线试用底栏。要让微博生效，在框架中启用模块，作用域仅勾选微博极速版 `com.sina.weibolite`。
3. 首次启用后强行停止微博极速版，再重新打开。回到主界面查看效果。首次使用协议页、登录页和详情页没有主底栏。
4. 在设置页调整参数，切回微博主界面时读取新配置。若需恢复原生底栏，禁用模块后强行停止并重开微博极速版。

| 参数 | 默认值 | 范围 |
| --- | ---: | --- |
| 底部距离 | 24 dp | 0–48 dp |
| 额外高度 | 12 dp | 0–24 dp |
| 两侧边距 | 30 dp | 0–48 dp，宽屏时底栏最多 432 dp |
| 背景模糊 | 4 dp | 1–16 dp |
| 主题 | 跟随系统 | 跟随系统、浅色、深色 |

模块包名为 `io.github.mikoto0418.weibolitelg`。设置通过只读 ContentProvider 提供给宿主，公开内容只有表中五个显示参数。模块未申请网络或存储权限。

## 适配和验证范围

目标为微博极速版 13.0.4（6710）。通过该版本的布局和调用关系确认 `MainFragmentActivity`、`tab_container` 和 `tab_bottom_widget`。安装时检查四个图标及配套标签，布局不匹配或第五个入口可见时跳过。玻璃层只采样页面容器。拖动松手后调用原生图标的点击方法，选中状态取自原生视图。

| 检查 | 结果 |
| --- | --- |
| 雷电 14、Android 14、1080 × 2160 | 预览页完成深浅色、拖拽放大、松手回弹、四项数值调节和恢复默认测试 |
| LSPatch 1.2 内置 Vector 运行时 + 微博极速版 13.0.4 本地测试副本 | 已确认模块入口加载，运行到首次隐私确认页。登录后的实际信息流与账号场景尚未验证 |
| 同一运行时 + 按 APK 布局重建的离线测试页 | 已验证四栏挂载、原生点击、反向拖拽、角标、隐藏与恢复、参数跨进程更新、发布按钮与列表底部留白、五栏跳过 |
| 构建产物 | 通过 zipalign 和 APK v2/v3 签名校验 |

系统级 LSPosed、其他系统版本与厂商 ROM 尚待实机验证。反馈时请附 Android、框架和微博极速版版本，以及日志中 `WeiboLiteLG` 相关行。

## 构建

使用 JDK 21、Python 3.10+、Android SDK Platform 35 和 Build Tools 35.0.0，配置 `ANDROID_HOME` 并将 JDK 放入 PATH。项目沿用上游的 Android SDK 命令行构建方式。

```sh
python build.py
```

脚本从 Maven Central 获取 libxposed API 102.0.0 并校验 SHA-256，仅用于编译。首次构建在用户目录的 `.android/weibolitelg/` 生成本地签名材料。请在仓库外妥善保管，后续覆盖安装需要同一签名。输出为 `dist/WeiboLiteLG-v1.0.0.apk`。

## 来源与许可

基于 [lengroo/pdd-LiquidGlass v1.0.24](https://github.com/lengroo/pdd-LiquidGlass/tree/5aa6e7c798365da1bcd123d55eb4267de6647ec3) 二次开发，复用 [liuran001/WeChat-LiquidGlass](https://github.com/liuran001/WeChat-LiquidGlass) 的渲染和动画实现。重新实现微博宿主适配、扁平标签合成、设置和预览页。项目采用 [MIT](LICENSE)，保留上游版权声明。透镜着色器包含来自 [Kyant0/AndroidLiquidGlass](https://github.com/Kyant0/AndroidLiquidGlass) 的 [Apache-2.0](Apache-2.0.txt) 授权部分。详见 [NOTICE](NOTICE)。

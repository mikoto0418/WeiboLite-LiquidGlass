# 液态玻璃底栏 · 微博极速版、淘宝、京东

按住当前标签放大，横向拖动后松手切页。三个模块可独立安装，分别保存样式。客户端继续处理图标、文字、角标和点击事件。

| 客户端 | 模块下载 · 测试版 | 框架作用域（仅选这一项） | 模块包名 |
| --- | --- | --- | --- |
| 淘宝 10.70.10 | [TaobaoLG.apk](https://github.com/mikoto0418/WeiboLite-LiquidGlass/releases/download/shopping-v1.0.0/TaobaoLG-v1.0.0.apk) | `com.taobao.taobao` | `io.github.mikoto0418.taobaolg` |
| 京东 16.2.50 | [JDLG v1.0.2](https://github.com/mikoto0418/WeiboLite-LiquidGlass/releases/download/jd-v1.0.2/JDLG-v1.0.2.apk) | `com.jingdong.app.mall` | `io.github.mikoto0418.jdlg` |
| 微博极速版 13.0.4 | [WeiboLiteLG 发布页](https://github.com/mikoto0418/WeiboLite-LiquidGlass/releases/tag/v1.0.0) | `com.sina.weibolite` | `io.github.mikoto0418.weibolitelg` |

[京东 v1.0.2 更新及校验值](https://github.com/mikoto0418/WeiboLite-LiquidGlass/releases/tag/jd-v1.0.2) · [淘宝与京东 v1.0.0 发布说明及校验值](https://github.com/mikoto0418/WeiboLite-LiquidGlass/releases/tag/shopping-v1.0.0) · [反馈兼容性问题](https://github.com/mikoto0418/WeiboLite-LiquidGlass/issues)

## 淘宝与京东实测

截图来自雷电 14，点击图片可查看原图。除标注的模块预览外，均为客户端游客页面。商品、活动入口及标签会随客户端下发的配置变化。

**淘宝**　首页 · 按住拖动 · 深色 · 滚动后的回顶入口

<p>
  <img src="screenshots/tb-home.png" width="24%" alt="淘宝首页悬浮底栏">
  <img src="screenshots/tb-drag.png" width="24%" alt="从首页拖到视频时的放大透镜">
  <img src="screenshots/tb-night.png" width="24%" alt="淘宝深色底栏">
  <img src="screenshots/tb-scroll.png" width="24%" alt="下滑后首页图标变为回顶按钮">
</p>

**京东 v1.0.2**　轻量模式 · 深色底栏 · 模块设置

<p>
  <img src="screenshots/jd-102-home.png" width="30%" alt="京东轻量玻璃默认样式">
  <img src="screenshots/jd-102-night.png" width="30%" alt="京东轻量玻璃深色样式">
  <img src="screenshots/jd-102-settings.png" width="30%" alt="京东模块离线预览与实时模糊开关">
</p>

新装和覆盖升级默认使用轻量模式。底栏用半透明渐变和高光描边，保留液滴放大、拖动和回弹，跳过页面背景采样、实时模糊和折射。Android 12 及以上可在模块里开启「实时背景模糊」恢复原效果，之前设置的模糊强度会保留。遇到切页卡顿时建议保持关闭。升级后请强行停止京东再打开。

**京东 v1.0.1**　普通五栏 · 「消息」选中态（模块离线预览） · 深色 Joy 布局

<p>
  <img src="screenshots/jd-101-home.png" width="30%" alt="修复后的京东普通五栏">
  <img src="screenshots/jd-101-preview.png" width="30%" alt="模块离线预览，消息图标与液滴居中">
  <img src="screenshots/jd-101-joy.png" width="30%" alt="京东深色 Joy 布局">
</p>

v1.0.1 修复普通五栏缩窄后图标和角标偏右的问题。液滴按各按钮实际中心定位。覆盖安装后强行停止京东，再重新打开。淘宝和微博极速版仍为 v1.0.0。

**京东 v1.0.0**　普通五栏 · 带 Joy 入口 · 深色 · 按住放大

<p>
  <img src="screenshots/jd-plain.png" width="24%" alt="京东普通五栏">
  <img src="screenshots/jd-home.png" width="24%" alt="京东 Joy 独立入口与五个标签">
  <img src="screenshots/jd-night.png" width="24%" alt="京东深色底栏">
  <img src="screenshots/jd-press.png" width="24%" alt="按住京东首页图标">
</p>

## 微博极速版离线预览

下图来自雷电 14 上的模块设置页，使用与宿主相同的玻璃和液滴渲染代码。山景、示例图标和角标由预览页绘制。微博实际页面会显示当前信息流背景，标签文字沿用宿主的显示状态。

<p>
  <img src="screenshots/light.png" width="24%" alt="跟随系统，浅色预览">
  <img src="screenshots/drag.png" width="24%" alt="从首页向探索拖动">
  <img src="screenshots/dark.png" width="24%" alt="深色预览">
  <img src="screenshots/pressed.png" width="24%" alt="深色按压放大">
</p>

## 安装

1. 使用支持 libxposed API 102 的框架，例如 [Vector 2.2](https://github.com/JingMatrix/Vector/releases/tag/v2.2)。完整透镜效果需要 Android 13 或更高版本及硬件加速，Android 12 支持 GPU 模糊，旧系统使用半透明底色。
2. 安装对应模块，打开一次设置页，可先离线试用。然后在框架里启用该模块，仅勾选表中对应的客户端。
3. 强行停止对应客户端，再重新打开并进入主界面。协议、登录或详情页可能没有主底栏。
4. 改动设置后切回客户端主界面。禁用模块并重开客户端即可恢复原生底栏。

| 参数 | 默认值 | 范围 |
| --- | ---: | --- |
| 底部距离 | 24 dp | 0–48 dp |
| 额外高度 | 12 dp | 0–24 dp |
| 两侧边距 | 30 dp | 0–48 dp，按屏宽和标签数限制 |
| 背景模糊 | 京东关闭，其他 4 dp | 开启后 1–16 dp，京东关闭时配置值为 0 |
| 主题 | 跟随系统 | 跟随系统、浅色、深色 |

京东带 Joy 的布局会保留左侧独立入口和原生安全间距，实际边距可能大于设置值。设置通过只读 ContentProvider 提供给宿主，公开内容只有表中五个显示参数。模块未申请网络或存储权限。

## 适配和验证范围

### 淘宝与京东

测试环境为雷电 14、Android 14、1080 × 2160。先在原版客户端确认首页结构，再用 LSPatch 1.2 内置 Vector 运行时加载发布模块，在本地测试副本上验证。两款模块均已检查深浅色切换、底部距离跨进程更新、恢复默认、APK 对齐、v2/v3 签名及单应用作用域。发布包只包含模块。

| 版本 | 适配与实测 |
| --- | --- |
| 淘宝 10.70.10（871） | 在 `TBMainActivity` 定位原生 `TabWidget`，确认首页五栏、登录提示条避让、列表滚动、点首页回顶和拖动放大。游客拖向视频会进入登录页，实测返回时可能重复弹出登录页，重开客户端可回首页。 |
| 京东 16.2.50（103168） | 在 `MainFrameActivity` 识别普通五栏和带 Joy 的布局。两种首页均已实测。带 Joy 的布局已验证拖至「逛」打开视频、全屏时随宿主隐藏底栏、返回首页恢复。客户端可能弹出安全验证或登录页。 |

京东 v1.0.2 在带 Joy 的游客首页上对比 v1.0.1。每轮重置 Android `dumpsys gfxinfo`，从首页图标向左右各短拖两次（每次 64 px、380 ms），共三轮。系统报告的卡顿帧分别为旧版 13/653、轻量模式 5/681。普通五栏执行同样测试，旧版 4/662，轻量模式 2/669。另在 Joy 布局测一次点击「逛」并返回，旧版 17/207、轻量模式 8/227。两次视频内容不同，模拟器调度、网络和缓存也会影响数据。测试未复现登录后连续切页的长时间黑屏。

系统级 LSPosed、其他 Android 版本和厂商 ROM 尚待实机验证。京东 v1.0.1 另在 864 × 1920、350 dpi 下复测了普通五栏的 30 dp 和 43 dp 边距、深色 Joy 布局、拖至「逛」与返回。游客点击「消息」会进入登录页，登录后的消息列表、订单及支付流程未测试。离线预览使用示例图标。线上版本或布局变化可能导致模块跳过适配。反馈时请注明版本和布局，日志标签分别为 `TaobaoLG`、`JDLG`。

### 微博极速版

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
python build.py taobao
python build.py jd
python build.py weibo
python build.py all
```

任选一条命令。不传参数时默认构建微博极速版，`all` 会依次构建三个模块。脚本从 Maven Central 获取 libxposed API 102.0.0 并校验 SHA-256，仅用于编译。首次构建在用户目录的 `.android/<模块名小写>/` 生成本地签名材料。请在仓库外妥善保管，后续覆盖安装需要同一签名。输出为 `dist/<模块名>-v<版本号>.apk`。

## 来源与许可

基于 [lengroo/pdd-LiquidGlass v1.0.24](https://github.com/lengroo/pdd-LiquidGlass/tree/5aa6e7c798365da1bcd123d55eb4267de6647ec3) 二次开发，复用 [liuran001/WeChat-LiquidGlass](https://github.com/liuran001/WeChat-LiquidGlass) 的渲染和动画实现。分别实现三个客户端的宿主适配、扁平标签合成、设置和预览页。项目采用 [MIT](LICENSE)，保留上游版权声明。透镜着色器包含来自 [Kyant0/AndroidLiquidGlass](https://github.com/Kyant0/AndroidLiquidGlass) 的 [Apache-2.0](Apache-2.0.txt) 授权部分。详见 [NOTICE](NOTICE)。

# GlassLab

Android 原生的「液态玻璃」材质与动效 Demo。用 Jetpack Compose 手写，不依赖第三方玻璃库，折射由 AGSL `RuntimeShader` 实现。

## 功能

- **四轴材质模型**：皮肤（ColorOS 凝光 / HyperOS / iOS 26 / Nothing / Material You）× 材质引擎（Liquid Glass / Hyper Glass / 柔光玻璃 / 纯模糊 / 纯色）× 表面（全局 / 底栏 / 迷你条 / 搜索按钮 / 顶栏 / 卡片 / 悬浮条 / 菜单 / 对话框）× 参数。
- **液态玻璃折射**：每个控件内部持有一份整屏背景副本，按圆角矩形 SDF 求法线与边缘衰减，以位移后的坐标重新采样；可调模糊度、背景不透明度、折射强度、玻璃厚度、边缘高光、色散、内容一起折射。每处表面可覆盖全局参数或跟随全局。
- **动效**：按压回弹（spring）、滑动标签胶囊、菜单从按钮位置弹性长出、对话框弹性缩放、列表错峰入场、高级参数展开收起、液态玻璃持续波动（高光扫过 + 折射呼吸）、切换皮肤/引擎整屏交叉淡入淡出。

## 构建

```bash
export ANDROID_HOME=/path/to/android-sdk
./gradlew :app:assembleDebug
```

产物：`app/build/outputs/apk/debug/app-debug.apk`（debug 签名，直接安装）。

环境：AGP 9.5.3、Kotlin 2.5.0、compileSdk 37.2、minSdk 31（AGSL 折射需要 Android 13 / API 33+，低版本自动降级为模糊/纯色）。

## 代码结构

| 文件 | 说明 |
|---|---|
| `GlassModel.kt` | 材质参数、皮肤、引擎、表面枚举与状态存储 |
| `GlassShader.kt` | AGSL 圆角矩形 SDF 折射着色器（可色散） |
| `Glass.kt` | `GlassBox` 液态玻璃容器：背景副本 + 折射/模糊 + 染色 + 高光 + 边缘环 |
| `Scene.kt` | 演示背景（天空、草地、黑色竖幅文字、棋盘格等） |
| `MainActivity.kt` | 界面、控制面板与全部动效 |

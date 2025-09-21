# 淘宝自动点击器

这是一个专门为淘宝App设计的自动点击辅助工具，可以自动识别并点击界面中的橙色按钮。

## 功能特点

- **自动打开淘宝**：服务启动后自动打开淘宝App
- **手动打开淘宝**：主界面提供手动打开淘宝的按钮
- **自动识别点击**：自动识别淘宝界面中的可点击按钮
- **智能判断**：智能判断橙色按钮（包含"领取"、"点击"、"立即"、"签到"等文本）
- **延迟点击机制**：避免频繁操作
- **点击反馈提示**：实时显示操作状态

## 安装和使用步骤

### 1. 编译生成APK

在Android Studio中：
1. 打开项目文件夹 `d:\Code\tb_coin`
2. 点击 "Build" -> "Build Bundle(s) / APK(s)" -> "Build APK"
3. 生成的APK文件位于 `app\build\outputs\apk\debug\app-debug.apk`

### 2. 安装到手机

1. 将生成的APK文件复制到手机
2. 在手机设置中开启"允许安装未知来源应用"
3. 安装APK文件

### 3. 配置和使用

1. 打开"淘宝自动点击器"应用
2. 点击"开启无障碍服务"按钮
3. 在系统设置中找到"淘宝自动点击器"服务并开启
4. 返回应用，确认服务状态显示"已启用"
5. 打开淘宝App，进入需要自动点击的界面
6. 应用会自动识别并点击橙色按钮

## 技术实现

- 使用Android AccessibilityService实现自动化操作
- 通过无障碍服务监听界面变化
- 智能识别按钮文本和描述
- 延迟点击机制避免过度操作

## 注意事项

- 需要授予无障碍服务权限
- 仅支持Android系统
- 仅针对淘宝App优化
- 请合理使用，遵守平台规则

## 文件结构

```
tb_coin/
├── app/
│   ├── src/main/
│   │   ├── java/com/tbautoclicker/
│   │   │   ├── MainActivity.java
│   │   │   └── AutoClickService.java
│   │   ├── res/
│   │   │   ├── layout/activity_main.xml
│   │   │   ├── values/strings.xml
│   │   │   └── xml/accessibility_service_config.xml
│   │   └── AndroidManifest.xml
│   └── build.gradle
├── build.gradle
└── settings.gradle
```
# KITA BOX

> **日々、丁寧に。**  
> 北信介极简主题 Android 代理客户端 · 基于 MikuBox 1.4.3 / NekoBox 1.4.2 / sing-box 1.12 定制  
> *A minimalist Kita Shinsuke-themed Android proxy client powered by sing-box.*

![Android](https://img.shields.io/badge/Android-API%2021%2B-354B3D?style=flat-square)
![Core](https://img.shields.io/badge/sing--box-1.12-B28D43?style=flat-square)
![License](https://img.shields.io/badge/License-GPL--3.0-354B3D?style=flat-square)
![For](https://img.shields.io/badge/For-Toda%20Akirakawa-B28D43?style=flat-square)

## 定制内容 / Highlights

- **独立共存**：采用独立包名 `top.kitabox.android` 与手绘 Q 版北信介全套自适应桌面图标，可与原版 MikuBox / NekoBox 共存安装。
- **北信介双色视觉体系**：
  - 浅色模式：温润米白（`#F5F1E8`）、深苔绿（`#354B3D`）与稻穗金（`#B28D43`）。
  - 深色模式：深墨绿（`#171F1A`）、暗苔绿卡片（`#222E26`）与暖稻金（`#D0B16D`）。
- **排球悬浮开关**：自定义矢量排球按钮——未连接时静止，开启连接后平滑上移并进入匀速慢转，断开时落回原位。
- **五语种统一**：简体中文、English、Indonesia、日本語（原著兵库关西腔问候语）、Türkçe 文案全部去原版化并统一风格。
- **克制体验优化**：基于 OSS 正式风味构建（无预览版弹窗），配套极简提示音与自定义分类徽标。

## 安装与使用 / Installation

1. 前往本仓库右侧 **Releases** 页面下载最新版已签名 APK 直接安装。
2. 支持 Android 5.0 及以上系统（已在 Android 16 设备实测稳定运行）。
3. 若在较旧内核设备上遇到连接或测速异常，建议在设置中将 **TUN 实现** 设为 `gVisor`，并关闭 `FakeDNS` 与 `IPv6`。

## 特别鸣谢 / Credits

本项目基于以下优秀开源项目二次定制，特此致谢：

- [MikuBoxForAndroid](https://github.com/HatsuneMikuUwU/MikuBoxForAndroid) — UI 框架与 1.4.3 基线
- [NekoBoxForAndroid](https://github.com/MatsuriDayo/NekoBoxForAndroid) — 上游 Android 客户端
- [sing-box](https://github.com/SagerNet/sing-box) — 通用代理核心

## 开源协议 / License

本项目遵循 [GNU General Public License v3.0](./LICENSE) 开源协议，由 **zhuangyuan** 定制维护。

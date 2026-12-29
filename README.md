# NeoRss Android

[NeoRss](https://github.com/a645162/NeoRss) 自托管 RSS 信息中枢的 **原生 Android 客户端**，使用 Kotlin + Jetpack Compose（Material 3）实现，直连 NeoRss 服务端原生 API，并完整支持服务端配置的 OpenAI 兼容 AI 大模型能力。

## 功能

- **登录与多服务器**：任意自托管 NeoRss 实例（地址 + 邮箱 + 密码），Bearer token 本地持久化
- **文章流**：全部 / 未读 / 星标 / AI 筛选，下拉刷新，自动分页加载，未读数角标
- **搜索**：关键词全文搜索 + 向量语义检索（`/api/search/semantic`）
- **阅读器**：原生 Compose 渲染 HTML 正文（段落、链接、图片，可长按选字）；自动标记已读、星标、标为未读、分享、浏览器打开
- **AI 大模型**
  - 阅读页一键调用服务端 AI 分析：摘要、标签、相关度打分（`POST /api/entries/{id}/analyze`）
  - 文章列表与阅读页展示 AI 摘要、标签与评分
  - 设置页内编辑 AI 配置：OpenAI 兼容 Base URL、API Key、对话模型、摘要/过滤 Prompt、摘要语言、自动摘要/过滤/向量化、相关度阈值、Embedding 模型，并支持「测试连接」
  - 语义搜索（需服务端配置 Embedding 模型并已向量化）
- **订阅管理**：目录树（多级目录、未读聚合、展开/收起）、订阅源图标、未读角标、同步错误提示
  - 添加订阅（支持 RSS/Atom 地址与 `rsshub://` 路由写法）
  - 单源刷新 / 全部刷新 / 单源全部已读 / 取消订阅
  - 点击订阅源跳转到该源文章列表
- **外观**：跟随系统 / 浅色 / 深色（Material 3 动态配色禁用，浅色不发黑）

## 技术栈

| 组件 | 版本 |
| --- | --- |
| Kotlin | 2.5.0 |
| Android Gradle Plugin | 9.5.3 |
| Gradle | 9.9.4 |
| Jetpack Compose BOM | 2026.12.00（Material 3 1.5.0） |
| Navigation 3 | 1.2.2 |
| Lifecycle / ViewModel | 2.11.1 |
| OkHttp | 5.5.1 |
| kotlinx.serialization | 1.13.0 |
| Coil 3 | 3.7.0 |
| compileSdk / targetSdk / minSdk | 37.2 / 37 / 24 |

## 截图

| 登录 | 文章流 | 阅读器 + AI 摘要 |
| --- | --- | --- |
| ![登录](docs/screenshots/login.png) | ![文章](docs/screenshots/articles.png) | ![阅读](docs/screenshots/reader-ai.png) |

| 订阅树 | AI 设置 | 深色主题 |
| --- | --- | --- |
| ![订阅](docs/screenshots/feeds.png) | ![设置](docs/screenshots/settings.png) | ![深色](docs/screenshots/dark.png) |

## 构建

环境要求：Android SDK（`platforms/android-37.2`、`build-tools/37.0.0`）、JDK 17（Gradle 自动下载或本地提供）。

```bash
# 构建 Debug APK
./gradlew :app:assembleDebug
# 产物：app/build/outputs/apk/debug/app-debug.apk

# 安装到已连接设备/模拟器
adb install -r app/build/outputs/apk/debug/app-debug.apk

# 单元测试
./gradlew :app:testDebugUnitTest
```

说明：

- `settings.gradle.kts` 优先使用阿里云 Maven 镜像（部分网络下 Maven Central 返回 403），Google 系构件走 Google Maven / 阿里云 google 镜像。
- `compileSdk = 37` + `compileSdkMinor = 2` 对应 `platforms/android-37.2`（Compose 1.13 要求 compileSdk ≥ 37.1）。若本地缺少该平台，可用 `sdkmanager "platforms;android-37.2"` 安装，或直接从 Google 仓库下载 `platform-37.2_r02.zip` 解压到 `$ANDROID_HOME/platforms/android-37.2`。
- `AndroidManifest.xml` 中 `android:hardwareAccelerated="false"` 是为了规避本机 Android 17 模拟器在软件 GPU 下字形花屏的问题；在真机上可移除（注意：软件渲染下不可绘制硬件位图，因此图片请求统一设置了 `allowHardware(false)`）。
- 允许明文 HTTP（`usesCleartextTraffic="true"`），便于本地/内网自托管调试。

## 目录结构

```
app/src/main/kotlin/cn/konghaomin/neorss/
├── MainActivity.kt          # 单 Activity，enableEdgeToEdge + AppRoot
├── NeoRssApp.kt             # Application：初始化 AppGraph 与 Coil ImageLoader
├── Navigation.kt / NavigationKeys.kt  # Navigation 3：Home / Reader(entryId)
├── data/
│   ├── Models.kt            # 与 NeoRss 原生 API 对应的 @Serializable 模型
│   ├── NeoRssApi.kt         # OkHttp + kotlinx.serialization 轻量客户端
│   ├── NeoRssRepository.kt  # 业务接口封装 + 文章变更事件流
│   └── SessionStore.kt      # 服务器地址 / token / 主题本地持久化
├── util/
│   ├── HtmlBlocks.kt        # HTML 正文 → 文本块 + 图片块（AnnotatedString.fromHtml）
│   └── TimeFormat.kt        # RFC3339 解析与相对时间
└── ui/
    ├── AppViewModel.kt      # 会话状态（Loading / LoggedOut / LoggedIn）、主题
    ├── login/LoginScreen.kt
    ├── home/HomeScreen.kt   # 底部导航：文章 / 订阅 / 设置
    ├── articles/            # 文章列表（筛选、搜索、语义检索、分页、已读/星标）
    ├── feeds/               # 目录树 + 订阅管理
    ├── reader/              # 阅读器 + AI 分析与摘要卡片
    └── settings/            # 账号、主题、AI 大模型配置与连接测试
```

## API 对接说明

客户端直接调用 NeoRss 原生 `/api/*` 接口（而非 Miniflux/Google Reader 兼容层），以便使用目录树、AI 分析、语义检索、统计等完整能力：

- 鉴权：`Authorization: Bearer <token>`（`POST /api/auth/login` 获取，默认有效期 30 天）
- 文章：`GET /api/entries?stream=&q=&limit=&offset=`、`PATCH /api/entries/{id}`、`POST /api/entries/{id}/analyze`、`POST /api/entries/mark-all-read`
- 搜索：`GET /api/search/semantic?q=`
- 订阅与目录：`GET /api/feeds`、`POST /api/feeds`、`DELETE /api/feeds/{id}`、`POST /api/feeds/{id}/refresh`、`POST /api/feeds/refresh`、`POST /api/feeds/{id}/mark-all-as-read`、`GET /api/folders`
- AI 设置：`GET|PUT /api/ai/settings`、`POST /api/ai/test`
- 其他：`GET /api/auth/me`、`GET /api/counts`、`GET|PUT /api/settings`、`POST /api/auth/logout`

## 版本

- `0.1.0` — 首个版本：登录、文章流、阅读器、订阅树、AI 分析/摘要/语义搜索、AI 配置与连接测试、浅色/深色主题

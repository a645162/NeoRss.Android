# Google Play 上架与推送接入清单

本文档记录 NeoRss Android 面向 Google Play 的合规要求、签名/构建方式，以及 FCM 与国内厂商统一推送的配置方法。

## 1. 技术合规基线

| 项目 | 现状 |
| --- | --- |
| targetSdk | 37（Google Play 要求：2026-08-31 起新应用与更新须 target API 36 / Android 16 及以上） |
| compileSdk | 37.2（Material 3 Expressive / Compose 1.13 要求） |
| AAB | `./gradlew :app:bundleRelease` 生成 `app/build/outputs/bundle/release/app-release.aab` |
| R8 | Release 开启 `isMinifyEnabled` + `isShrinkResources`，规则见 `app/proguard-rules.pro` |
| 硬件加速 | Release 默认开启（`hardwareAccelerated=false` 仅在 `src/debug` 清单中，用于本机模拟器软件渲染） |
| 边到边 / 预测性返回 | `enableEdgeToEdge()` + `enableOnBackInvokedCallback="true"` |
| 图标 | 自适应图标 + `monochrome` 单色层（Android 13 主题图标） |

## 2. 权限与数据安全（Data safety）

合并后的 `AndroidManifest.xml` 仅保留以下权限（推送 SDK 注入的多余权限已用 `tools:node="remove"` 剥离）：

| 权限 | 用途 | 运行时申请 |
| --- | --- | --- |
| `INTERNET` | 访问用户自托管的 NeoRss 服务 | 否 |
| `POST_NOTIFICATIONS` | 新文章推送通知（Android 13+） | 是，仅在用户于「设置 → 通知与推送」开启/主动授权时申请 |
| `POST_PROMOTED_NOTIFICATIONS` | Android 16 Live Updates（刷新进度） | 否（普通权限） |
| `ACCESS_NETWORK_STATE` / `ACCESS_WIFI_STATE` / `VIBRATE` | 推送 SDK 系统通道与通知振动 | 否 |
| `com.google.android.c2dm.permission.RECEIVE`、`…MIPUSH_RECEIVE`、`…JPUSH_MESSAGE` 等 | 各厂商系统推送通道接收 | 否 |

已显式移除（原由极光/厂商 SDK 注入）：`READ_PHONE_STATE`、`READ/WRITE_EXTERNAL_STORAGE`、`WRITE_SETTINGS`、`MOUNT_UNMOUNT_FILESYSTEMS`、`WAKE_LOCK`、`RECEIVE_USER_PRESENT`、`SYSTEM_ALERT_WINDOW`、`ACCESS_*LOCATION`、`GET_TASKS`、`QUERY_ALL_PACKAGES`、`REQUEST_INSTALL_PACKAGES`、`CHANGE_WIFI_STATE`、`CHANGE_NETWORK_STATE` 等；同时移除极光 SDK 的 `DaemonService` / `AlarmStealer` 保活组件。

Data safety 建议申报：

- 账号信息（邮箱、昵称）：用户主动提供，用于登录，不共享。
- 设备或其他 ID（推送令牌、设备型号）：用于推送通知，仅在用户开启推送时上报到用户自己的 NeoRss 服务器；FCM 通道经由 Google Play 服务、国内通道经由对应厂商推送服务，属“与服务提供商共享”范畴。
- 不收集位置、通讯录、广告 ID，不做跨应用追踪。

## 3. 签名与发布

仓库不保存任何签名文件。通过环境变量注入：

```bash
export NEORSS_KEYSTORE_FILE=/path/to/upload-key.jks
export NEORSS_KEYSTORE_PASSWORD=***
export NEORSS_KEY_ALIAS=upload
export NEORSS_KEY_PASSWORD=***
./gradlew :app:bundleRelease
```

首次上架需在 Play Console 启用 Play App Signing；把上传密钥的 SHA-1（以及调试密钥 SHA-1，用于本地测试）登记到 Firebase 与极光/厂商平台。每次发布递增 `versionCode` / `versionName`。

## 4. 推送通道配置

### 4.1 Google Play services — Firebase Cloud Messaging（海外 / Play 分发默认通道）

1. 在 Firebase 控制台创建项目并登记 Android 应用 `cn.konghaomin.neorss`，下载 `google-services.json` 放到 `app/google-services.json`（已被 `.gitignore` 忽略；存在时 Gradle 才应用 `com.google.gms.google-services` 插件，缺失时构建仍可成功，应用内 FCM 通道显示“未配置”）。
2. 在 NeoRss 服务端配置服务账号：下载服务账号 JSON，放到服务器并设置 `FCM_SERVICE_ACCOUNT_JSON=/path/service-account.json`。服务端使用 RS256 JWT 交换 OAuth2 token 后调用 FCM HTTP v1；新文章推送使用 `priority: normal`，不绕过 Doze。
3. 可选调试变量：`FCM_OAUTH_TOKEN_URL`、`FCM_API_BASE`（用于代理/测试端点覆盖）。

### 4.2 极光 JPush — 国内厂商统一通道

一个 SDK 统一路由到华为 / 荣耀 / 小米 / OPPO / vivo / 魅族 / FCM 系统通道（无需各家单独接入）。

```bash
./gradlew :app:bundleRelease \
  -Pneorss.jpush.appKey=<极光 AppKey> \
  -Pneorss.push.huawei.appId=<华为 AppId> \
  -Pneorss.push.xiaomi.appId=<小米 AppId> -Pneorss.push.xiaomi.appKey=<小米 AppKey> \
  -Pneorss.push.oppo.appId=<OPPO AppId> -Pneorss.push.oppo.appKey=<OPPO AppKey> -Pneorss.push.oppo.appSecret=<OPPO Secret> \
  -Pneorss.push.vivo.appId=<vivo AppId> -Pneorss.push.vivo.appKey=<vivo AppKey> \
  -Pneorss.push.meizu.appId=<魅族 AppId> -Pneorss.push.meizu.appKey=<魅族 AppKey> \
  -Pneorss.push.honor.appId=<荣耀 AppId>
```

服务端设置 `JPUSH_APP_KEY`、`JPUSH_MASTER_SECRET`（可选 `JPUSH_API_BASE`），推送时以 `registration_id` 定向发送。未传 `neorss.jpush.appKey` 时不初始化极光 SDK，应用内显示“未配置”。

> 合规说明：极光 SDK 的 `DaemonService` 保活组件和多余敏感权限已在清单中移除；应用不持有 WakeLock、不启动前台服务、不做后台轮询，可被系统墓碑（App Freezer）与 Doze 正常冻结，推送依赖系统通道（FCM / 厂商通道）唤醒。

### 4.3 小米 HyperOS「超级岛」与 Android 16 Live Updates

- 客户端使用 Android 16 标准 **Live Updates** 接入：`Notification.ProgressStyle` + `Notification.Builder.setShortCriticalText()` + extras `android.requestPromotedOngoing`，配合 `POST_PROMOTED_NOTIFICATIONS` 权限。仅在用户手动触发“刷新全部订阅”时展示真实进度（`已刷新 x / y 个订阅源`），完成或失败立即清除。
- HyperOS 3 及以上（Android 16 基线）将 Android 16 Live Updates 映射为「小米超级岛」展示；Pixel 等机型展示为状态栏芯片 + 展开进度卡片。
- 若需走 MIPUSH 扩展参数的焦点通知上岛，需按《小米超级岛开发指南》在小米开放平台完成开发者认证、场景预审、设备白名单与设计模板审核（图片 ≤100KB、HTTPS、宽高比 1:1–16:9 等），属平台侧账号流程，不在代码仓库内配置。

## 5. 后台与电量规范自检

- 无 `FOREGROUND_SERVICE`、无自定义 `JobService`/轮询、无 `AlarmManager` 周期唤醒、无 `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`。
- 会话（服务器地址 / token / 主题）与推送开关均持久化在 `SharedPreferences`，进程被冻结或回收后重启会重新拉取数据并恢复界面状态（Navigation 3 返回栈、底部导航选中项使用 `rememberSaveable`）。
- 通知渠道：`neorss_entries`（IMPORTANCE_DEFAULT，新文章）、`neorss_sync_progress`（IMPORTANCE_LOW，仅 Live Updates，无声音振动、无桌面角标）。
- 推送可在「设置 → 通知与推送」关闭：本地停止登记、调用服务端注销设备，并同步 `user_settings.push_enabled = false`，服务端不再向该账号发送推送。

## 6. 隐私政策要点（提交 Play 时需托管）

需说明：应用连接用户自行提供的 NeoRss 服务器地址；账号邮箱与密码仅发送到该服务器；开启推送后设备推送令牌与设备型号发送到该服务器及所选推送服务（Google FCM / 极光及对应手机厂商推送）；不收集位置、通讯录、广告标识；可在设置中关闭推送或退出登录注销设备。

# 隐私政策 — GlossMark

**生效日期：** 2026 年 12 月 27 日  
**开发者 / 数据控制方：** Northfield Software LTD (Maani Singh)  
**地址：** 89 Queens Head Road, Birmingham, UK  
**支持与隐私联络邮箱：** `maanindersinghsidhu@gmail.com` | `+447821354276`  
**托管政策网址：** https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#gloss-mark

## 1. 本地优先的车间架构
GlossMark 专为在汽车美容工位和移动施工车内 100% 离线运行而设计。车辆环车查验、16 分区漆膜仪读数、瑕疵标记日志、车间工时费率、陶瓷镀膜 SKU 利润率以及客户签字笔画均本地存储在您设备中受加密的应用私有 SQLite 数据库（Room）及 Jetpack DataStore 首选项中。我们不要求注册账号，不嵌入广告 SDK，亦不进行任何行为跟踪。

## 2. 可选的云同步与身份验证
如果您在“工作室设置”界面中自愿选择通过 Google Credential Manager 登录：
- 身份验证通过 Google Identity Services 及租户隔离的 Firebase 身份验证（`gloss-mark-83way`）处理。
- 您的车间查验记录与工作室费率设置将严格同步至我们指定的 Cloud Firestore 数据库（`gloss-mark`）中您经验证的用户命名空间（`/users/{uid}/...`）下，并受到严格的租户隔离 Firestore 安全规则保护。
- 您可以随时退出登录或立即停止同步，同时保留完整的离线本地功能。

## 3. 照片、相机与 AI 瑕疵分析
- **CameraX 太阳纹搜索手电筒：** 仅当您打开可选的手电筒查验相机以在应用私有缓存存储（`FileProvider`）中捕获环车照片时，才会请求相机权限。
- **系统照片选择器：** 当选择现有的环车照片时，GlossMark 使用 Android 保护隐私的照片选择器（`PickMultipleVisualMedia`），绝不会请求宽泛的相册存储权限（`READ_MEDIA_IMAGES`）。
- **Gemini 2.5 Flash 瑕疵分析仪：** 只有在您点击**分析车身面板并评估施工阶段**时明确提交的最多 4 张面板照片，才会安全传输至 Firebase AI Logic（`gemini-2.5-flash`），用于生成结构化 JSON 瑕疵标签、矫正阶段评估及客户关怀备注。在离线状态下，GlossMark 将改用内置的确定性端侧估算器。

## 4. 支付与 Google Play 计费
可选的 Pro 订阅（`glossmark_pro_monthly`、`glossmark_pro_yearly`）及永久买断（`glossmark_pro_lifetime`）均通过 Google Play Billing Library v8 独家处理。Northfield Software LTD 绝不会接收或存储您的信用卡或支付工具详细信息。

## 5. 导出与数据控制
CSV 检测报表、纯文本报价单、JSON 备份以及品牌定制 PDF 证书均在您的设备上本地生成，且仅在您主动调起 Android 系统分享面板或存储访问框架（`CreateDocument`）时进行分享。CSV 输出采用 RFC-4180 公式注入转义（`=`、`+`、`-`、`@`）以保护电子表格安全。

## 6. 儿童隐私与联络方式
GlossMark 是一款面向商业 B2B 汽车美容行业的专业工具，不针对 13 岁以下的儿童。如需数据删除请求或有任何隐私疑问，请发送电子邮件至 `maanindersinghsidhu@gmail.com`。

# GlossMark (`com.northfield.glossmark`)

> **"点击面板、记录漆面微米数，在 60 秒内离线完成陶瓷镀膜套餐报价。"**

GlossMark 是一款专为汽车美容技师、漆面矫正专家和陶瓷镀膜施工人员打造的专业级 Android 应用。它支持 100% 离线运行，无需强制注册账号，在任何环境下都能保障车间隐私与可靠性。

## 核心功能

- **16 分区交互式车身图解：** 直观查验并记录轿车、SUV 及卡车车身面板的状况。
- **触觉漆膜测厚仪：** 以密耳（mil）或微米（$\mu m$）记录漆面厚度，并带有薄清漆层即时警报（$<3.0\text{ mil} / <75\,\mu m$）。
- **三档陶瓷报价计算器：** 针对车辆尺寸与矫正工时量身定制的“好/更好/最佳”即时定价与套餐评估器。
- **免费导出与分享：** 即时导出 CSV 数据及客户短信摘要。
- **Pro 版 Gemini 2.5 Flash 环车查验：** AI 驱动的瑕疵分析仪与查验摘要（Pro 版）。
- **品牌定制 PDF 证书：** 生成包含客户数字签字的专业镀膜质保证书。
- **云同步与身份验证：** 可选的租户隔离 Google 账号验证及 Firebase Firestore 同步。
- **Android 核心超能力：** 快捷设置车间手电筒磁贴及用于快速记录面板的快捷方式。

## 隐私政策

请访问以下网址阅读我们的隐私政策：[https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#gloss-mark](https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#gloss-mark)

## 构建与测试

```bash
./gradlew assembleDebug
./gradlew testDebugUnitTest
```

## 许可证

Copyright 2026 Northfield Software LTD. 采用 Apache License, Version 2.0 许可证授权。

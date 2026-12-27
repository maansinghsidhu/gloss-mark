# GlossMark (`com.northfield.glossmark`)

> **"패널을 터치하고, 도막 마이크론을 기록하고, 60초 만에 오프라인으로 세라믹 패키지 견적을 내세요."**

GlossMark는 자동차 디테일러, 도장 광택 전문가, 세라믹 코팅 시공자를 위해 제작된 전문가용 Android 애플리케이션입니다. 강제 가입 없이 100% 오프라인으로 작동하여 어디서나 숍의 프라이버시와 신뢰성을 보장합니다.

## 주요 기능

- **16구역 인터랙티브 차량 다이어그램:** 세단, SUV, 트럭 차체 패널의 상태를 시각적으로 검사하고 기록합니다.
- **촉각 도막 두께 측정기:** 얇은 클리어 코트 경고($<3.0\text{ mil} / <75\,\mu m$)와 함께 mil 또는 마이크로미터($\mu m$) 단위로 도장 두께를 기록합니다.
- **3등급 세라믹 견적 계산기:** 차량 크기와 광택 작업 시간에 맞춘 즉각적인 우수/더 나은/최고 등급 가격 및 패키지 견적기.
- **무료 내보내기 및 공유:** 즉각적인 CSV 데이터 내보내기 및 고객용 SMS 요약.
- **Pro Gemini 2.5 Flash 둘러보기:** AI 기반 결함 분석기 및 검사 요약 (Pro 등급).
- **브랜드 PDF 인증서:** 고객 디지털 서명 캡처가 포함된 전문가용 코팅 보증서 생성.
- **클라우드 동기화 및 인증:** 선택적 테넌트 격리 Google 인증 및 Firebase Firestore 동기화.
- **Android 슈퍼파워:** 빠른 설정 차고 랜턴 타일 및 빠른 패널 로그를 위한 앱 서식.

## 개인정보 처리방침

개인정보 처리방침 읽기: [https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#gloss-mark](https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#gloss-mark)

## 빌드 및 테스트

```bash
./gradlew assembleDebug
./gradlew testDebugUnitTest
```

## 라이선스

Copyright 2026 Northfield Software LTD. Apache License, Version 2.0에 따라 라이선스가 부여됩니다.

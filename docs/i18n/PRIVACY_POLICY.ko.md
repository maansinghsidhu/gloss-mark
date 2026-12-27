# 개인정보 처리방침 — GlossMark

**시행일:** 2026년 12월 27일  
**개발자 / 개인정보 보호 책임자:** Northfield Software LTD (Maani Singh)  
**주소:** 89 Queens Head Road, Birmingham, UK  
**지원 및 개인정보 문의:** `maanindersinghsidhu@gmail.com` | `+447821354276`  
**호스팅된 정책 URL:** https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#gloss-mark

## 1. 로컬 우선 차고 아키텍처
GlossMark는 디테일링 베이와 이동식 차량 내부에서 100% 오프라인으로 작동하도록 설계되었습니다. 차량 둘러보기, 16구역 도막 두께 측정값, 결함 핀 기록, 숍 시간당 공임, 세라믹 코팅 SKU 마진, 고객 서명은 장치 내 암호화된 앱 전용 SQLite 데이터베이스(Room) 및 Jetpack DataStore 환경설정에 로컬로 저장됩니다. 계정 등록을 요구하지 않으며, 광고 SDK를 포함하지 않고, 행동 추적을 실행하지 않습니다.

## 2. 선택적 클라우드 동기화 및 인증
스튜디오 설정 화면에서 Google Credential Manager를 통해 로그인을 자발적으로 선택하는 경우:
- 인증은 Google Identity Services 및 테넌트 격리된 Firebase 인증(`gloss-mark-83way`)을 통해 처리됩니다.
- 숍 둘러보기 및 스튜디오 요금 설정은 엄격하게 테넌트가 잠긴 Firestore 보안 규칙으로 보호되는 지정된 Cloud Firestore 데이터베이스(`gloss-mark`)의 인증된 사용자 네임스페이스(`/users/{uid}/...`) 아래에 엄격하게 동기화됩니다.
- 언제든지 로그아웃하거나 완전한 오프라인 로컬 기능을 유지한 채 즉시 동기화를 중지할 수 있습니다.

## 3. 사진, 카메라 및 AI 결함 분석
- **CameraX 스월마크 탐지 랜턴:** 앱 전용 캐시 저장소(`FileProvider`) 내에 둘러보기 사진을 캡처하기 위해 선택적 랜턴 검사 카메라를 여는 경우에만 카메라 권한이 요청됩니다.
- **시스템 사진 선택기:** 기존 둘러보기 사진을 선택할 때 GlossMark는 개인정보를 보호하는 Android 사진 선택기(`PickMultipleVisualMedia`)를 사용하며 광범위한 갤러리 저장소 권한(`READ_MEDIA_IMAGES`)을 요청하지 않습니다.
- **Gemini 2.5 Flash 결함 분석기:** **패널 분석 및 단계 추정**을 누를 때 명시적으로 제출하는 최대 4개의 패널 사진만 구조화된 JSON 결함 태그, 광택 단계 추정 및 고객 관리 노트를 생성하기 위해 Firebase AI Logic(`gemini-2.5-flash`)으로 안전하게 전송됩니다. 오프라인 상태일 때 GlossMark는 대신 자체 결정론적 온디바이스 추정기를 사용합니다.

## 4. 결제 및 Google Play 빌링
선택적 Pro 구독(`glossmark_pro_monthly`, `glossmark_pro_yearly`) 및 평생 잠금 해제(`glossmark_pro_lifetime`)는 Google Play Billing Library v8에 의해서만 독점적으로 처리됩니다. Northfield Software LTD는 신용카드나 결제 수단 세부 정보를 수신하거나 저장하지 않습니다.

## 5. 내보내기 및 데이터 제어
CSV 검사 보고서, 일반 텍스트 견적, JSON 백업, 브랜드 PDF 인증서는 기기에서 로컬로 생성되며 Android의 시스템 공유 시트 또는 저장소 접근 프레임워크(`CreateDocument`)를 시작할 때만 공유됩니다. CSV 출력에는 스프레드시트를 보호하기 위해 RFC-4180 수식 삽입 이스케이프(`=`, `+`, `-`, `@`)가 적용됩니다.

## 6. 아동 Privacy 및 연락처
GlossMark는 13세 미만의 아동을 대상으로 하지 않는 상업용 B2B 자동차 디테일링 도구입니다. 데이터 삭제 요청이나 개인정보 관련 문의는 `maanindersinghsidhu@gmail.com`으로 이메일을 보내주세요.

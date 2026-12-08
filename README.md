# 🛡️ 돈방패 (Donbangpae) v1.0.0

> 새는 고정비를 막는 안드로이드 앱 — 구독 해지 · 무료체험 알림 · 통신비 절약

- 패키지: `com.dslabel.donbangpae`
- 버전: `versionCode 1` / `versionName "1.0.0"`
- 최소/타깃: Android 8.0(API 26) ~ Android 14(API 34)
- APK: [`releases/DONBANGPAE.apk`](releases/DONBANGPAE.apk) (디버그 서명)

## 무엇을 하는 앱인가

| 기능 | 동작 |
|---|---|
| **결제 문자 자동 추출** | 카드·통신사 결제 문자를 붙여넣으면 서비스명(27개 사전)과 금액을 찾아 구독 목록에 넣는다. 여러 줄 일괄 처리, 중복 제거, 잔액·할인 금액 무시, 달러 환산(1,400원) 지원. |
| **무료체험 24시간 전 알림** | 서비스·시작일·기간(7/14/30일)을 넣으면 만료 하루 전 오전 9시에 `AlarmManager` 정확 알람으로 알린다. 재부팅 후 자동 복구, 즉시 미리보기 버튼. |
| **원클릭 해지 런처 + 3단계 가이드** | 27개 서비스의 공식 해지 주소와 3단계 안내, Google Play 정기결제 직통 링크. "해지 완료"를 체크하면 연간 방어 금액이 쌓인다. |
| **통신비 절약 계산기** | 현재 휴대폰 요금 → 알뜰폰 전환 시 월/연/3년 절약액과 추천 등급. |
| **수익화** | 무료(배너 · 타이밍 광고 · 맞춤 제휴) / 월간 Pro 1,500원 / 연간 패스 3,500원 / 평생권 6,000원(추천). |
| **큰 글씨 모드** | 글자 크기 1.3배. 어르신·부모님용. |

## 수익 구조 (v1.0.0에 실제로 들어간 트리거)

1. **타이밍 광고/평생권** — 앱 진입·입력 중에는 아무것도 띄우지 않는다. 해지 완료 또는 절약 계산을 **2회 이상** 마친 직후에만 `UpsellCard`(6,000원 평생권)를 보여 준다 (`GrowthPolicy`).
2. **맞춤 제휴(`AffiliateMatcher`)** — 방금 해지한 카테고리에 맞춰 카드 1개만: 통신 → 알뜰폰 비교, OTT 2개 이상 → 구독 캐시백 카드, 음악 2개 이상 → 패밀리 요금제, 그 외 → 절약 적금.
3. **무료체험 알림 맛보기** — 첫 알림은 무료. 2개째 등록 시도에서 Pro 안내 다이얼로그(월 1,500 / 연 3,500 / 평생 6,000). 결제 연동 전이므로 "이번엔 무료로 등록"을 고를 수 있다(기능을 인질로 잡지 않음).
4. **성적표 공유** — `GrowthPolicy.shareText`로 "구독 N개 끊고 연 ₩XXX,XXX 방어 성공!" 문구를 만들어 `Intent.ACTION_SEND`로 카톡·문자에 1탭 공유.

> ⚠️ 인앱결제는 아직 연결하지 않았다. 요금제 화면은 가격·혜택 안내와 "결제 연동 준비 중" 상태만 제공하며, 어떤 금액도 청구하지 않는다. 제휴 링크도 계약 전이므로 알뜰폰허브(공공) 외에는 "제휴 준비 중"으로 표시된다.

## 빌드 방법

```bash
export JAVA_HOME=/workspace/.tools/jdk-17.0.21.1+2
export ANDROID_HOME=/workspace/.tools/android-sdk
export GRADLE_USER_HOME=/workspace/.gradle-user   # 이 환경의 캐시가 들어 있는 곳
cd work/donbangpae-android
./gradlew --offline assembleDebug testDebugUnitTest
```

산출물: `app/build/outputs/apk/debug/app-debug.apk` → `releases/DONBANGPAE.apk`

## 검증

- `testDebugUnitTest`: **41개 테스트 전부 통과**
  - `PaymentSmsParserTest` 16 — 카드/통신사/달러/잔액 함정/일괄/중복/오탐 방지
  - `SubscriptionDataTest` 9 — 월·연 합산, 다음 결제일(31일→말일), 저장 코덱(탭·줄바꿈)
  - `TrialCalculatorTest` 5 — D-day, 만료 24시간 전 오전 9시, 지난 시각 보정
  - `CatalogAndGrowthTest` 11 — 사전 27개/3단계/별칭 충돌, 제휴 매칭, 3단 가격
- `aapt2 dump badging`: `versionCode='1' versionName='1.0.0'`, `sdkVersion 26`, `targetSdk 34`, 라벨 `돈방패`

## 소스 구조

```
app/src/main/java/com/dslabel/donbangpae/
├─ MainActivity.kt              # 알림 권한 요청 + Compose 진입점
├─ DonbangpaeApp.kt             # 알림 채널 생성
├─ DonbangpaeViewModel.kt       # 구독 추가·해지·무료체험·공유 상태
├─ data/
│  ├─ PaymentSmsParser.kt       # 결제 문자 → 구독 (핵심 엔진)
│  ├─ SubscriptionCatalog.kt    # 27개 서비스 별칭·공식 URL·3단계 가이드
│  ├─ SubscriptionModels.kt     # 모델 + 합계/다음 결제일 계산
│  ├─ SubscriptionCodec.kt      # 기기 저장용 텍스트 코덱
│  ├─ SubscriptionStore.kt      # SharedPreferences + 요금제 정의
│  ├─ TrialCalculator.kt        # 만료일·알림 시각
│  ├─ SavingsCalculator.kt      # 알뜰폰 절약액
│  ├─ GrowthPolicy.kt           # 광고/평생권 타이밍, 공유 문구, 가격
│  └─ AffiliateMatcher.kt       # 카테고리 맞춤 제휴 카드
├─ notify/                      # 알림 채널·AlarmManager 예약·부팅 복구
└─ ui/                          # Compose 화면 5개 탭
```

## 개인정보

구독 기록과 설정은 `SharedPreferences`에만 저장되고 서버로 나가지 않는다. 문자 분석은 전부 기기 안에서 수행한다. `allowBackup=false`라 클라우드 백업도 하지 않는다. 외부 연결은 사용자가 "공식 해지 페이지 열기"를 눌렀을 때 브라우저를 여는 것뿐이다.

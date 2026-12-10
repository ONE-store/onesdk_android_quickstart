# ONEsdk 퀵스타트: 인앱 결제

[![Maven Central](https://img.shields.io/maven-central/v/com.onestorecorp.onesdk/onesdk-bom?label=ONEsdk%20BOM)](https://central.sonatype.com/artifact/com.onestorecorp.onesdk/onesdk-bom)
[![License: MIT-0](https://img.shields.io/badge/license-MIT--0-blue)](LICENSE.txt)
![Min API 23](https://img.shields.io/badge/minSdk-23-brightgreen)
[![Stores: ONE store | Google Play](https://img.shields.io/badge/stores-ONE%20store%20%7C%20Google%20Play-6750A4)](#이-샘플이-보여-주는-것)
[![Docs](https://img.shields.io/badge/docs-개발자%20가이드-blue)](https://onestore-dev.gitbook.io/dev/tools/onesdk/android)

[English](README.md) | 한국어

ONEsdk로 앱에 **인앱 결제**를 붙이는 작은 Android 앱입니다. 코드 하나로 원스토어용과 Google Play용을 모두 빌드합니다.

ONEsdk는 현재 인앱 결제 SDK입니다. 다른 기능은 이후 버전에서 추가됩니다.

- **문서:** [ONEsdk Android 개발자 가이드](https://onestore-dev.gitbook.io/dev/tools/onesdk/android) ([English](https://onestore-dev.gitbook.io/dev/eng/tools/onesdk/android), [简体中文](https://onestore-dev.gitbook.io/dev/chi/tools/onesdk/android), [繁體中文](https://onestore-dev.gitbook.io/dev/cht/tools/onesdk/android))
- **이 샘플이 쓰는 ONEsdk 버전:** [`gradle/libs.versions.toml`](gradle/libs.versions.toml)의 `onesdkBom`

| 홈 | 결제 | 구매 내역 | 스토어 확장 |
|---|---|---|---|
| <img src="docs/images/ko/home.png" width="200" alt="홈 화면: 원스토어에 연결된 상태와 결제 · 구매 내역 · 스토어 확장 화면으로 가는 메뉴"> | <img src="docs/images/ko/purchase.png" width="200" alt="결제 화면: 스토어에서 받은 가격이 표시된 코인 팩과 구독 상품 목록"> | <img src="docs/images/ko/purchases.png" width="200" alt="구매 내역 화면: 마무리할 구매와 acknowledge · consume 버튼"> | <img src="docs/images/ko/store-extensions-onestore.png" width="200" alt="원스토어 빌드의 스토어 확장 화면: 라이선스 확인, 로그인, 업데이트, 스토어 코드"> |

- **구매 내역:** ① 아직 확인되지 않은 구매입니다. 3일 안에 확인하지 않으면 스토어가 환불합니다. ② `acknowledge` 또는 `consume`으로 확인합니다.
- **스토어 확장:** ① `storeExtensions(…)`가 원스토어 기능을 돌려줍니다. 다른 스토어 빌드에서는 `null`입니다. ② 원스토어 앱 기능: 로그인, 업데이트 또는 설치, 서버 API용 스토어 코드.

## 앱에 ONEsdk 추가하기

ONEsdk는 Maven Central에 있습니다. `settings.gradle.kts`에 `google()`과 `mavenCentral()`이 있는지 확인하고, 버전은 **BOM(`onesdk-bom`)에만** 지정합니다. 최신 버전은 위의 Maven Central 배지에서 확인할 수 있습니다.

```kotlin
// app/build.gradle.kts
dependencies {
    implementation(platform("com.onestorecorp.onesdk:onesdk-bom:<version>"))
    implementation("com.onestorecorp.onesdk:onesdk")
    implementation("com.onestorecorp.onesdk:onesdk-purchase-onestore")      // 원스토어 빌드
    // implementation("com.onestorecorp.onesdk:onesdk-purchase-googleplay") // Google Play 빌드
}
```

- `onesdk`: 항상 추가합니다. `OneSdk.initialize`와 `OneSdk.purchase`가 들어 있습니다.
- 스토어 어댑터: 빌드마다 하나, 그 빌드가 결제하는 스토어의 것을 추가합니다. 어댑터가 스토어 SDK(원스토어 IAP SDK 또는 Play Billing Library)를 함께 가져오므로 따로 추가하지 않습니다.
- 코드 하나로 두 스토어용 빌드를 만들려면 이 샘플의 `app/build.gradle.kts`처럼 플레이버별로 어댑터를 추가합니다(`onestoreImplementation`, `googleplayImplementation`).

플레이버 · minSdk · 초기화는 개발자 가이드의 「의존성과 초기화」를 참고하십시오.

## 이 샘플이 보여 주는 것

앱이 실제로 실행하는 순서대로 결제 흐름을 보여 줍니다.

1. 앱이 시작할 때 **초기화하고 스토어에 연결**합니다.
2. **상품을 조회**합니다. 상품 이름과 가격은 스토어에서 받습니다.
3. 수량 같은 옵션을 붙여 **구매**하고, 구독을 변경합니다.
4. 구매를 **소비(consume)하거나 확인(acknowledge)** 합니다.
5. 구매 내역 조회와 구매 업데이트 리스너로 **확인되지 않은 구매를 마무리**합니다.

빌드 플레이버(`onestore`, `googleplay`)는 각자 그 스토어의 어댑터만 추가합니다. 앱 코드는 같습니다.

## 빌드

JDK 17과 Android SDK가 필요합니다. Android SDK는 Android Studio가 설치하며, Android Studio가 없으면 `ANDROID_HOME`을 지정합니다. 모든 의존성은 Maven Central과 Google Maven 저장소에서 받습니다.

```bash
git clone https://github.com/ONE-store/onesdk_android_quickstart.git
cd onesdk_android_quickstart
./gradlew assembleOnestoreDebug      # 원스토어 빌드
./gradlew assembleGoogleplayDebug    # Google Play 빌드
./gradlew testOnestoreDebugUnitTest testGoogleplayDebugUnitTest
```

Android Studio에서는 폴더를 열고 Build Variants에서 변형(`onestoreDebug` 또는 `googleplayDebug`)을 고릅니다.

## 기기에서 실행

테스트 상품을 구매하려면 빌드가 스토어에 등록한 테스트 앱과 같아야 하고, `Products.kt`의 상품이 그 앱에 등록되어 있어야 합니다.

1. `local.properties.example`을 프로젝트 폴더에 `local.properties`로 복사합니다. 이 파일은 git에 들어가지 않습니다.
2. 아래 키를 입력합니다. `<flavor>`는 `onestore` 또는 `googleplay`입니다.
3. 테스트 계정으로 로그인합니다. 원스토어는 테스트 ID, Google Play는 라이선스 테스터 계정입니다.

| 키 | 값 |
|---|---|
| `onesdk.sample.<flavor>.applicationId` | 등록한 테스트 앱의 패키지 이름 |
| `onesdk.sample.<flavor>.signing.properties` | 서명 파일(`storeFile`, `storePassword`, `keyAlias`, `keyPassword`)의 경로. 프로젝트 폴더 기준 |
| `onesdk.sample.<flavor>.licenseKey` | 그 앱의 라이선스 키 |
| `onesdk.sample.devOption` | 원스토어 디버그 빌드의 연결 대상. `onestore_00`(국내, 기본값) 또는 `onestore_01`(글로벌) |

라이선스 키가 없으면 홈 화면이 "Waiting for the license key"에 머물고 구매가 시작되지 않습니다.

SDK의 동작은 로그로 확인할 수 있습니다: `adb logcat -s OneSDK`.

## 코드 둘러보기

앱은 `app` 모듈입니다. ONEsdk 의존성은 `app/build.gradle.kts`에, 소스 파일은 `app/src/main/java/com/onestorecorp/onesdk/quickstart/`에 있습니다.

단계마다 SDK 호출이 기능 파일 하나에 모여 있어, 그 파일만 읽으면 한 단계를 처음부터 끝까지 볼 수 있습니다. 화면(`ui/`)은 SDK를 직접 부르지 않습니다. 각 기능 파일 맨 위에 관련 가이드 페이지가 적혀 있습니다. 표의 가이드 페이지는 위 개발자 가이드의 페이지 제목입니다.

| 단계 | 화면 | 기능 파일 | SDK 호출 | 가이드 페이지 |
|---|---|---|---|---|
| 초기화 | (앱 시작) | `QuickstartApplication.kt` | `setDebugLog`, `initialize`, `configure` | 의존성과 초기화 |
| 연결 | 홈 | `Connection.kt` | `connect`, `STORE_ACTION_REQUIRED`일 때 로그인 · 업데이트 화면 | 의존성과 초기화, 원스토어 로그인 · 업데이트 화면 처리 |
| 상품 조회 | 결제 | `ProductQuery.kt` | `queryProductDetails` | 상품 조회 |
| 구매 | 결제 | `PurchaseFlow.kt` | `purchase`, 구독 변경, `launchManageSubscription`. `handle`: 서버 검증과 아이템 지급 위치, 이어서 `consume` 또는 `acknowledge` | 구매 요청과 처리, 구독 판매 및 변경 |
| 구매 옵션 | 구매 옵션 시트 | `PurchaseOptions.kt` | `PurchaseParams.quantity`, `OneStorePurchaseOptions`, `GooglePlayPurchaseOptions` | Google Play 빌드 |
| 구매 마무리 | 구매 내역 | `PurchaseRestore.kt` | `queryPurchases`, 구매 업데이트 리스너. 소비 · 확인 버튼은 `PurchaseFlow.handle`을 부름 | 미확인 구매 정리와 구매 복원 |

다음 두 파일은 SDK를 부르지 않고 데이터만 담습니다.

- `Products.kt`: 상품 ID와, 각 상품을 소비하는지(코인 묶음) 확인하는지(구독, 월정액).
- `Inventory.kt`: 사용자가 가진 구독과 월정액. `queryPurchases`가 마지막으로 돌려준 내용입니다.

눈여겨볼 점:

- 가격과 이름은 스토어에서 받습니다(`ProductDetails.formattedPrice()`, `title()`). 통화도 스토어의 통화입니다.
- 다른 구독을 가진 상태에서 구독을 고르면 구독 변경 시트가 열립니다. 교체하지 않고 구매하면 두 구독이 모두 청구되기 때문입니다.
- 앱 밖에서 한 구매(예: Play 스토어 앱에서 사용한 프로모션 코드)는 구매 업데이트 리스너로 들어옵니다(Google Play만 해당).

### 스토어 전용 기능

스토어 확장 화면은 한 스토어에만 있는 기능을 보여 줍니다. 다른 스토어 빌드에서는 `storeExtensions(…)`가 `null`을 돌려주므로, `null` 확인 하나로 화면에 무엇을 보일지 정합니다.

| 빌드 | 기능 파일 | 기능 | 가이드 페이지 |
|---|---|---|---|
| 원스토어 | `OneStoreFeatures.kt` | 라이선스 확인, 로그인, 업데이트, 서버 API용 스토어 코드, 설치한 스토어 확인, 월정액 자동 결제 관리 | 라이선스 확인 |
| Google Play | `GooglePlayFeatures.kt` | 구매에 붙이는 계정 식별자 | Google Play 빌드 |

월정액(`a500`)은 원스토어의 월정액 상품(`ProductType.AUTO`)입니다. 이 유형은 지원이 중단되어 원스토어가 새 월정액 상품 등록을 받지 않습니다. 이미 월정액을 판매하는 앱을 위해 넣어 두었으며, 새 구독 상품은 `SUBS`로 등록합니다.

## 코드를 가져다 쓰기 전에

결제:

- **아이템을 지급하기 전에 서버에서 검증합니다.** 구매 토큰을 서버로 보내 스토어의 서버 API(원스토어 서버 API, Google Play Developer API)로 검증합니다. 이 샘플은 서버가 없어 이 단계를 건너뛰며, 그 위치를 `PurchaseFlow.handle`에 표시해 두었습니다.
- **아이템을 지급한 뒤 바로 소비하거나 확인합니다.** 3일 안에 소비하거나 확인하지 않은 구매는 스토어가 환불합니다. 구매가 성공하면 바로, 그리고 구매 업데이트 리스너로 들어온 구매에도 `PurchaseFlow.handle`을 부릅니다.
- **아이템은 `purchaseToken`마다 한 번, 구매 수량(`PurchaseData.quantity()`)만큼 지급합니다.** 같은 구매가 여러 번 들어올 수 있습니다.
- **앱이 시작할 때 확인되지 않은 구매를 마무리합니다.** 시작할 때 구매 내역을 조회하면, 앱이 닫혀 중단된 구매도 사용자가 요청하지 않아도 마무리됩니다.

실제 앱에서는 구매가 어디서 들어오든 같은 단계를 거칩니다.

```mermaid
flowchart TD
  buy["purchase(…) 결과<br/>PurchaseFlow.buy"] --> handle
  listener["구매 업데이트 리스너<br/>PurchaseRestore.onPurchasesUpdated"] --> handle
  query["앱 시작 때 queryPurchases<br/>PurchaseRestore.load"] --> handle
  handle{"PurchaseFlow.handle<br/>purchase.state()"} -->|PURCHASED| verify["서버에서 검증<br/>purchaseToken"]
  handle -->|PENDING 등| none["지급하지 않음<br/>대기 중인 구매는 결제되면 다시 들어옴"]
  verify --> give["아이템 지급<br/>purchaseToken마다 한 번"]
  give --> confirm["consume: 코인 묶음<br/>acknowledge: 구독, 월정액<br/>3일 안에"]
```

이 샘플은 호출을 하나씩 보여 주려고 이 단계들을 나누었습니다. 결제 화면은 구매만 하고, 구매 내역 화면에서 `consume`이나 `acknowledge`를 부릅니다. 아이템은 지급하지 않습니다. 구매 내역은 구매 내역 화면을 열 때마다, 그리고 목록을 아래로 당길 때 조회합니다.

그 밖에:

- **라이선스 키를 안전하게 보관합니다.** 이 샘플은 편의를 위해 키를 빌드 설정에 두지만, 코드 상수나 `BuildConfig`에 둔 키는 앱을 디컴파일하면 그대로 읽힙니다. 키를 어떻게 보관할지와 그 책임은 개발사에 있습니다. `LicenseKeySource`를 키를 받는 자체 방식으로 바꿔 쓰십시오.

## 라이선스

이 저장소의 샘플 코드는 MIT-0 라이선스를 따릅니다(`LICENSE.txt` 참고). 출처 표시 없이 복사, 수정하여 앱에 사용할 수 있습니다.

이 샘플이 Maven Central에서 받는 ONEsdk는 이 라이선스에 포함되지 않습니다. ONEsdk에는 [One store SDK Service Terms of Use](https://m.onestore.co.kr/common/license/ONESTORE_SDK_TERMS.html)가 적용되며, 이 약관은 SDK의 리버스 엔지니어링, 디컴파일, 수정 등을 금지합니다. ONEstore 이름, 로고, 아이콘은 원스토어 주식회사의 상표이며 MIT-0 라이선스 대상이 아닙니다.

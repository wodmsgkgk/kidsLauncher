# 키즈 런처

## 1. 앱 개요

아이들이 사용할 수 있는 보호자 제어형 Android 홈 런처 MVP입니다. 보호자는 PIN을 입력한 뒤 설정 화면에 들어가 설치된 실행 가능 앱 목록에서 허용 앱을 선택합니다. 아이 홈 화면에는 허용된 앱만 큰 아이콘 그리드로 표시됩니다.

허용되지 않은 앱이나 시스템 설정 화면으로 이동한 것이 감지되면 접근성 서비스가 키즈 런처 홈으로 복귀시키고 토스트로 종료 방법을 안내합니다. 키즈 런처 자체를 홈 버튼, 백 버튼, 최근 실행 화면 등으로 벗어나려는 경우에는 보호자 PIN 입력 화면을 열어 탈출을 막습니다. PIN이 맞으면 기본 5분 동안 일시 허용하고, PIN이 틀리면 키즈 런처 홈으로 돌아갑니다.

## 2. 실행 방법

1. Android Studio에서 이 프로젝트를 엽니다.
2. Android SDK 35 이상과 JDK 17 이상을 준비합니다.
3. 터미널에서 다음 명령으로 디버그 빌드를 실행합니다.

```bash
JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ./gradlew :app:assembleDebug
```

현재 프로젝트는 로컬 SDK 설치 상태에 맞춰 `compileSdk = 35`, `targetSdk = 35`, `minSdk = 26`으로 구성되어 있습니다. Android 16 SDK(API 36)가 설치된 환경에서는 `app/build.gradle.kts`의 `compileSdk`와 `targetSdk`를 36으로 올려 최신 안정 SDK 기준에 맞출 수 있습니다. Android 16 준비 기준은 [Android Developers Android 16 문서](https://developer.android.com/about/versions/16)를 참고하시면 됩니다.

## 3. 필요한 권한

- 기본 홈 앱 선택: 사용자가 시스템 설정에서 직접 선택해야 합니다.
- 접근성 서비스: 허용되지 않은 앱 또는 시스템 화면으로 이동했는지 감지하고 홈으로 복귀시키기 위해 필요합니다.
- Usage Access: `UsageStatsManager`로 현재 foreground 앱을 확인하는 보조 감지 방식에 필요합니다.
- Device Admin: Device Owner / LockTask Mode 옵션을 위한 구조만 포함되어 있으며, 일반 설치만으로 활성화되지 않습니다.

## 4. 기본 홈 앱으로 설정하는 방법

1. 앱 최초 실행 화면 또는 보호자 설정 화면에서 `홈 앱 설정`을 누릅니다.
2. Android 설정의 기본 앱 또는 홈 앱 메뉴에서 `키즈 런처`를 선택합니다.
3. 기기 제조사에 따라 `설정 > 앱 > 기본 앱 > 홈 앱` 경로가 다를 수 있습니다.

`AndroidManifest.xml`에는 `MAIN + LAUNCHER`와 `MAIN + HOME + DEFAULT` 인텐트 필터가 모두 구성되어 있어 기본 홈 런처 후보로 표시될 수 있습니다.

## 5. 접근성 서비스 또는 Usage Access 권한이 필요한 이유

일반 런처 앱은 다른 앱의 foreground 전환을 직접 통제할 수 없습니다. 이 MVP는 두 가지 감지 모듈을 분리했습니다.

- `monitor/AppMonitorService.kt`: 사용자가 명시적으로 켠 접근성 서비스가 window 전환 이벤트를 보고 허용 목록 밖 패키지와 최근 실행 화면 진입을 감지합니다.
- `monitor/ForegroundAppDetector.kt`: Usage Access 권한이 있을 때 `UsageStatsManager`로 최근 foreground 패키지를 조회할 수 있습니다.

보호자 설정 화면의 권한 버튼은 시스템 설정을 열기 전에 일시 허용 시간을 부여합니다. 그래서 보호자가 권한 설정으로 이동하는 동작은 제한 로직에 의해 바로 차단되지 않습니다.

## 6. 일반 앱만으로 완전한 탈출 차단이 어려운 이유

Android는 사용자의 명시적 동의 없이 앱이 시스템 전체를 잠그거나 다른 앱 실행을 임의로 막는 것을 허용하지 않습니다. 일반 앱 권한만으로는 다음 동작을 완전히 막기 어렵습니다.

- 최근 앱 화면, 알림창, 전원 메뉴, 일부 제조사 제스처
- 안전 모드, ADB, 앱 삭제 또는 권한 해제
- Android 10 이상에서 백그라운드 상태의 Activity 직접 실행 제한
- 제조사별 설정 화면과 런처 동작 차이

이 프로젝트는 제한을 우회하지 않고, 사용자가 직접 활성화한 접근성 서비스와 Usage Access만 사용합니다. 백그라운드 Activity 실행이 제한되는 경우 접근성 서비스는 먼저 키즈 런처 홈으로 복귀시키고, 런처 탈출 시도에 대해서만 PIN 화면 실행을 시도합니다. 제조사 정책이나 Android 버전에 따라 PIN 화면이 즉시 표시되지 않을 수 있으며, 이 경우 기본 홈 런처로 돌아오는 동작이 안전한 대체 동작입니다.

## 7. Device Owner / LockTask Mode를 사용할 경우 더 강력하게 제어할 수 있는 방식

강한 키오스크 제어가 필요하면 일반 설치 앱이 아니라 Device Owner로 프로비저닝해야 합니다. 이 프로젝트는 `security/KidsDeviceAdminReceiver.kt`와 `monitor/LockTaskController.kt`를 분리해 두었습니다.

Device Owner 구성 예시는 다음과 같습니다.

```bash
adb shell dpm set-device-owner com.example.kidslauncher/.security.KidsDeviceAdminReceiver
```

이 명령은 초기화된 테스트 기기나 관리형 프로비저닝 환경에서만 사용할 수 있습니다. Device Owner가 되면 `DevicePolicyManager.setLockTaskPackages()`로 키즈 런처와 허용 앱을 LockTask 허용 목록에 넣고, Activity에서 `startLockTask()`를 호출해 홈, 최근 앱, 상태바 접근을 더 강하게 제한할 수 있습니다.

운영 배포에서는 Android Enterprise, EMM, QR/NFC 프로비저닝, 공장 초기화 상태의 등록 절차를 설계해야 합니다.

## 8. 향후 개선 사항

- 허용 시간 만료 알림과 보호자 승인 이력
- 앱별 사용 시간 제한과 요일별 스케줄
- 다자녀 프로필
- 원격 보호자 승인
- 권한 상태 진단 화면
- Device Owner 프로비저닝 플로우
- UI 테스트와 접근성 서비스 동작 테스트 보강

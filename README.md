# HoonCraftBill — Paper 26.4.1 (2.0.2-26.4.1-alpha1)

원본 `HoonCraftBill(1).jar`의 활성 메인 클래스 `RealHoon` 및 `Commands`, `EventListener` 바이트코드를 분석하여 기본 발행/우클릭 환전 기능을 새로 작성한 **시험용 호환성 프로젝트**입니다. 원본의 비활성 `Main` 클래스는 이식 대상에서 제외했습니다.

## 요구 사항
- Paper 26.4.1 (API build 79-alpha), Java 25, [VaultUnlocked 2.21.0](https://modrinth.com/plugin/vaultunlocked) 및 Vault 호환 경제 제공 플러그인
- JDK 25 + Gradle 환경에서 `gradle build` (Gradle wrapper 미포함)
- Gradle 빌드 결과: `build/libs/HoonCraftBill-Paper-2.0.2-26.4.1-alpha1.jar`
- [GitHub Releases](https://github.com/pc1412/HoonCraftBill/releases)에서 JAR를 내려받아 테스트 서버의 `plugins/`에 설치하세요. VaultUnlocked와 경제 제공 플러그인도 설치해야 합니다.

## 명령어
- `/bill 1000` 또는 `/지폐 1000`: 금액 출금 후 지폐 발행
- 지폐 주손 우클릭: 입금 후 지폐 소멸
- `/bill legacy`: 구형 지폐 교환 기간 및 잠금 상태 확인
- `/bill reload`: 설정 다시 읽기 (op 또는 `hooncraftbill.admin`)

## 구형 비상지폐 한시적 교환 (v1.0.0 호환)

원본 2015년 JAR의 실제 지폐 명칭과 2줄/3줄 Lore 형식을 확인하여 구형 지폐도 주손 우클릭으로 환전할 수 있게 했습니다. 구형 지폐는 동일 금액 여러 장이 쌓여 있어도 한 번에 한 장씩 환전되며, Vault 입금 성공 후에만 차감합니다. 신형 지폐의 PDC amount+serial 방식은 유지합니다. 부분적이거나 잘못된 신형 PDC가 있는 아이템은 구형 지폐로 간주하지 않습니다.

```yaml
ALLOW_LEGACY_BILLS: true
LEGACY_REDEEM_DAYS: 30
LEGACY_ITEMS: []
```

- 최초 **구형 환전 허용 시**부터 기본 30일(24시간 단위) 동안 환전할 수 있습니다. 기간은 최초 시작 전에 설정하세요(1~3650일).
- 절대 종료 시각은 `plugins/HoonCraftBill/legacy-redemption-deadline.txt`에 UTC ISO-8601 형식으로 기록됩니다. 서버 재시작, 리로드, 기간 설정 변경으로 연장되지 않습니다. 종료 시각 이후에는 자동 잠금, `ALLOW_LEGACY_BILLS: false` 설정 후 리로드하면 즉시 잠금입니다.
- **종료 파일을 삭제하지 마세요.** 삭제하거나 서버 자료를 초기화하면 새로운 기간이 생성될 수 있습니다. 월드 이전·복구 때 플러그인 설정 및 종료 파일도 함께 백업하세요. 손상/읽기 실패 시에는 구형 환전을 잠급니다.
- 기간 종료 후 구형 지폐는 삭제되지 않으며 환전만 차단됩니다. 기간 안에 구형 지폐를 환전한 후 필요하면 `/bill`로 신형 지폐를 다시 발행하세요.
- 기존 `ITEMCODE: 339` (PAPER), `403` (ENCHANTED_BOOK)는 인식합니다. 기존과 신형 재료가 다르거나 예전 여러 재료로 발행했다면 `LEGACY_ITEMS: [PAPER, ENCHANTED_BOOK]`처럼 실제 재료를 명시하세요. 빈 목록이면 원본 ITEMCODE 또는 현재 ITEM을 사용합니다.
- 구형 지폐는 원본에서 발행할 수 있었던 양의 32비트 정수 금액(최대 2,147,483,647)을 인식하며 새 발행 한도와 별도입니다. 성공한 구형 환전은 콘솔 로그에 플레이어 UUID/금액을 기록합니다.
- 구형 지폐는 고유 서명이 없어 이름·재료·Lore 검사로 위조를 완전히 판별할 수 없습니다. 교환 기간 동안 크리에이티브/NBT 수정·복제 권한을 신뢰할 수 있는 사용자로 제한하고 로그를 확인하세요.

## 차이 및 주의
- 구식 숫자 ID 대신 **ITEM 이름** 사용을 권장합니다.
- PDC의 UUID serial은 **위조 방지 서명이 아닙니다**. 관리자/NBT 편집 권한이 있는 사용자가 PDC 복제/수정 가능한 경우 보안 보장이 없으며, 다른 곳에서 복제한 같은 지폐를 중복 환전할 위험이 있습니다. 공개 경제 서버 배포 전에는 일련번호 원장(DB)과 사용 처리 또는 HMAC 검증 및 복제 방지 로직이 필요합니다.
- 현재 소스는 기본 동작을 재현한 초안입니다. Vault 제공자의 트랜잭션 특성, 동시성, 인벤토리 경합 등을 테스트해야 합니다.
- 기존 플러그인의 config.yml을 백업한 후 새 항목을 필요에 맞게 추가하세요. 기존 설정 파일이 있으면 자동으로 덮어쓰지 않습니다.
- 실제 서버에서 Vault 연동, 발행/환전, 인벤토리 경합 및 중복 환전 여부는 아직 검증되지 않았습니다. **운영 경제 서버에 즉시 적용하지 말고 테스트 서버에서 검증하세요.**

## 빌드 검증 및 다운로드
- Java 25 / Paper API 26.4.1.build.79-alpha / VaultUnlockedAPI 2.21
- 최종 배포 JAR는 공식 VaultUnlockedAPI 2.21 JAR를 클래스패스에 둔 Java 25 `javac --release 25` 및 `jar` 명령으로 컴파일·패키징했습니다. 구형 지폐 형식 및 종료시각에 대한 독립 회귀 테스트 27개 통과(직접 JDK 실행). Gradle `check`에도 동일 테스트 실행 작업을 추가했으며 이번 빌드에서는 Gradle 자체를 재실행하지 않았습니다.
- JAR 내부 plugin.yml, config.yml, Java 25 클래스 및 압축 무결성을 확인했습니다.
- [컴파일된 JAR](dist/HoonCraftBill-Paper-2.0.2-26.4.1-alpha1.jar)
- [SHA-256](dist/SHA256SUMS)

컴파일 의존성은 공식 [VaultUnlockedAPI](https://github.com/TheNewEconomy/VaultUnlockedAPI) 2.21입니다. 기존 경제 제공 플러그인 호환성을 위해 클래식 `net.milkbowl.vault.economy` 인터페이스를 유지합니다. VaultUnlocked의 다중 통화 API로 전환한 것은 아닙니다. VaultUnlocked는 서버에서 별도로 설치해야 하며 이 JAR에는 포함하지 않습니다.

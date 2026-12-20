# HoonCraftBill — Paper 26.4.1 (2.0.1-26.4.1-alpha1)

원본 `HoonCraftBill(1).jar`의 활성 메인 클래스 `RealHoon` 및 `Commands`, `EventListener` 바이트코드를 분석하여 기본 발행/우클릭 환전 기능을 새로 작성한 **시험용 호환성 프로젝트**입니다. 원본의 비활성 `Main` 클래스는 이식 대상에서 제외했습니다.

## 요구 사항
- Paper 26.4.1 (API build 79-alpha), Java 25, [VaultUnlocked 2.21.0](https://modrinth.com/plugin/vaultunlocked) 및 Vault 호환 경제 제공 플러그인
- JDK 25 + Gradle 환경에서 `gradle build` (Gradle wrapper 미포함)
- Gradle 빌드 결과: `build/libs/HoonCraftBill-Paper-2.0.1-26.4.1-alpha1.jar`
- [GitHub Releases](https://github.com/pc1412/HoonCraftBill/releases)에서 JAR를 내려받아 테스트 서버의 `plugins/`에 설치하세요. VaultUnlocked와 경제 제공 플러그인도 설치해야 합니다.

## 명령어
- `/bill 1000` 또는 `/지폐 1000`: 금액 출금 후 지폐 발행
- 지폐 주손 우클릭: 입금 후 지폐 소멸
- `/bill reload`: 설정 다시 읽기 (op 또는 `hooncraftbill.admin`)

## 차이 및 주의
- 구식 숫자 ID `339` -> `PAPER`, `403` -> `ENCHANTED_BOOK` 등 **ITEM 이름** 사용.
- 신형 지폐는 PDC amount+serial로 인식합니다. **기존 지폐(lore 기반)는 자동 환전하지 않습니다.** 구형 lore에 숫자만 적어 위조할 수 있는 구조이므로 자동 허용은 위험합니다.
- PDC의 UUID serial은 **위조 방지 서명이 아닙니다**. 관리자/NBT 편집 권한이 있는 사용자가 PDC 복제/수정 가능한 경우 보안 보장이 없으며, 다른 곳에서 복제한 같은 지폐를 중복 환전할 위험이 있습니다. 공개 경제 서버 배포 전에는 일련번호 원장(DB)과 사용 처리 또는 HMAC 검증 및 복제 방지 로직이 필요합니다.
- 현재 소스는 기본 동작을 재현한 초안입니다. Vault 제공자의 트랜잭션 특성, 동시성, 인벤토리 경합 등을 테스트해야 합니다.
- 기존 플러그인의 config.yml을 그대로 덮어쓰지 말고 백업하여 새 설정으로 옮기세요.
- 실제 서버에서 Vault 연동, 발행/환전, 인벤토리 경합 및 중복 환전 여부는 아직 검증되지 않았습니다. **운영 경제 서버에 즉시 적용하지 말고 테스트 서버에서 검증하세요.**

## 빌드 검증 및 다운로드
- Java 25 / Paper API 26.4.1.build.79-alpha / VaultUnlockedAPI 2.21
- 최종 배포 JAR는 공식 VaultUnlockedAPI 2.21 JAR를 클래스패스에 둔 Java 25 `javac --release 25` 및 `jar` 명령으로 컴파일·패키징했습니다. Gradle 설정도 공식 API로 변경했습니다. 이전 VaultAPI 빌드에서는 Gradle 빌드가 성공했지만 최종 API 변경 후 Gradle 재실행은 완료하지 못했습니다. 자동화된 테스트 소스는 없습니다.
- JAR 내부 plugin.yml, config.yml, Java 25 클래스 및 압축 무결성을 확인했습니다.
- [컴파일된 JAR](dist/HoonCraftBill-Paper-2.0.1-26.4.1-alpha1.jar)
- [SHA-256](dist/SHA256SUMS)

컴파일 의존성은 공식 [VaultUnlockedAPI](https://github.com/TheNewEconomy/VaultUnlockedAPI) 2.21입니다. 기존 경제 제공 플러그인 호환성을 위해 클래식 `net.milkbowl.vault.economy` 인터페이스를 유지합니다. VaultUnlocked의 다중 통화 API로 전환한 것은 아닙니다. VaultUnlocked는 서버에서 별도로 설치해야 하며 이 JAR에는 포함하지 않습니다.

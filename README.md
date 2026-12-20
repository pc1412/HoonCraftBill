# HoonCraftBill — Paper 26.4.1 (2.0.1-26.4.1-alpha1)

원본 `HoonCraftBill(1).jar`의 활성 메인 클래스 `RealHoon` 및 `Commands`, `EventListener` 바이트코드를 분석하여 기본 발행/우클릭 환전 기능을 새로 작성한 **시험용 호환성 프로젝트**입니다. 원본의 비활성 `Main` 클래스는 이식 대상에서 제외했습니다.

## 요구 사항
- Paper 26.4.1 (API build 79-alpha), Java 25, Vault 및 Vault 호환 경제 제공 플러그인
- JDK 25 + Gradle 환경에서 `gradle build` (Gradle wrapper 미포함)
- Gradle 빌드 결과: `build/libs/HoonCraftBill-Paper-2.0.1-26.4.1-alpha1.jar`
- [GitHub Releases](https://github.com/pc1412/HoonCraftBill/releases)에서 JAR를 내려받아 테스트 서버의 `plugins/`에 설치하세요. Vault와 경제 제공 플러그인도 설치해야 합니다.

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
- Gradle 9.1.0 / Java 25 / Paper API 26.4.1.build.79-alpha / VaultAPI 1.7
- `gradle clean build` 성공 (원본에는 자동화된 테스트 소스가 없어 test 태스크는 NO-SOURCE).
- JAR 내부 plugin.yml, config.yml, Java 25 클래스 및 압축 무결성을 확인했습니다.
- [컴파일된 JAR](dist/HoonCraftBill-Paper-2.0.1-26.4.1-alpha1.jar)
- [SHA-256](dist/SHA256SUMS)

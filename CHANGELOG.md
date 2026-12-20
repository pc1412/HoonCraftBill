# Changelog

## 2.0.2-26.4.1-alpha1

- Restore the real 2015 v1.0.0 two- and three-line lore banknotes for a configurable, temporary redemption period (30 days by default).
- Persist a fixed deadline; reload/restart cannot renew it. Expiry and manual disabling prevent redemption without deleting notes.
- Preserve single-note PDC redemption; stackable legacy notes are redeemed one at a time only after a successful Vault deposit.
- Recognise legacy ITEMCODE 339/403 and independent legacy material lists. Log legacy payments, expose `/bill legacy` status.
- Correct right-click-air handling while respecting explicit item/block denials.
- Add 27 passing Java regression checks for note parsing and deadline persistence. Actual Paper/Vault server testing remains pending.

## 2.0.1-26.4.1-alpha1

- Pin Paper API to 26.4.1.build.79-alpha.
- Update plugin api-version, release version, Java 25 build metadata and resource version expansion.
- Compile against official VaultUnlockedAPI 2.21 (VaultUnlocked 2.21.0). Use compile-only, non-transitive dependency and preserve the classic Vault economy interface. Existing note format, commands, permissions and configuration are retained.
- No new license assigned; the supplied source did not specify one.
- Compatibility pre-release; live economy-server tests and persistent anti-duplication protections are pending.

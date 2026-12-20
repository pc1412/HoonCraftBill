package net.hooncraft.hooncraftbill;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

/** Dependency-free regression suite; run by Gradle check or directly with java. */
public final class LegacyCompatibilityTest {
    private static int tests;
    private static void check(boolean condition, String message) {
        tests++;
        if (!condition) throw new AssertionError(message);
    }
    private static void accepted(String name, List<String> lore, long value) {
        check(LegacyBill.parse(name, lore).orElse(-1) == value, "Legacy bill expected: " + lore);
    }
    private static void rejected(String name, List<String> lore) {
        check(LegacyBill.parse(name, lore).isEmpty(), "Invalid bill accepted: " + lore);
    }
    public static void main(String[] args) throws Exception {
        // Exact formats recovered from the original v1.0.0 Commands.class.
        accepted("§e지폐", List.of("10000000", "§f훈크래프트 지폐", "§c우클릭시 환전!"), 10000000);
        accepted("§e지폐", List.of("2000", "§c우클릭시 환전!"), 2000);
        accepted("지폐", List.of("§r+0003", "훈크래프트 지폐", "우클릭시 환전!"), 3);
        accepted("§e지폐", List.of("2147483647", "§c우클릭시 환전!"), Integer.MAX_VALUE);
        rejected("종이", List.of("100", "우클릭시 환전!"));
        rejected("지폐", List.of("100"));
        rejected("지폐", List.of("100원", "우클릭시 환전!"));
        rejected("지폐", List.of("100", "위조 설명", "우클릭시 환전!"));
        rejected("지폐", List.of("100", "우클릭하여 사용"));
        rejected("지폐", List.of("-1", "우클릭시 환전!"));
        rejected("지폐", List.of("0", "우클릭시 환전!"));
        rejected("지폐", List.of("2147483648", "우클릭시 환전!"));
        rejected("지폐", List.of("1e6", "우클릭시 환전!"));
        rejected("지폐", List.of("1.5", "우클릭시 환전!"));
        rejected("지폐", List.of("100", "우클릭시 환전!", "추가 설명"));
        rejected("지폐", null);

        Path directory = Files.createTempDirectory("hcb-window-test-");
        Path file = directory.resolve("legacy-redemption-deadline.txt");
        Instant start = Instant.parse("2026-12-20T00:00:00Z");
        try {
            Instant deadline = LegacyRedemptionWindow.loadOrInitialize(file, start, 30);
            check(deadline.equals(start.plus(30, ChronoUnit.DAYS)), "initial deadline");
            check(LegacyRedemptionWindow.isOpen(true, deadline, start), "open at start");
            check(LegacyRedemptionWindow.isOpen(true, deadline, deadline.minusNanos(1)), "open until boundary");
            check(!LegacyRedemptionWindow.isOpen(true, deadline, deadline), "locked at boundary");
            check(!LegacyRedemptionWindow.isOpen(true, deadline, deadline.plusSeconds(1)), "locked after expiry");
            check(!LegacyRedemptionWindow.isOpen(false, deadline, start), "manual lock");
            check(!LegacyRedemptionWindow.isOpen(true, null, start), "missing deadline fails closed");
            check(LegacyRedemptionWindow.loadOrInitialize(file, start.plus(1, ChronoUnit.DAYS), 60).equals(deadline),
                "reload cannot extend deadline");
            check(LegacyRedemptionWindow.loadOrInitialize(file, deadline.plusSeconds(1), 30).equals(deadline),
                "restart after deadline stays locked");
            Files.writeString(file, "invalid");
            boolean failed = false;
            try {
                LegacyRedemptionWindow.loadOrInitialize(file, start, 30);
            } catch (IOException expected) { failed = true; }
            check(failed && Files.readString(file).equals("invalid"), "corrupt state fails closed without reset");
            failed = false;
            try {
                LegacyRedemptionWindow.loadOrInitialize(file, start, 0);
            } catch (IllegalArgumentException expected) { failed = true; }
            check(failed, "invalid duration rejected");
        } finally {
            Files.deleteIfExists(file);
            Files.deleteIfExists(directory);
        }
        System.out.println("Legacy compatibility: " + tests + " checks passed");
    }
}

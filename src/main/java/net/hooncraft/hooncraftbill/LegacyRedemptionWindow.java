package net.hooncraft.hooncraftbill;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.DateTimeException;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

/** Persists a fixed absolute deadline, never resetting it on a normal reload/restart. */
final class LegacyRedemptionWindow {
    private LegacyRedemptionWindow() {}

    static Instant loadOrInitialize(Path file, Instant now, int days) throws IOException {
        if (days < 1 || days > 3650) throw new IllegalArgumentException("LEGACY_REDEEM_DAYS: 1~3650");
        Files.createDirectories(file.toAbsolutePath().getParent());
        if (Files.notExists(file)) {
            Instant deadline = now.plus(days, ChronoUnit.DAYS);
            try {
                Files.writeString(file, deadline.toString() + "\n", StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
            } catch (FileAlreadyExistsException ignored) {
                // An existing deadline always wins.
            }
        }
        // Malformed/unreadable state fails closed rather than granting a fresh window.
        try {
            return Instant.parse(Files.readString(file, StandardCharsets.UTF_8).strip());
        } catch (DateTimeException ex) {
            throw new IOException("Invalid legacy redemption deadline: " + file, ex);
        }
    }

    static boolean isOpen(boolean enabled, Instant deadline, Instant now) {
        return enabled && deadline != null && now.isBefore(deadline);
    }
}

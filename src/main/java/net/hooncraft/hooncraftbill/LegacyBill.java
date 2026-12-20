package net.hooncraft.hooncraftbill;

import java.util.List;
import java.util.OptionalLong;
import java.util.regex.Pattern;

/** Recognises the actual 2015 v1.0.0 Commands.class note format. */
final class LegacyBill {
    private static final Pattern FORMATTING = Pattern.compile("(?i)§[0-9A-FK-ORX]");
    private static final Pattern AMOUNT = Pattern.compile("[+]?[0-9]+");

    private LegacyBill() {}

    private static String plain(String value) {
        return value == null ? "" : FORMATTING.matcher(value).replaceAll("");
    }

    static OptionalLong parse(String name, List<String> lore) {
        if (!"지폐".equals(plain(name)) || lore == null) return OptionalLong.empty();
        if (lore.size() != 2 && lore.size() != 3) return OptionalLong.empty();
        if (lore.size() == 3 && !"훈크래프트 지폐".equals(plain(lore.get(1)))) {
            return OptionalLong.empty();
        }
        if (!"우클릭시 환전!".equals(plain(lore.getLast()))) return OptionalLong.empty();

        String rawAmount = plain(lore.getFirst());
        if (!AMOUNT.matcher(rawAmount).matches()) return OptionalLong.empty();
        try {
            // Original /bill used Integer.parseInt: not the newer issuance cap.
            int amount = Integer.parseInt(rawAmount);
            return amount > 0 ? OptionalLong.of(amount) : OptionalLong.empty();
        } catch (NumberFormatException ex) {
            return OptionalLong.empty();
        }
    }
}

package net.hooncraft.hooncraftbill;

import net.milkbowl.vault.economy.Economy;
import net.milkbowl.vault.economy.EconomyResponse;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.IOException;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.OptionalLong;
import java.util.Set;
import java.util.UUID;

public final class HoonCraftBill extends JavaPlugin implements Listener {
    private Economy economy;
    private NamespacedKey amountKey;
    private NamespacedKey serialKey;
    private Material billMaterial;
    private long maxAmount;
    private boolean showIssuer;
    private boolean allowLegacyBills;
    private Instant legacyDeadline;
    private Set<Material> legacyMaterials = Set.of();
    private static final DateTimeFormatter DEADLINE_FORMAT =
        DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss z").withZone(ZoneId.systemDefault());

    @Override public void onEnable() {
        saveDefaultConfig();
        amountKey = new NamespacedKey(this, "amount");
        serialKey = new NamespacedKey(this, "serial");
        RegisteredServiceProvider<Economy> provider = Bukkit.getServicesManager().getRegistration(Economy.class);
        if (provider == null || provider.getProvider() == null) {
            getLogger().severe("Vault 경제 제공자가 없습니다. Vault와 경제 플러그인을 설치하세요.");
            Bukkit.getPluginManager().disablePlugin(this);
            return;
        }
        economy = provider.getProvider();
        if (!loadSettings()) { Bukkit.getPluginManager().disablePlugin(this); return; }
        Bukkit.getPluginManager().registerEvents(this, this);
        getLogger().info("HoonCraftBill Paper 26.4.1 활성화");
    }

    private boolean loadSettings() {
        // If loading fails, never leave legacy redemption accidentally enabled.
        allowLegacyBills = false;
        legacyDeadline = null;
        legacyMaterials = Set.of();
        reloadConfig();

        // Preserve the two documented legacy numeric item IDs when migrating a v1 config.
        Material oldMaterial = null;
        if (getConfig().contains("ITEMCODE", true)) {
            oldMaterial = switch (getConfig().getInt("ITEMCODE", -1)) {
                case 339 -> Material.PAPER;
                case 403 -> Material.ENCHANTED_BOOK;
                default -> null;
            };
            if (oldMaterial == null) {
                getLogger().warning("알 수 없는 ITEMCODE: 현대식 ITEM 및 LEGACY_ITEMS를 설정하세요.");
            }
        }
        String materialName = getConfig().contains("ITEM", true)
            ? getConfig().getString("ITEM")
            : oldMaterial == null ? "PAPER" : oldMaterial.name();
        Material material = materialName == null ? null : Material.matchMaterial(materialName);
        if (material == null || material.isAir() || !material.isItem()) {
            getLogger().severe("config.yml 의 ITEM 아이템 이름이 잘못되었습니다.");
            return false;
        }
        long configuredMax = getConfig().getLong("MAX_AMOUNT", 1000000000L);
        if (configuredMax < 1) { getLogger().severe("MAX_AMOUNT는 1 이상이어야 합니다."); return false; }
        billMaterial = material;
        showIssuer = getConfig().getBoolean("SETLORE", true);
        maxAmount = configuredMax;

        // Match historical materials independently of the new issuance material.
        if (!getConfig().isList("LEGACY_ITEMS")) {
            getLogger().warning("LEGACY_ITEMS는 목록이어야 합니다. 구형 환전을 잠급니다.");
            return true;
        }
        List<?> configuredLegacy = getConfig().getList("LEGACY_ITEMS", List.of());
        Set<Material> accepted = EnumSet.noneOf(Material.class);
        if (configuredLegacy.isEmpty()) {
            if (getConfig().contains("ITEMCODE", true) && oldMaterial == null) {
                getLogger().warning("구형 ITEMCODE가 확인되지 않아 구형 환전을 잠급니다. LEGACY_ITEMS를 지정하세요.");
                return true;
            }
            accepted.add(oldMaterial != null ? oldMaterial : material);
        } else {
            for (Object value : configuredLegacy) {
                Material legacy = value instanceof String name ? Material.matchMaterial(name) : null;
                if (legacy == null || legacy.isAir() || !legacy.isItem()) {
                    getLogger().warning("잘못된 LEGACY_ITEMS: " + value + ". 구형 환전을 잠급니다.");
                    return true;
                }
                accepted.add(legacy);
            }
        }
        legacyMaterials = Set.copyOf(accepted);

        if (!getConfig().getBoolean("ALLOW_LEGACY_BILLS", true)) {
            getLogger().info("구형 지폐 환전이 수동으로 잠겼습니다.");
            return true;
        }
        int days = getConfig().getInt("LEGACY_REDEEM_DAYS", 30);
        try {
            legacyDeadline = LegacyRedemptionWindow.loadOrInitialize(
                getDataFolder().toPath().resolve("legacy-redemption-deadline.txt"), Instant.now(), days);
            allowLegacyBills = true;
            if (legacyOpen()) {
                getLogger().warning("구형 지폐 임시 환전 허용: " + DEADLINE_FORMAT.format(legacyDeadline)
                    + "까지. 구형 지폐에는 위조 방지 서명이 없습니다.");
            } else {
                getLogger().info("구형 지폐 환전 기간 종료: " + DEADLINE_FORMAT.format(legacyDeadline));
            }
        } catch (IOException | IllegalArgumentException ex) {
            getLogger().severe("구형 환전 기간 설정/저장 실패 — 구형 지폐 환전 잠금: " + ex.getMessage());
        }
        return true;
    }

    private boolean legacyOpen() {
        return LegacyRedemptionWindow.isOpen(allowLegacyBills, legacyDeadline, Instant.now());
    }

    private String legacyStatus() {
        if (legacyDeadline == null || !allowLegacyBills) return "§c구형 지폐 환전이 잠겼습니다.";
        return (legacyOpen() ? "§a구형 지폐 환전 종료 예정: " : "§c구형 지폐 환전 기간 종료: ")
            + DEADLINE_FORMAT.format(legacyDeadline);
    }

    @Override public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 1 && args[0].equalsIgnoreCase("legacy")) {
            sender.sendMessage(legacyStatus());
            return true;
        }
        if (args.length == 1 && args[0].equalsIgnoreCase("reload")) {
            if (!sender.hasPermission("hooncraftbill.admin")) { sender.sendMessage("§c권한이 없습니다."); return true; }
            sender.sendMessage(loadSettings() ? "§aHoonCraftBill 설정을 다시 읽었습니다." : "§c설정 오류: 로그를 확인하세요.");
            return true;
        }
        if (!(sender instanceof Player player)) { sender.sendMessage("플레이어만 지폐를 발행할 수 있습니다."); return true; }
        if (!player.hasPermission("hooncraftbill.use")) { player.sendMessage("§c권한이 없습니다."); return true; }
        if (args.length != 1) { player.sendMessage("§e사용법: /bill <정수 금액> | /bill legacy | /bill reload"); return true; }
        long amount;
        try { amount = Long.parseLong(args[0]); }
        catch (NumberFormatException e) { player.sendMessage("§c금액은 정수로 입력하세요."); return true; }
        if (amount < 1 || amount > maxAmount) { player.sendMessage("§c발행 가능 금액: 1 ~ " + maxAmount); return true; }
        if (economy.getBalance(player) < amount) { player.sendMessage("§c잔액이 부족합니다."); return true; }
        ItemStack bill = createBill(amount, player.getName());
        if (player.getInventory().firstEmpty() == -1) { player.sendMessage("§c인벤토리 빈칸이 필요합니다."); return true; }
        EconomyResponse response = economy.withdrawPlayer(player, amount);
        if (!response.transactionSuccess()) { player.sendMessage("§c출금 실패: " + response.errorMessage); return true; }
        Map<Integer, ItemStack> leftovers = player.getInventory().addItem(bill);
        if (!leftovers.isEmpty()) {
            EconomyResponse refund = economy.depositPlayer(player, amount);
            if (!refund.transactionSuccess()) getLogger().severe("지폐 지급 실패 + 환불 실패: " + player.getUniqueId() + " " + amount);
            player.sendMessage("§c지폐를 지급하지 못했습니다. 환불 결과를 관리자에게 확인하세요.");
            return true;
        }
        player.sendMessage("§a" + amount + "원 지폐를 발행했습니다.");
        return true;
    }

    private ItemStack createBill(long amount, String issuer) {
        ItemStack item = new ItemStack(billMaterial);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName("§e지폐");
        List<String> lore = new ArrayList<>();
        lore.add("§f" + amount + "원");
        if (showIssuer) lore.add("§7" + issuer + "님께서 발행하셨습니다.");
        lore.add("§c우클릭하여 사용");
        meta.setLore(lore);
        meta.getPersistentDataContainer().set(amountKey, PersistentDataType.LONG, amount);
        meta.getPersistentDataContainer().set(serialKey, PersistentDataType.STRING, UUID.randomUUID().toString());
        item.setItemMeta(meta);
        return item;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onRedeem(PlayerInteractEvent event) {
        Action action = event.getAction();
        if (action != Action.RIGHT_CLICK_AIR && action != Action.RIGHT_CLICK_BLOCK) return;
        if (event.getHand() != EquipmentSlot.HAND) return;
        // An air interaction has no clicked block, so isCancelled() can be true
        // even when item use is permitted. Respect explicit item/block denials.
        if (event.useItemInHand() == Event.Result.DENY
            || (action == Action.RIGHT_CLICK_BLOCK && event.useInteractedBlock() == Event.Result.DENY)) return;

        Player player = event.getPlayer();
        ItemStack item = player.getInventory().getItemInMainHand();
        if (item.getAmount() <= 0 || !item.hasItemMeta()) return;
        ItemMeta meta = item.getItemMeta();
        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        boolean hasModernKeys = pdc.has(amountKey) || pdc.has(serialKey);
        long amount;
        boolean legacy;
        if (hasModernKeys) {
            // Never fall back to the unsigned legacy path if modern metadata is incomplete.
            if (item.getType() != billMaterial || !pdc.has(amountKey, PersistentDataType.LONG)
                || !pdc.has(serialKey, PersistentDataType.STRING)) return;
            Long stored = pdc.get(amountKey, PersistentDataType.LONG);
            String serial = pdc.get(serialKey, PersistentDataType.STRING);
            if (stored == null || stored <= 0 || stored > maxAmount || serial == null || serial.isBlank()) return;
            amount = stored;
            legacy = false;
        } else {
            if (!legacyMaterials.contains(item.getType()) || !meta.hasDisplayName() || !meta.hasLore()) return;
            OptionalLong parsed = LegacyBill.parse(meta.getDisplayName(), meta.getLore());
            if (parsed.isEmpty()) return;
            amount = parsed.getAsLong();
            legacy = true;
        }

        event.setCancelled(true);
        if (legacy && !legacyOpen()) {
            player.sendMessage(legacyStatus());
            return;
        }
        if (!legacy && item.getAmount() != 1) {
            player.sendMessage("§c중첩된 신형 지폐는 사용할 수 없습니다.");
            return;
        }
        EconomyResponse result = economy.depositPlayer(player, amount);
        if (!result.transactionSuccess()) {
            player.sendMessage("§c입금 실패: " + result.errorMessage);
            return;
        }
        // Legacy notes can be stacked: consume precisely one after successful payment.
        if (item.getAmount() == 1) {
            player.getInventory().setItemInMainHand(null);
        } else {
            ItemStack remaining = item.clone();
            remaining.setAmount(item.getAmount() - 1);
            player.getInventory().setItemInMainHand(remaining);
        }
        if (legacy) {
            getLogger().info("LEGACY_REDEEM player=" + player.getUniqueId() + " amount=" + amount);
        }
        player.sendMessage("§a" + amount + "원을 입금했습니다.");
    }
}

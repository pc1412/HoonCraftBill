package net.hooncraft.hooncraftbill;

import net.milkbowl.vault.economy.Economy;
import net.milkbowl.vault.economy.EconomyResponse;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class HoonCraftBill extends JavaPlugin implements Listener {
    private Economy economy;
    private NamespacedKey amountKey;
    private NamespacedKey serialKey;
    private Material billMaterial;
    private long maxAmount;
    private boolean showIssuer;

    @Override public void onEnable() {
        saveDefaultConfig();
        amountKey = new NamespacedKey(this, "amount");
        serialKey = new NamespacedKey(this, "serial");
        if (!loadSettings()) { Bukkit.getPluginManager().disablePlugin(this); return; }
        RegisteredServiceProvider<Economy> provider = Bukkit.getServicesManager().getRegistration(Economy.class);
        if (provider == null || provider.getProvider() == null) {
            getLogger().severe("Vault 경제 제공자가 없습니다. Vault와 경제 플러그인을 설치하세요.");
            Bukkit.getPluginManager().disablePlugin(this);
            return;
        }
        economy = provider.getProvider();
        Bukkit.getPluginManager().registerEvents(this, this);
        getLogger().info("HoonCraftBill Paper 26.4.1 활성화");
    }

    private boolean loadSettings() {
        reloadConfig();
        Material material = Material.matchMaterial(getConfig().getString("ITEM", "PAPER"));
        if (material == null || material.isAir() || !material.isItem()) {
            getLogger().severe("config.yml 의 ITEM 아이템 이름이 잘못되었습니다.");
            return false;
        }
        billMaterial = material;
        showIssuer = getConfig().getBoolean("SETLORE", true);
        maxAmount = getConfig().getLong("MAX_AMOUNT", 1000000000L);
        if (maxAmount < 1) { getLogger().severe("MAX_AMOUNT는 1 이상이어야 합니다."); return false; }
        return true;
    }

    @Override public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 1 && args[0].equalsIgnoreCase("reload")) {
            if (!sender.hasPermission("hooncraftbill.admin")) { sender.sendMessage("§c권한이 없습니다."); return true; }
            sender.sendMessage(loadSettings() ? "§aHoonCraftBill 설정을 다시 읽었습니다." : "§c설정 오류: 로그를 확인하세요.");
            return true;
        }
        if (!(sender instanceof Player player)) { sender.sendMessage("플레이어만 지폐를 발행할 수 있습니다."); return true; }
        if (!player.hasPermission("hooncraftbill.use")) { player.sendMessage("§c권한이 없습니다."); return true; }
        if (args.length != 1) { player.sendMessage("§e사용법: /bill <정수 금액>  또는 /bill reload"); return true; }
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

    @EventHandler(ignoreCancelled = true)
    public void onRedeem(PlayerInteractEvent event) {
        Action action = event.getAction();
        if (action != Action.RIGHT_CLICK_AIR && action != Action.RIGHT_CLICK_BLOCK) return;
        if (event.getHand() != EquipmentSlot.HAND) return;
        Player player = event.getPlayer();
        ItemStack item = player.getInventory().getItemInMainHand();
        if (item.getType() != billMaterial || !item.hasItemMeta()) return;
        ItemMeta meta = item.getItemMeta();
        Long amount = meta.getPersistentDataContainer().get(amountKey, PersistentDataType.LONG);
        String serial = meta.getPersistentDataContainer().get(serialKey, PersistentDataType.STRING);
        if (amount == null || amount <= 0 || amount > maxAmount || serial == null) return;
        event.setCancelled(true);
        // 일반적인 종이 중첩을 방지하고 단일 지폐만 사용합니다.
        if (item.getAmount() != 1) { player.sendMessage("§c중첩된 지폐는 사용할 수 없습니다."); return; }
        EconomyResponse result = economy.depositPlayer(player, amount);
        if (!result.transactionSuccess()) { player.sendMessage("§c입금 실패: " + result.errorMessage); return; }
        player.getInventory().setItemInMainHand(null);
        player.sendMessage("§a" + amount + "원을 입금했습니다.");
    }
}

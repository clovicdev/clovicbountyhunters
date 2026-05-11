package me.clovic.bountyhunter.ui;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import me.clovic.bountyhunter.model.BountyRecord;
import me.clovic.bountyhunter.model.BountySortMode;
import me.clovic.bountyhunter.model.BountyTier;
import me.clovic.bountyhunter.services.BountyManager;
import me.clovic.bountyhunter.text.TextUtil;
import me.clovic.bountyhunter.tracking.TrackingService;
import me.clovic.bountyhunter.util.ItemUtil;
import me.clovic.bountyhunter.util.NumberFormatUtil;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

public final class BountyBoardGUI implements Listener {
    private static final int INVENTORY_SIZE = 54;
    private static final int FILTER_SLOT = 49;

    private final JavaPlugin plugin;
    private final BountyManager bountyManager;
    private final TrackingService trackingService;
    private final NamespacedKey bountyTargetKey;

    public BountyBoardGUI(JavaPlugin plugin, BountyManager bountyManager, TrackingService trackingService) {
        this.plugin = plugin;
        this.bountyManager = bountyManager;
        this.trackingService = trackingService;
        this.bountyTargetKey = new NamespacedKey(plugin, "bounty_board_target");
    }

    public void open(Player player, BountySortMode mode) {
        BoardHolder holder = new BoardHolder(mode);
        Inventory inventory = Bukkit.createInventory(holder, INVENTORY_SIZE, TextUtil.format("&#8f52ffBounty Board"));
        holder.inventory = inventory;

        List<BountyRecord> records = bountyManager.top(45, mode.comparator());
        for (int index = 0; index < records.size(); index++) {
            inventory.setItem(index, createBountyItem(records.get(index)));
        }

        ItemStack filler = ItemUtil.item(Material.GRAY_STAINED_GLASS_PANE, "&8", List.of(), null);
        for (int slot = 45; slot < INVENTORY_SIZE; slot++) {
            inventory.setItem(slot, filler);
        }

        inventory.setItem(FILTER_SLOT, ItemUtil.item(
            Material.HOPPER,
            "&#ffd166Filter",
            List.of("&7Current: &f" + mode.displayName(), "&7Click to switch sorting."),
            null
        ));

        player.openInventory(inventory);
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        if (!(event.getInventory().getHolder() instanceof BoardHolder holder)) {
            return;
        }

        event.setCancelled(true);
        if (event.getRawSlot() < 0 || event.getRawSlot() >= INVENTORY_SIZE) {
            return;
        }

        if (event.getRawSlot() == FILTER_SLOT) {
            open(player, holder.mode.next());
            return;
        }

        ItemStack clicked = event.getCurrentItem();
        Optional<UUID> targetId = readTargetId(clicked);
        if (targetId.isEmpty()) {
            return;
        }

        bountyManager.getBounty(targetId.get()).ifPresent(record -> {
            BountyTier tier = bountyManager.getTier(record.targetId());
            if (!tier.atLeast(BountyTier.GOLD)) {
                TextUtil.send(player, "&cTracking is only available for gold tier targets and higher.");
                return;
            }
            player.getInventory().addItem(trackingService.createTrackingCompass(record));
            TextUtil.send(player, "&#8f52ffUnderworld compass locked onto &f" + record.targetName() + "&#8f52ff.");
        });
    }

    private ItemStack createBountyItem(BountyRecord record) {
        ItemStack head = new ItemStack(Material.PLAYER_HEAD);
        SkullMeta meta = (SkullMeta) head.getItemMeta();
        if (meta == null) {
            return head;
        }

        OfflinePlayer target = Bukkit.getOfflinePlayer(record.targetId());
        meta.setOwningPlayer(target);
        BountyTier tier = bountyManager.getTier(record.targetId());
        meta.setDisplayName(TextUtil.format(tier.color() + record.targetName()));
        meta.setLore(List.of(
            TextUtil.format("&7Value: &f$" + NumberFormatUtil.money(record.amount())),
            TextUtil.format("&7Tier: &f" + tier.displayName()),
            TextUtil.format("&7Threshold scale: &f" + NumberFormatUtil.money(bountyManager.thresholdService().economyMultiplier()) + "x"),
            TextUtil.format(tier.atLeast(BountyTier.GOLD) ? "&8Click to receive a tracking compass." : "&8Tracking unlocks at gold tier.")
        ));
        meta.getPersistentDataContainer().set(bountyTargetKey, PersistentDataType.STRING, record.targetId().toString());
        head.setItemMeta(meta);
        return head;
    }

    private Optional<UUID> readTargetId(ItemStack item) {
        if (item == null || !item.hasItemMeta()) {
            return Optional.empty();
        }

        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return Optional.empty();
        }

        String rawId = meta.getPersistentDataContainer().get(bountyTargetKey, PersistentDataType.STRING);
        if (rawId == null) {
            return Optional.empty();
        }

        try {
            return Optional.of(UUID.fromString(rawId));
        } catch (IllegalArgumentException exception) {
            return Optional.empty();
        }
    }

    private static final class BoardHolder implements InventoryHolder {
        private final BountySortMode mode;
        private Inventory inventory;

        private BoardHolder(BountySortMode mode) {
            this.mode = mode;
        }

        @Override
        public Inventory getInventory() {
            return inventory;
        }
    }
}

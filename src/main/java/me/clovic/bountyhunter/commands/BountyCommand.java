package me.clovic.bountyhunter.commands;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.CompletionException;
import me.clovic.bountyhunter.economy.EconomyService;
import me.clovic.bountyhunter.model.BountyRecord;
import me.clovic.bountyhunter.model.BountySortMode;
import me.clovic.bountyhunter.model.BountyUpdateResult;
import me.clovic.bountyhunter.services.BountyManager;
import me.clovic.bountyhunter.text.TextUtil;
import me.clovic.bountyhunter.ui.BountyBoardGUI;
import me.clovic.bountyhunter.ui.PosterService;
import me.clovic.bountyhunter.util.NumberFormatUtil;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

public final class BountyCommand implements TabExecutor {
    private final JavaPlugin plugin;
    private final BountyManager bountyManager;
    private final EconomyService economyService;
    private final BountyBoardGUI bountyBoardGUI;
    private final PosterService posterService;

    public BountyCommand(JavaPlugin plugin, BountyManager bountyManager, EconomyService economyService,
                         BountyBoardGUI bountyBoardGUI, PosterService posterService) {
        this.plugin = plugin;
        this.bountyManager = bountyManager;
        this.economyService = economyService;
        this.bountyBoardGUI = bountyBoardGUI;
        this.posterService = posterService;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            sendUsage(sender, label);
            return true;
        }

        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "set" -> handleSet(sender, label, args);
            case "list" -> handleList(sender);
            case "poster" -> handlePoster(sender, label, args);
            case "admin" -> handleAdmin(sender, label, args);
            default -> sendUsage(sender, label);
        }
        return true;
    }

    private void handleSet(CommandSender sender, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            TextUtil.send(sender, "&cOnly players can fund bounties.");
            return;
        }
        if (!player.hasPermission("clovic.use")) {
            TextUtil.send(player, "&cYou do not have permission to use bounties.");
            return;
        }
        if (args.length < 3) {
            TextUtil.send(player, "&cUsage: /" + label + " set <player> <amount>");
            return;
        }

        OfflinePlayer target = Bukkit.getOfflinePlayer(args[1]);
        if (!target.hasPlayedBefore() && !target.isOnline()) {
            TextUtil.send(player, "&cThat player has not joined this server.");
            return;
        }
        if (target.getUniqueId().equals(player.getUniqueId())) {
            TextUtil.send(player, "&cYou cannot place a bounty on yourself.");
            return;
        }

        double amount = parseAmount(args[2]);
        double minimumBounty = plugin.getConfig().getDouble("settings.minimum-bounty", 1000.0D);
        if (amount < minimumBounty) {
            TextUtil.send(player, "&cMinimum bounty: &f$" + NumberFormatUtil.money(minimumBounty));
            return;
        }
        if (!economyService.has(player, amount)) {
            TextUtil.send(player, "&cYou do not have enough money.");
            return;
        }
        if (!economyService.withdraw(player, amount)) {
            TextUtil.send(player, "&cThe economy provider rejected this transaction.");
            return;
        }

        UUID targetId = target.getUniqueId();
        bountyManager.addBounty(targetId, target.getName() == null ? args[1] : target.getName(), amount)
            .thenAccept(result -> Bukkit.getScheduler().runTask(plugin, () -> announceBountyUpdate(player, result, amount)))
            .exceptionally(exception -> {
                Bukkit.getScheduler().runTask(plugin, () -> {
                    bountyManager.deductBounty(targetId, amount);
                    economyService.deposit(player, amount);
                    TextUtil.send(player, "&cBounty storage failed. Your funds were returned.");
                    plugin.getLogger().warning("Failed to save bounty: " + unwrap(exception).getMessage());
                });
                return null;
            });
    }

    private void announceBountyUpdate(Player player, BountyUpdateResult result, double contribution) {
        BountyRecord record = result.record();
        TextUtil.send(player, "&#8f52ffBounty added: &f$" + NumberFormatUtil.money(contribution)
            + " &#8f52ffon &f" + record.targetName() + "&#8f52ff.");
        if (result.upgraded()) {
            Bukkit.broadcastMessage(TextUtil.format(result.newTier().color() + record.targetName()
                + " &7has advanced to &f" + result.newTier().displayName()
                + " &7with a bounty of &f$" + NumberFormatUtil.money(record.amount()) + "&7."));
        }
    }

    private void handleList(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            TextUtil.send(sender, "&cOnly players can open the bounty board.");
            return;
        }
        if (!player.hasPermission("clovic.use")) {
            TextUtil.send(player, "&cYou do not have permission to use bounties.");
            return;
        }
        bountyBoardGUI.open(player, BountySortMode.HIGHEST_VALUE);
    }

    private void handlePoster(CommandSender sender, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            TextUtil.send(sender, "&cOnly players can create wanted posters.");
            return;
        }
        if (!player.hasPermission("clovic.poster")) {
            TextUtil.send(player, "&cYou do not have permission to create wanted posters.");
            return;
        }
        if (args.length < 2) {
            TextUtil.send(player, "&cUsage: /" + label + " poster <player>");
            return;
        }

        OfflinePlayer target = Bukkit.getOfflinePlayer(args[1]);
        bountyManager.getBounty(target.getUniqueId()).ifPresentOrElse(record -> {
            player.getInventory().addItem(posterService.createPoster(player.getWorld(), record, bountyManager.getTier(record.targetId())));
            TextUtil.send(player, "&#9b7653Wanted poster created for &f" + record.targetName() + "&#9b7653.");
        }, () -> TextUtil.send(player, "&cThat player does not have an active bounty."));
    }

    private void handleAdmin(CommandSender sender, String label, String[] args) {
        if (!sender.hasPermission("clovic.admin")) {
            TextUtil.send(sender, "&cYou do not have permission to administer bounties.");
            return;
        }
        if (args.length < 2 || !args[1].equalsIgnoreCase("clear")) {
            TextUtil.send(sender, "&cUsage: /" + label + " admin clear [player]");
            return;
        }

        if (args.length >= 3) {
            OfflinePlayer target = Bukkit.getOfflinePlayer(args[2]);
            UUID targetId = target.getUniqueId();
            bountyManager.removeBounty(targetId)
                .thenRun(() -> Bukkit.getScheduler().runTask(plugin, () -> TextUtil.send(sender, "&aCleared bounty data for &f" + args[2] + "&a.")))
                .exceptionally(exception -> {
                    Bukkit.getScheduler().runTask(plugin, () -> TextUtil.send(sender, "&cFailed to clear bounty data."));
                    return null;
                });
            return;
        }

        bountyManager.clearAll()
            .thenRun(() -> Bukkit.getScheduler().runTask(plugin, () -> TextUtil.send(sender, "&aCleared all bounty data.")))
            .exceptionally(exception -> {
                Bukkit.getScheduler().runTask(plugin, () -> TextUtil.send(sender, "&cFailed to clear bounty data."));
                return null;
            });
    }

    private void sendUsage(CommandSender sender, String label) {
        TextUtil.send(sender, "&#8f52ff/" + label + " set <player> <amount>");
        TextUtil.send(sender, "&#8f52ff/" + label + " list");
        TextUtil.send(sender, "&#8f52ff/" + label + " poster <player>");
        if (sender.hasPermission("clovic.admin")) {
            TextUtil.send(sender, "&#8f52ff/" + label + " admin clear [player]");
        }
    }

    private double parseAmount(String input) {
        try {
            String normalized = input.replace(",", "").toLowerCase(Locale.ROOT);
            double multiplier = 1.0D;
            if (normalized.endsWith("k")) {
                multiplier = 1_000.0D;
                normalized = normalized.substring(0, normalized.length() - 1);
            } else if (normalized.endsWith("m")) {
                multiplier = 1_000_000.0D;
                normalized = normalized.substring(0, normalized.length() - 1);
            }
            return Math.max(0.0D, Double.parseDouble(normalized) * multiplier);
        } catch (NumberFormatException exception) {
            return -1.0D;
        }
    }

    private Throwable unwrap(Throwable throwable) {
        return throwable instanceof CompletionException && throwable.getCause() != null ? throwable.getCause() : throwable;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> suggestions = new ArrayList<>();
        if (args.length == 1) {
            suggestions.add("set");
            suggestions.add("list");
            suggestions.add("poster");
            if (sender.hasPermission("clovic.admin")) {
                suggestions.add("admin");
            }
            return filter(suggestions, args[0]);
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("admin") && sender.hasPermission("clovic.admin")) {
            suggestions.add("clear");
            return filter(suggestions, args[1]);
        }
        if ((args.length == 2 && (args[0].equalsIgnoreCase("set") || args[0].equalsIgnoreCase("poster")))
            || (args.length == 3 && args[0].equalsIgnoreCase("admin") && args[1].equalsIgnoreCase("clear"))) {
            for (Player player : Bukkit.getOnlinePlayers()) {
                suggestions.add(player.getName());
            }
            return filter(suggestions, args[args.length - 1]);
        }
        return suggestions;
    }

    private List<String> filter(List<String> values, String token) {
        String lowerToken = token.toLowerCase(Locale.ROOT);
        return values.stream()
            .filter(value -> value.toLowerCase(Locale.ROOT).startsWith(lowerToken))
            .toList();
    }
}

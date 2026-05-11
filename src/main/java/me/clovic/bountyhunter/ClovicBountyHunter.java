package me.clovic.bountyhunter;

import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.atomic.AtomicInteger;
import me.clovic.bountyhunter.commands.BountyCommand;
import me.clovic.bountyhunter.data.FallbackStorage;
import me.clovic.bountyhunter.data.IDataStorage;
import me.clovic.bountyhunter.data.MySQLStorage;
import me.clovic.bountyhunter.data.YAMLStorage;
import me.clovic.bountyhunter.economy.EconomyService;
import me.clovic.bountyhunter.expansion.BountyExpansion;
import me.clovic.bountyhunter.integration.RelationshipService;
import me.clovic.bountyhunter.listeners.BountyValidationListener;
import me.clovic.bountyhunter.listeners.DeathListener;
import me.clovic.bountyhunter.protection.NoOpProtectionService;
import me.clovic.bountyhunter.protection.ProtectionService;
import me.clovic.bountyhunter.protection.WorldGuardProtectionService;
import me.clovic.bountyhunter.services.BountyBroadcastService;
import me.clovic.bountyhunter.services.BountyManager;
import me.clovic.bountyhunter.services.TierThresholdService;
import me.clovic.bountyhunter.tracking.TrackingService;
import me.clovic.bountyhunter.ui.BountyBoardGUI;
import me.clovic.bountyhunter.ui.PosterService;
import me.clovic.bountyhunter.util.TaskRegistry;
import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;

public final class ClovicBountyHunter extends JavaPlugin {
    private static ClovicBountyHunter instance;

    private final TaskRegistry taskRegistry = new TaskRegistry();
    private ExecutorService ioExecutor;
    private IDataStorage storage;
    private EconomyService economyService;
    private BountyManager bountyManager;
    private Object bountySafeFlag;
    private Runnable placeholderUnregister = () -> {
    };

    public static ClovicBountyHunter instance() {
        return instance;
    }

    @Override
    public void onLoad() {
        instance = this;
        if (Bukkit.getPluginManager().getPlugin("WorldGuard") != null) {
            bountySafeFlag = WorldGuardProtectionService.registerBountySafeFlag(this);
        }
    }

    @Override
    public void onEnable() {
        saveDefaultConfig();

        ioExecutor = Executors.newFixedThreadPool(4, new BountyThreadFactory());
        economyService = new EconomyService(this);
        if (!economyService.setupEconomy()) {
            getLogger().severe("Vault economy setup failed. Install Vault and a compatible economy provider.");
            Bukkit.getPluginManager().disablePlugin(this);
            return;
        }

        storage = createStorage();
        TierThresholdService thresholdService = new TierThresholdService(getConfig());
        bountyManager = new BountyManager(this, storage, thresholdService);
        ProtectionService protectionService = createProtectionService();
        TrackingService trackingService = new TrackingService(this, bountyManager, protectionService, taskRegistry);
        BountyBroadcastService broadcastService = new BountyBroadcastService(this, bountyManager, taskRegistry);
        PosterService posterService = new PosterService(ioExecutor);
        BountyBoardGUI bountyBoardGUI = new BountyBoardGUI(this, bountyManager, trackingService);
        RelationshipService relationshipService = new RelationshipService();
        BountyValidationListener validationListener = new BountyValidationListener(this, bountyManager, protectionService, relationshipService);

        getServer().getPluginManager().registerEvents(bountyBoardGUI, this);
        getServer().getPluginManager().registerEvents(validationListener, this);
        getServer().getPluginManager().registerEvents(new DeathListener(this, bountyManager, economyService, trackingService, validationListener), this);

        BountyCommand bountyCommand = new BountyCommand(this, bountyManager, economyService, bountyBoardGUI, posterService);
        Objects.requireNonNull(getCommand("bounty"), "bounty command").setExecutor(bountyCommand);
        Objects.requireNonNull(getCommand("bounty"), "bounty command").setTabCompleter(bountyCommand);

        registerPlaceholderExpansion();
        trackingService.start();
        broadcastService.start();

        bountyManager.load().whenComplete((ignored, exception) -> {
            if (exception != null) {
                getLogger().severe("Bounty storage failed to load: " + exception.getMessage());
                return;
            }
            getLogger().info("Loaded " + bountyManager.allBounties().size() + " active bounties.");
        });
    }

    @Override
    public void onDisable() {
        placeholderUnregister.run();
        taskRegistry.cancelAll();
        if (storage != null) {
            storage.close();
        }
        if (ioExecutor != null) {
            ioExecutor.shutdownNow();
        }
        instance = null;
    }

    public BountyManager bountyManager() {
        return bountyManager;
    }

    private IDataStorage createStorage() {
        String storageType = getConfig().getString("storage.type", "yaml");
        if ("mysql".equalsIgnoreCase(storageType)) {
            try {
                return new FallbackStorage(
                    new MySQLStorage(getConfig().getConfigurationSection("storage.mysql"), ioExecutor),
                    new YAMLStorage(this, ioExecutor),
                    getLogger()
                );
            } catch (RuntimeException exception) {
                getLogger().warning("MySQL initialization failed. Falling back to YAML storage: " + exception.getMessage());
            }
        }
        return new YAMLStorage(this, ioExecutor);
    }

    private ProtectionService createProtectionService() {
        Plugin worldGuard = Bukkit.getPluginManager().getPlugin("WorldGuard");
        Plugin worldEdit = Bukkit.getPluginManager().getPlugin("WorldEdit");
        if (worldGuard != null && worldGuard.isEnabled() && worldEdit != null && worldEdit.isEnabled()) {
            return new WorldGuardProtectionService(bountySafeFlag);
        }
        getLogger().warning("WorldGuard or WorldEdit is not enabled. Region safety checks are limited to world PvP state.");
        return new NoOpProtectionService();
    }

    private void registerPlaceholderExpansion() {
        Plugin placeholderApi = Bukkit.getPluginManager().getPlugin("PlaceholderAPI");
        if (placeholderApi != null && placeholderApi.isEnabled()) {
            BountyExpansion expansion = new BountyExpansion(bountyManager);
            expansion.register();
            placeholderUnregister = expansion::unregister;
        }
    }

    private static final class BountyThreadFactory implements ThreadFactory {
        private final AtomicInteger counter = new AtomicInteger();

        @Override
        public Thread newThread(Runnable runnable) {
            Thread thread = new Thread(runnable, "ClovicBountyHunter-IO-" + counter.incrementAndGet());
            thread.setDaemon(true);
            return thread;
        }
    }
}

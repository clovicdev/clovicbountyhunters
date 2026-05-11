package me.clovic.bountyhunter.ui;

import java.util.List;
import java.util.concurrent.Executor;
import me.clovic.bountyhunter.model.BountyRecord;
import me.clovic.bountyhunter.model.BountyTier;
import me.clovic.bountyhunter.text.TextUtil;
import me.clovic.bountyhunter.util.NumberFormatUtil;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.MapMeta;
import org.bukkit.map.MapRenderer;
import org.bukkit.map.MapView;

public final class PosterService {
    private final Executor executor;

    public PosterService(Executor executor) {
        this.executor = executor;
    }

    public ItemStack createPoster(World world, BountyRecord record, BountyTier tier) {
        MapView mapView = Bukkit.createMap(world);
        for (MapRenderer renderer : mapView.getRenderers()) {
            mapView.removeRenderer(renderer);
        }
        mapView.addRenderer(new PosterRenderer(record.targetName(), record.amount(), tier, executor));

        ItemStack map = new ItemStack(Material.FILLED_MAP);
        MapMeta meta = (MapMeta) map.getItemMeta();
        if (meta != null) {
            meta.setMapView(mapView);
            meta.setDisplayName(TextUtil.format("&#9b7653Wanted Poster &8» &f" + record.targetName()));
            meta.setLore(List.of(
                TextUtil.format("&7Reward: &f$" + NumberFormatUtil.money(record.amount())),
                TextUtil.format("&7Tier: &f" + tier.displayName())
            ));
            map.setItemMeta(meta);
        }
        return map;
    }
}

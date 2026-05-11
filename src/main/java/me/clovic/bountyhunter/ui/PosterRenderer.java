package me.clovic.bountyhunter.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.net.URL;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import javax.imageio.ImageIO;
import me.clovic.bountyhunter.model.BountyTier;
import me.clovic.bountyhunter.text.TextUtil;
import me.clovic.bountyhunter.util.NumberFormatUtil;
import org.bukkit.entity.Player;
import org.bukkit.map.MapCanvas;
import org.bukkit.map.MapRenderer;
import org.bukkit.map.MapView;

public final class PosterRenderer extends MapRenderer {
    private final String targetName;
    private final double amount;
    private final BountyTier tier;
    private final CompletableFuture<BufferedImage> skinFuture;
    private volatile BufferedImage renderedPoster;

    public PosterRenderer(String targetName, double amount, BountyTier tier, Executor executor) {
        super(false);
        this.targetName = targetName;
        this.amount = amount;
        this.tier = tier;
        this.skinFuture = CompletableFuture.supplyAsync(this::fetchSkin, executor)
            .exceptionally(exception -> null);
    }

    @Override
    public void render(MapView view, MapCanvas canvas, Player player) {
        BufferedImage poster = renderedPoster;
        if (poster == null && skinFuture.isDone()) {
            renderedPoster = poster = composePoster(skinFuture.getNow(null));
        }
        if (poster == null) {
            poster = composePoster(null);
        }
        canvas.drawImage(0, 0, poster);
    }

    private BufferedImage fetchSkin() {
        try {
            return ImageIO.read(new URL("https://minotar.net/helm/" + targetName + "/128.png"));
        } catch (Exception exception) {
            return null;
        }
    }

    private BufferedImage composePoster(BufferedImage skin) {
        BufferedImage poster = new BufferedImage(128, 128, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = poster.createGraphics();
        graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        graphics.setColor(new Color(236, 221, 182));
        graphics.fillRect(0, 0, 128, 128);
        graphics.setColor(new Color(76, 52, 33));
        graphics.setStroke(new BasicStroke(3.0F));
        graphics.drawRect(4, 4, 120, 120);

        graphics.setFont(new Font("SansSerif", Font.BOLD, 16));
        graphics.drawString(TextUtil.toSmallCaps("Wanted"), 31, 22);

        if (skin != null) {
            graphics.drawImage(skin, 34, 27, 60, 60, null);
        } else {
            graphics.setColor(new Color(95, 69, 44));
            graphics.fillRect(34, 27, 60, 60);
            graphics.setColor(new Color(236, 221, 182));
            graphics.drawString("?", 58, 64);
        }

        graphics.setColor(new Color(76, 52, 33));
        graphics.setFont(new Font("SansSerif", Font.BOLD, fitFontSize(targetName)));
        graphics.drawString(TextUtil.toSmallCaps(targetName), 10, 102);
        graphics.setFont(new Font("SansSerif", Font.BOLD, 10));
        graphics.drawString(TextUtil.toSmallCaps("$" + NumberFormatUtil.compact(amount) + " " + tier.displayName()), 10, 116);
        graphics.dispose();
        return poster;
    }

    private int fitFontSize(String value) {
        if (value.length() > 14) {
            return 9;
        }
        if (value.length() > 10) {
            return 11;
        }
        return 13;
    }
}

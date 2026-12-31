package com.tribuki.tribukit.module.durability;

import com.tribuki.tribukit.ibuki.Ibuki;
import com.tribuki.tribukit.module.TribuModule;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerItemDamageEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Modulo QoL de Aviso de Durabilidade Baixa: o iBuKi exibe um alerta discreto
 * na Action Bar (com som suave opcional) quando um item estiver quase quebrando.
 */
public final class DurabilityWarningModule implements TribuModule, Listener {

    private final JavaPlugin plugin;
    private final Ibuki ibuki;
    // Guarda apenas UUID (nunca referencia direta a Player) para evitar memory leaks.
    private final Map<UUID, Long> lastAlertMillis = new HashMap<>();

    private double thresholdPercent;
    private boolean onlyEnchanted;
    private boolean playSound;
    private long cooldownMillis;

    public DurabilityWarningModule(JavaPlugin plugin, Ibuki ibuki) {
        this.plugin = plugin;
        this.ibuki = ibuki;
    }

    @Override
    public String id() {
        return "durability-warning";
    }

    @Override
    public void onEnable() {
        int threshold = plugin.getConfig().getInt("modules.durability-warning.threshold-percent", 10);
        this.thresholdPercent = Math.clamp(threshold, 1, 99);
        this.onlyEnchanted = plugin.getConfig().getBoolean("modules.durability-warning.only-enchanted", true);
        this.playSound = plugin.getConfig().getBoolean("modules.durability-warning.play-sound", true);

        int cooldownSeconds = Math.max(0, plugin.getConfig().getInt("modules.durability-warning.cooldown-seconds", 2));
        this.cooldownMillis = cooldownSeconds * 1000L;

        plugin.getServer().getPluginManager().registerEvents(this, plugin);
    }

    @Override
    public void onDisable() {
        HandlerList.unregisterAll(this);
        lastAlertMillis.clear();
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        lastAlertMillis.remove(event.getPlayer().getUniqueId());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onItemDamage(PlayerItemDamageEvent event) {
        if (event.getDamage() <= 0) {
            return;
        }

        ItemStack item = event.getItem();
        if (onlyEnchanted && item.getEnchantments().isEmpty()) {
            return;
        }

        ItemMeta meta = item.getItemMeta();
        if (!(meta instanceof Damageable damageable) || meta.isUnbreakable()) {
            return;
        }

        int maxDurability = damageable.hasMaxDamage()
            ? damageable.getMaxDamage()
            : item.getType().getMaxDurability();

        if (maxDurability <= 0) {
            return;
        }

        // O dano deste evento ainda nao foi aplicado ao item; calculamos o restante apos o golpe.
        int remaining = maxDurability - (damageable.getDamage() + event.getDamage());
        if (remaining <= 0) {
            return;
        }

        double remainingPercent = (remaining * 100.0) / maxDurability;
        if (remainingPercent > thresholdPercent) {
            return;
        }

        Player player = event.getPlayer();
        if (!checkAndUpdateCooldown(player)) {
            return;
        }

        int displayPercent = Math.max(1, (int) Math.ceil(remainingPercent));
        ibuki.actionBar(
            player,
            "durability.low",
            Placeholder.component("item", resolveItemName(item, meta)),
            Placeholder.unparsed("remaining", String.valueOf(remaining)),
            Placeholder.unparsed("max", String.valueOf(maxDurability)),
            Placeholder.unparsed("percent", String.valueOf(displayPercent))
        );

        if (playSound) {
            player.playSound(
                player.getLocation(),
                Sound.BLOCK_NOTE_BLOCK_PLING,
                SoundCategory.PLAYERS,
                0.6f,
                0.7f
            );
        }
    }

    private boolean checkAndUpdateCooldown(Player player) {
        if (cooldownMillis <= 0) {
            return true;
        }

        UUID playerId = player.getUniqueId();
        long now = System.currentTimeMillis();
        Long previous = lastAlertMillis.get(playerId);

        if (previous != null && (now - previous) < cooldownMillis) {
            return false;
        }

        lastAlertMillis.put(playerId, now);
        return true;
    }

    private Component resolveItemName(ItemStack item, ItemMeta meta) {
        Component customName = meta.displayName();
        if (customName != null) {
            return customName;
        }
        return Component.translatable(item);
    }
}

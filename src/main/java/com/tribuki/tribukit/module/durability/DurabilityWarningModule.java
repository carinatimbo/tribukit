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
 * Modulo QoL de Aviso de Durabilidade Baixa com niveis de preocupacao do iBuKi
 * baseados na durabilidade restante (pontos de vida do item):
 * - notice (ex.: 50): aviso unico ao cruzar o limite
 * - low (ex.: 25): alerta constante na Action Bar
 * - critical (ex.: 10): alerta constante em modo desesperado
 * - broken (0): iBuKi lamenta no chat quando o item quebra
 */
public final class DurabilityWarningModule implements TribuModule, Listener {

    private final JavaPlugin plugin;
    private final Ibuki ibuki;
    // Guarda apenas UUID (nunca referencia direta a Player) para evitar memory leaks.
    private final Map<UUID, Long> lastAlertMillis = new HashMap<>();

    private int noticeRemaining;
    private int lowRemaining;
    private int criticalRemaining;
    private boolean notifyOnBreak;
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
        this.noticeRemaining = Math.max(0, plugin.getConfig().getInt("modules.durability-warning.notice-remaining", 50));
        this.lowRemaining = Math.max(0, plugin.getConfig().getInt("modules.durability-warning.low-remaining", 25));
        this.criticalRemaining = Math.max(0, plugin.getConfig().getInt("modules.durability-warning.critical-remaining", 10));
        this.notifyOnBreak = plugin.getConfig().getBoolean("modules.durability-warning.notify-on-break", true);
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

        // Calcula durabilidade antes e depois deste golpe para detectar cruzamento de limites sem cache extra.
        int previousRemaining = maxDurability - damageable.getDamage();
        int remaining = previousRemaining - event.getDamage();

        Player player = event.getPlayer();
        Component itemName = resolveItemName(item, meta);

        // 1) Item acabou de quebrar (0): iBuKi lamenta no chat (sem cooldown).
        if (remaining <= 0) {
            if (notifyOnBreak) {
                ibuki.sayTo(player, "durability.broken", Placeholder.component("item", itemName));
            }
            return;
        }

        // 2) Nivel DESESPERADO (ex.: <= 10 restantes): constante com som mais urgente.
        if (criticalRemaining > 0 && remaining <= criticalRemaining) {
            if (checkAndUpdateCooldown(player)) {
                sendActionBarAlert(player, "durability.critical", itemName, remaining, maxDurability);
                playAlertSound(player, 0.8f, 1.5f);
            }
            return;
        }

        // 3) Nivel preocupado (ex.: <= 25 restantes): constante com som suave.
        if (lowRemaining > 0 && remaining <= lowRemaining) {
            if (checkAndUpdateCooldown(player)) {
                sendActionBarAlert(player, "durability.low", itemName, remaining, maxDurability);
                playAlertSound(player, 0.6f, 0.8f);
            }
            return;
        }

        // 4) Aviso unico (ex.: cruzou 50 restantes): dispara uma unica vez na transicao.
        if (noticeRemaining > 0 && previousRemaining > noticeRemaining && remaining <= noticeRemaining) {
            sendActionBarAlert(player, "durability.notice", itemName, remaining, maxDurability);
            playAlertSound(player, 0.4f, 0.6f);
        }
    }

    private void sendActionBarAlert(
        Player player,
        String messageKey,
        Component itemName,
        int remaining,
        int maxDurability
    ) {
        int displayPercent = Math.max(1, (int) Math.ceil((remaining * 100.0) / maxDurability));
        ibuki.actionBar(
            player,
            messageKey,
            Placeholder.component("item", itemName),
            Placeholder.unparsed("remaining", String.valueOf(remaining)),
            Placeholder.unparsed("max", String.valueOf(maxDurability)),
            Placeholder.unparsed("percent", String.valueOf(displayPercent))
        );
    }

    private void playAlertSound(Player player, float volume, float pitch) {
        if (!playSound) {
            return;
        }
        player.playSound(
            player.getLocation(),
            Sound.BLOCK_NOTE_BLOCK_PLING,
            SoundCategory.PLAYERS,
            volume,
            pitch
        );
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

package com.tribuki.tribukit.module.coords;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.context.CommandContext;
import com.tribuki.tribukit.module.TribuModule;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Modulo QoL /coords: permite compartilhar coordenadas no chat do servidor.
 */
public final class CoordsModule implements TribuModule, Listener {

    private final JavaPlugin plugin;
    // Guarda apenas UUID (nunca referencia direta a Player) para evitar memory leaks.
    private final Map<UUID, Long> lastUsedMillis = new HashMap<>();

    private long cooldownMillis;
    private boolean showDimension;

    public CoordsModule(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public String id() {
        return "coords";
    }

    @Override
    public void onEnable() {
        int cooldownSeconds = Math.max(0, plugin.getConfig().getInt("modules.coords.cooldown-seconds", 5));
        this.cooldownMillis = cooldownSeconds * 1000L;
        this.showDimension = plugin.getConfig().getBoolean("modules.coords.show-dimension", true);

        // Registra este modulo como Listener para limpar o UUID quando o jogador sair.
        plugin.getServer().getPluginManager().registerEvents(this, plugin);

        // Registra o comando /coords usando a API moderna Brigadier do Paper.
        plugin.getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, event -> {
            event.registrar().register(
                Commands.literal("coords")
                    .executes(this::executeGlobal)
                    .build(),
                "Compartilha suas coordenadas atuais no chat"
            );
        });
    }

    @Override
    public void onDisable() {
        HandlerList.unregisterAll(this);
        lastUsedMillis.clear();
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        lastUsedMillis.remove(event.getPlayer().getUniqueId());
    }

    private int executeGlobal(CommandContext<CommandSourceStack> ctx) {
        CommandSender sender = ctx.getSource().getSender();
        if (!(sender instanceof Player player)) {
            sender.sendPlainMessage("Only players can use /coords.");
            return Command.SINGLE_SUCCESS;
        }

        if (!checkAndUpdateCooldown(player)) {
            return Command.SINGLE_SUCCESS;
        }

        Component message = buildGlobalMessage(player);

        // Envia apenas aos jogadores online (chat in-game), evitando poluir o console do Termux.
        for (Player online : plugin.getServer().getOnlinePlayers()) {
            online.sendMessage(message);
        }

        return Command.SINGLE_SUCCESS;
    }

    private boolean checkAndUpdateCooldown(Player player) {
        if (cooldownMillis <= 0) {
            return true;
        }

        UUID playerId = player.getUniqueId();
        long now = System.currentTimeMillis();
        Long previous = lastUsedMillis.get(playerId);

        if (previous != null) {
            long elapsed = now - previous;
            if (elapsed < cooldownMillis) {
                long remainingSeconds = Math.max(1L, (cooldownMillis - elapsed + 999L) / 1000L);
                player.sendMessage(
                    Component.text("[Coords] ", NamedTextColor.AQUA)
                        .append(Component.text(
                            "Aguarde " + remainingSeconds + "s para usar /coords novamente.",
                            NamedTextColor.RED
                        ))
                );
                return false;
            }
        }

        lastUsedMillis.put(playerId, now);
        return true;
    }

    private Component buildGlobalMessage(Player player) {
        return Component.text("[Coords] ", NamedTextColor.AQUA)
            .append(Component.text(player.getName(), NamedTextColor.WHITE))
            .append(Component.text(" está em ", NamedTextColor.GRAY))
            .append(formatCoordinates(player.getLocation()));
    }

    private Component formatCoordinates(Location location) {
        Component coords = Component.text("X: ", NamedTextColor.GRAY)
            .append(Component.text(location.getBlockX(), NamedTextColor.YELLOW))
            .append(Component.text(", Y: ", NamedTextColor.GRAY))
            .append(Component.text(location.getBlockY(), NamedTextColor.YELLOW))
            .append(Component.text(", Z: ", NamedTextColor.GRAY))
            .append(Component.text(location.getBlockZ(), NamedTextColor.YELLOW));

        if (!showDimension || location.getWorld() == null) {
            return coords;
        }

        return coords
            .append(Component.text(" (", NamedTextColor.GRAY))
            .append(formatDimension(location.getWorld()))
            .append(Component.text(")", NamedTextColor.GRAY));
    }

    private Component formatDimension(World world) {
        return switch (world.getEnvironment()) {
            case NORMAL -> Component.text("Overworld", NamedTextColor.GREEN);
            case NETHER -> Component.text("Nether", NamedTextColor.RED);
            case THE_END -> Component.text("The End", NamedTextColor.LIGHT_PURPLE);
            case CUSTOM -> Component.text(world.getName(), NamedTextColor.AQUA);
        };
    }
}

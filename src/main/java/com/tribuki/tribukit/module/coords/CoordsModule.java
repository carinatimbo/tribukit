package com.tribuki.tribukit.module.coords;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import com.tribuki.tribukit.ibuki.Ibuki;
import com.tribuki.tribukit.module.TribuModule;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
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
 * Modulo QoL /coords: permite compartilhar coordenadas no chat global ou em
 * particular para um jogador especifico atraves do iBuKi.
 */
public final class CoordsModule implements TribuModule, Listener {

    private static final String TARGET_ARG = "jogador";

    private final JavaPlugin plugin;
    private final Ibuki ibuki;
    // Guarda apenas UUID (nunca referencia direta a Player) para evitar memory leaks.
    private final Map<UUID, Long> lastUsedMillis = new HashMap<>();

    private long cooldownMillis;
    private boolean showDimension;

    public CoordsModule(JavaPlugin plugin, Ibuki ibuki) {
        this.plugin = plugin;
        this.ibuki = ibuki;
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

        // Registra /coords (global) e /coords <jogador> (privado) via Brigadier do Paper.
        plugin.getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, event -> {
            event.registrar().register(
                Commands.literal("coords")
                    .executes(this::executeGlobal)
                    .then(Commands.argument(TARGET_ARG, StringArgumentType.greedyString())
                        .suggests(this::suggestOnlinePlayers)
                        .executes(this::executePrivate))
                    .build(),
                "Compartilha suas coordenadas no chat global ou com um jogador"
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

    private CompletableFuture<Suggestions> suggestOnlinePlayers(
        CommandContext<CommandSourceStack> ctx,
        SuggestionsBuilder builder
    ) {
        CommandSender sender = ctx.getSource().getSender();
        String typedPrefix = builder.getRemainingLowerCase();

        for (Player online : plugin.getServer().getOnlinePlayers()) {
            // Nao sugere o proprio jogador no autocomplete.
            if (sender instanceof Player senderPlayer
                && online.getUniqueId().equals(senderPlayer.getUniqueId())) {
                continue;
            }

            String name = online.getName();
            if (name.toLowerCase(Locale.ROOT).startsWith(typedPrefix)) {
                builder.suggest(name);
            }
        }

        return builder.buildFuture();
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

        ibuki.broadcast(
            "coords.global",
            Placeholder.unparsed("player", player.getName()),
            Placeholder.component("coords", formatCoordinates(player.getLocation()))
        );

        return Command.SINGLE_SUCCESS;
    }

    private int executePrivate(CommandContext<CommandSourceStack> ctx) {
        CommandSender sender = ctx.getSource().getSender();
        if (!(sender instanceof Player player)) {
            sender.sendPlainMessage("Only players can use /coords.");
            return Command.SINGLE_SUCCESS;
        }

        String targetName = ctx.getArgument(TARGET_ARG, String.class).trim();
        Player target = plugin.getServer().getPlayerExact(targetName);

        if (target == null) {
            ibuki.sayTo(
                player,
                "coords.not-found",
                Placeholder.unparsed("target", targetName)
            );
            return Command.SINGLE_SUCCESS;
        }

        if (target.getUniqueId().equals(player.getUniqueId())) {
            ibuki.sayTo(player, "coords.self");
            return Command.SINGLE_SUCCESS;
        }

        if (!checkAndUpdateCooldown(player)) {
            return Command.SINGLE_SUCCESS;
        }

        Component coords = formatCoordinates(player.getLocation());

        ibuki.sayTo(
            target,
            "coords.private-received",
            Placeholder.unparsed("player", player.getName()),
            Placeholder.component("coords", coords)
        );

        ibuki.sayTo(
            player,
            "coords.private-sent",
            Placeholder.unparsed("target", target.getName()),
            Placeholder.component("coords", coords)
        );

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
                ibuki.sayTo(
                    player,
                    "coords.cooldown",
                    Placeholder.unparsed("seconds", String.valueOf(remainingSeconds))
                );
                return false;
            }
        }

        lastUsedMillis.put(playerId, now);
        return true;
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

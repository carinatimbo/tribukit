package com.tribuki.tribukit.ibuki;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import java.util.logging.Level;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Servico central que representa a "voz" do iBuki no servidor.
 *
 * <p>Carrega as falas de {@code ibuki.yml}, sorteia variacoes para manter a
 * personalidade viva (evitando repetir a mesma fala em sequencia) e envia as
 * mensagens formatadas via MiniMessage/Adventure API.
 */
public final class Ibuki {

    private static final String FILE_NAME = "ibuki.yml";
    private static final String DEFAULT_PREFIX = "<b><gold>iBuKi</gold></b> <dark_gray>»</dark_gray> ";

    private final JavaPlugin plugin;
    private final MiniMessage miniMessage = MiniMessage.miniMessage();
    private final Map<String, Integer> lastPickedIndex = new HashMap<>();

    private FileConfiguration messages;
    private Component prefix = Component.empty();

    public Ibuki(JavaPlugin plugin) {
        this.plugin = plugin;
        reload();
    }

    /**
     * Garante que {@code plugins/TribuKit/ibuki.yml} existe e carrega as falas
     * com fallback automatico para os defaults embutidos no .jar.
     */
    public void reload() {
        File file = new File(plugin.getDataFolder(), FILE_NAME);
        if (!file.exists()) {
            plugin.saveResource(FILE_NAME, false);
        }

        YamlConfiguration loaded = YamlConfiguration.loadConfiguration(file);
        applyBundledDefaults(loaded);

        this.messages = loaded;
        this.prefix = miniMessage.deserialize(loaded.getString("prefix", DEFAULT_PREFIX));
        this.lastPickedIndex.clear();
    }

    /**
     * O iBuki fala no chat global para todos os jogadores online
     * (sem poluir o console estreito do Termux).
     */
    public void broadcast(String key, TagResolver... placeholders) {
        Component message = render(key, placeholders);
        for (Player online : plugin.getServer().getOnlinePlayers()) {
            online.sendMessage(message);
        }
    }

    /**
     * O iBuki fala em particular com um unico jogador no chat.
     */
    public void sayTo(Player target, String key, TagResolver... placeholders) {
        target.sendMessage(render(key, placeholders));
    }

    /**
     * O iBuKi envia um aviso discreto na Action Bar (acima da hotbar) de um jogador.
     */
    public void actionBar(Player target, String key, TagResolver... placeholders) {
        target.sendActionBar(render(key, placeholders));
    }

    private Component render(String key, TagResolver... placeholders) {
        String template = pickTemplate(key);
        Component body = miniMessage.deserialize(template, TagResolver.resolver(placeholders));
        return prefix.append(body);
    }

    private String pickTemplate(String key) {
        List<String> options = messages.getStringList(key);
        if (options.isEmpty()) {
            String single = messages.getString(key);
            if (single != null && !single.isBlank()) {
                return single;
            }
            plugin.getLogger().warning("Missing ibuki message key: " + key);
            return "...";
        }

        if (options.size() == 1) {
            return options.getFirst();
        }

        int index = ThreadLocalRandom.current().nextInt(options.size());
        Integer previous = lastPickedIndex.get(key);
        if (previous != null && index == previous) {
            index = (index + 1) % options.size();
        }
        lastPickedIndex.put(key, index);

        return options.get(index);
    }

    private void applyBundledDefaults(YamlConfiguration target) {
        try (InputStream stream = plugin.getResource(FILE_NAME)) {
            if (stream == null) {
                return;
            }
            try (InputStreamReader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
                YamlConfiguration defaults = YamlConfiguration.loadConfiguration(reader);
                target.setDefaults(defaults);
            }
        } catch (IOException ex) {
            plugin.getLogger().log(Level.WARNING, "Failed to load bundled ibuki.yml defaults", ex);
        }
    }
}

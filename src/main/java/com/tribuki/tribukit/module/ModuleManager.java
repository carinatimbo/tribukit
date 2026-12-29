package com.tribuki.tribukit.module;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.logging.Level;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Gerencia o ciclo de vida dos modulos de QoL do TribuKit.
 *
 * <p>Le o {@code config.yml} para ativar apenas os modulos habilitados e
 * garante desligamento limpo em ordem inversa no {@code onDisable}.
 */
public final class ModuleManager {

    private final JavaPlugin plugin;
    private final List<TribuModule> registeredModules = new ArrayList<>();
    private final List<TribuModule> activeModules = new ArrayList<>();

    public ModuleManager(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    /**
     * Registra um modulo candidato a ser ativado quando {@link #enableAll()} rodar.
     */
    public void register(TribuModule module) {
        registeredModules.add(module);
    }

    /**
     * Ativa todos os modulos registrados que estiverem habilitados no {@code config.yml}.
     */
    public void enableAll() {
        for (TribuModule module : registeredModules) {
            String configPath = "modules." + module.id() + ".enabled";
            boolean enabled = plugin.getConfig().getBoolean(configPath, true);

            if (!enabled) {
                plugin.getLogger().info("Module disabled in config: " + module.id());
                continue;
            }

            try {
                module.onEnable();
                activeModules.add(module);
                plugin.getLogger().info("Module enabled: " + module.id());
            } catch (Exception ex) {
                plugin.getLogger().log(
                    Level.SEVERE,
                    "Failed to enable module: " + module.id(),
                    ex
                );
            }
        }
    }

    /**
     * Desativa todos os modulos ativos em ordem inversa (LIFO),
     * isolando falhas para nao travar o shutdown do servidor.
     */
    public void disableAll() {
        for (int i = activeModules.size() - 1; i >= 0; i--) {
            TribuModule module = activeModules.get(i);
            try {
                module.onDisable();
                plugin.getLogger().info("Module disabled: " + module.id());
            } catch (Exception ex) {
                plugin.getLogger().log(
                    Level.SEVERE,
                    "Failed to disable module: " + module.id(),
                    ex
                );
            }
        }
        activeModules.clear();
    }

    public List<TribuModule> activeModules() {
        return Collections.unmodifiableList(activeModules);
    }
}

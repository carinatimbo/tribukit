package com.tribuki.tribukit;

import com.tribuki.tribukit.ibuki.Ibuki;
import com.tribuki.tribukit.module.ModuleManager;
import com.tribuki.tribukit.module.coords.CoordsModule;
import com.tribuki.tribukit.module.doors.DoubleDoorsModule;
import com.tribuki.tribukit.module.durability.DurabilityWarningModule;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Classe principal (entrypoint) do plugin TribuKit.
 */
public final class TribuKitPlugin extends JavaPlugin {

    private Ibuki ibuki;
    private ModuleManager moduleManager;

    @Override
    public void onEnable() {
        // Cria plugins/TribuKit/config.yml a partir do recurso padrao, se ainda nao existir.
        saveDefaultConfig();

        this.ibuki = new Ibuki(this);
        this.moduleManager = new ModuleManager(this);

        // Registra os modulos de QoL disponiveis.
        this.moduleManager.register(new CoordsModule(this, this.ibuki));
        this.moduleManager.register(new DoubleDoorsModule(this));
        this.moduleManager.register(new DurabilityWarningModule(this, this.ibuki));

        this.moduleManager.enableAll();

        getLogger().info(
            "TribuKit v" + getPluginMeta().getVersion() + " enabled ("
                + this.moduleManager.activeModules().size() + " modules active)"
        );
    }

    @Override
    public void onDisable() {
        if (this.moduleManager != null) {
            this.moduleManager.disableAll();
        }

        // Garante que nenhuma task agendada por este plugin fique pendente no shutdown.
        getServer().getScheduler().cancelTasks(this);

        getLogger().info("TribuKit disabled");
    }
}

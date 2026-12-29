package com.tribuki.tribukit.module;

/**
 * Contrato base para qualquer modulo de QoL do TribuKit.
 *
 * <p>Cada modulo encapsula sua propria funcionalidade (comandos, eventos,
 * configuracoes e limpeza) e pode ser ligado ou desligado no {@code config.yml}.
 */
public interface TribuModule {

    /**
     * Identificador unico do modulo no {@code config.yml},
     * lido em {@code modules.<id>.enabled} (ex.: "coords").
     */
    String id();

    /**
     * Chamado durante o {@code onEnable} do plugin, apenas se o modulo
     * estiver habilitado na configuracao.
     */
    void onEnable();

    /**
     * Chamado durante o {@code onDisable} do plugin para todos os modulos
     * que foram ativados.
     *
     * <p>Deve limpar caches/estado em memoria e cancelar tasks agendadas,
     * garantindo desligamento rapido e sem memory leaks.
     */
    default void onDisable() {
        // Padrao vazio para modulos que nao mantem estado proprio.
    }
}

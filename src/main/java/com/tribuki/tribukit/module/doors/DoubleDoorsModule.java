package com.tribuki.tribukit.module.doors;

import com.tribuki.tribukit.module.TribuModule;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.Bisected;
import org.bukkit.block.data.type.Door;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Modulo QoL de Portas Duplas Sincronizadas: abre e fecha portas adjacentes em
 * par ao mesmo tempo. Segurar Shift (agachar) permite mexer em apenas uma.
 */
public final class DoubleDoorsModule implements TribuModule, Listener {

    private final JavaPlugin plugin;
    private boolean requireSameMaterial;

    public DoubleDoorsModule(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public String id() {
        return "double-doors";
    }

    @Override
    public void onEnable() {
        this.requireSameMaterial = plugin.getConfig().getBoolean(
            "modules.double-doors.require-same-material",
            true
        );

        plugin.getServer().getPluginManager().registerEvents(this, plugin);
    }

    @Override
    public void onDisable() {
        HandlerList.unregisterAll(this);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlayerInteract(PlayerInteractEvent event) {
        // Early returns na ordem mais barata primeiro (zero alocacao em cliques comuns).
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK) {
            return;
        }
        if (event.getHand() != EquipmentSlot.HAND) {
            return;
        }
        if (event.useInteractedBlock() == Event.Result.DENY) {
            return;
        }
        if (event.getPlayer().isSneaking() || event.getPlayer().getGameMode() == GameMode.SPECTATOR) {
            return;
        }

        Block clickedBlock = event.getClickedBlock();
        if (clickedBlock == null) {
            return;
        }

        Material material = clickedBlock.getType();
        if (!Tag.DOORS.isTagged(material) || material == Material.IRON_DOOR) {
            return;
        }

        if (!(clickedBlock.getBlockData() instanceof Door clickedDoor)) {
            return;
        }

        // Normaliza para a metade de baixo (BOTTOM) para manter a matematica consistente.
        Block bottomBlock = clickedDoor.getHalf() == Bisected.Half.TOP
            ? clickedBlock.getRelative(BlockFace.DOWN)
            : clickedBlock;

        if (!(bottomBlock.getBlockData() instanceof Door bottomDoor)) {
            return;
        }

        BlockFace partnerDirection = findPartnerDirection(bottomDoor.getFacing(), bottomDoor.getHinge());
        if (partnerDirection == null) {
            return;
        }

        Block partnerBottom = bottomBlock.getRelative(partnerDirection);
        if (!isValidPartner(bottomBlock, bottomDoor, partnerBottom)) {
            return;
        }

        // O Minecraft ainda vai inverter o estado da porta clicada; sincronizamos a parceira para esse novo estado.
        boolean targetOpen = !bottomDoor.isOpen();
        setDoorOpen(partnerBottom, targetOpen);
    }

    private boolean isValidPartner(Block sourceBottom, Door sourceDoor, Block partnerBottom) {
        Material partnerMaterial = partnerBottom.getType();
        if (!Tag.DOORS.isTagged(partnerMaterial) || partnerMaterial == Material.IRON_DOOR) {
            return false;
        }
        if (requireSameMaterial && partnerMaterial != sourceBottom.getType()) {
            return false;
        }
        if (!(partnerBottom.getBlockData() instanceof Door partnerDoor)) {
            return false;
        }

        return partnerDoor.getHalf() == Bisected.Half.BOTTOM
            && partnerDoor.getFacing() == sourceDoor.getFacing()
            && partnerDoor.getHinge() != sourceDoor.getHinge();
    }

    private BlockFace findPartnerDirection(BlockFace facing, Door.Hinge hinge) {
        // Olhando na direcao 'facing': se a dobradica esta na ESQUERDA, a parceira fica a DIREITA.
        BlockFace rightSide = switch (facing) {
            case NORTH -> BlockFace.EAST;
            case EAST -> BlockFace.SOUTH;
            case SOUTH -> BlockFace.WEST;
            case WEST -> BlockFace.NORTH;
            default -> null;
        };

        if (rightSide == null) {
            return null;
        }

        return hinge == Door.Hinge.LEFT ? rightSide : rightSide.getOppositeFace();
    }

    private void setDoorOpen(Block bottomBlock, boolean open) {
        if (bottomBlock.getBlockData() instanceof Door bottomDoor) {
            bottomDoor.setOpen(open);
            bottomBlock.setBlockData(bottomDoor, true);
        }

        Block topBlock = bottomBlock.getRelative(BlockFace.UP);
        if (topBlock.getBlockData() instanceof Door topDoor && topDoor.getHalf() == Bisected.Half.TOP) {
            topDoor.setOpen(open);
            topBlock.setBlockData(topDoor, true);
        }
    }
}

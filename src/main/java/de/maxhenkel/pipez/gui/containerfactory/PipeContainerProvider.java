package de.maxhenkel.pipez.gui.containerfactory;

import de.maxhenkel.pipez.blocks.tileentity.UpgradeTileEntity;
import net.minecraft.core.Direction;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;

public class PipeContainerProvider implements MenuProvider {

    private ContainerCreator container;
    private UpgradeTileEntity tileEntity;
    private Direction direction;
    private int index;

    public PipeContainerProvider(ContainerCreator container, UpgradeTileEntity tileEntity, Direction direction, int index) {
        this.container = container;
        this.tileEntity = tileEntity;
        this.direction = direction;
        this.index = index;
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable(tileEntity.getBlockState().getBlock().getDescriptionId());
    }

    public static void openGui(Player player, UpgradeTileEntity tileEntity, Direction direction, int index, ContainerCreator containerCreator) {
        if (player instanceof ServerPlayer serverPlayer) {
            serverPlayer.openMenu(new PipeContainerProvider(containerCreator, tileEntity, direction, index));
        }
    }

    @Override
    public AbstractContainerMenu createMenu(int i, Inventory playerInventory, Player playerEntity) {
        return container.create(i, playerInventory, playerEntity);
    }

    @Override
    public void writeClientSideData(AbstractContainerMenu menu, RegistryFriendlyByteBuf buffer) {
        buffer.writeBlockPos(tileEntity.getBlockPos());
        buffer.writeEnum(direction);
        buffer.writeInt(index);
    }

    public interface ContainerCreator {
        AbstractContainerMenu create(int i, Inventory playerInventory, Player playerEntity);
    }
}

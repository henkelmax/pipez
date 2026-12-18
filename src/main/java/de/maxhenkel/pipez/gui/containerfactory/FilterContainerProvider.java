package de.maxhenkel.pipez.gui.containerfactory;

import de.maxhenkel.pipez.Filter;
import de.maxhenkel.pipez.blocks.tileentity.PipeLogicTileEntity;
import net.minecraft.core.Direction;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;

public class FilterContainerProvider implements MenuProvider {

    private ContainerCreator container;
    private PipeLogicTileEntity pipe;
    private Direction direction;
    private Filter<?, ?> filter;
    private int index;

    public FilterContainerProvider(ContainerCreator container, PipeLogicTileEntity pipe, Direction direction, Filter<?, ?> filter, int index) {
        this.container = container;
        this.pipe = pipe;
        this.direction = direction;
        this.filter = filter;
        this.index = index;
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable(pipe.getBlockState().getBlock().getDescriptionId());
    }

    public static void openGui(Player player, PipeLogicTileEntity tileEntity, Direction direction, Filter<?, ?> filter, int index, ContainerCreator containerCreator) {
        if (player instanceof ServerPlayer serverPlayer) {
            serverPlayer.openMenu(new FilterContainerProvider(containerCreator, tileEntity, direction, filter, index));
        }
    }

    @Override
    public AbstractContainerMenu createMenu(int i, Inventory playerInventory, Player playerEntity) {
        return container.create(i, playerInventory, playerEntity);
    }

    @Override
    public void writeClientSideData(AbstractContainerMenu menu, RegistryFriendlyByteBuf buffer) {
        buffer.writeBlockPos(pipe.getBlockPos());
        buffer.writeEnum(direction);
        buffer.writeInt(index);
        filter.toNetwork(buffer);
    }

    public interface ContainerCreator {
        AbstractContainerMenu create(int i, Inventory playerInventory, Player playerEntity);
    }
}

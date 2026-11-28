package de.maxhenkel.pipez.blocks.tileentity;

import de.maxhenkel.corelib.inventory.ItemListInventory;
import de.maxhenkel.corelib.item.ItemUtils;
import de.maxhenkel.pipez.Filter;
import de.maxhenkel.pipez.Upgrade;
import de.maxhenkel.pipez.blocks.tileentity.configuration.DistributionCache;
import de.maxhenkel.pipez.blocks.tileentity.configuration.FilterCache;
import de.maxhenkel.pipez.blocks.tileentity.configuration.FilterModeCache;
import de.maxhenkel.pipez.blocks.tileentity.configuration.RedstoneModeCache;
import de.maxhenkel.pipez.blocks.tileentity.types.PipeType;
import de.maxhenkel.pipez.items.UpgradeItem;
import net.minecraft.core.*;
import net.minecraft.world.Clearable;
import net.minecraft.world.Container;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public abstract class UpgradeTileEntity extends PipeTileEntity implements Clearable {

    protected final NonNullList<ItemStack> upgradeInventory;
    protected final ItemListInventory inventory;

    protected RedstoneModeCache redstoneModes;
    protected DistributionCache distributions;
    protected FilterModeCache filterModes;
    protected FilterCache filters;

    // Connections have immutable distances. Rebuild only when membership/order changes.
    private List<Connection> sortedConnectionSource;
    private List<Connection> nearestConnections;
    private List<Connection> furthestConnections;

    public UpgradeTileEntity(BlockEntityType<?> tileEntityTypeIn, BlockPos pos, BlockState state) {
        super(tileEntityTypeIn, pos, state);
        upgradeInventory = NonNullList.withSize(Direction.values().length, ItemStack.EMPTY);
        inventory = new ItemListInventory(upgradeInventory, this::invalidateAllCaches);
        initCaches();
    }

    public void initCaches() {
        redstoneModes = new RedstoneModeCache(() -> upgradeInventory, PipeType::getDefaultRedstoneMode, this::invalidateAllCaches);
        distributions = new DistributionCache(() -> upgradeInventory, PipeType::getDefaultDistribution, this::invalidateAllCaches);
        filterModes = new FilterModeCache(() -> upgradeInventory, PipeType::getDefaultFilterMode, this::invalidateAllCaches);
        filters = new FilterCache(() -> upgradeInventory, this::invalidateAllCaches);
    }

    public void invalidateAllCaches() {
        redstoneModes.invalidate();
        distributions.invalidate();
        filterModes.invalidate();
        filters.invalidate();
        setChanged();
    }

    public ItemStack setUpgradeItem(Direction side, ItemStack upgrade) {
        ItemStack old = upgradeInventory.get(side.get3DDataValue());
        upgradeInventory.set(side.get3DDataValue(), upgrade);
        invalidateAllCaches();
        return old;
    }

    public ItemStack getUpgradeItem(Direction side) {
        return upgradeInventory.get(side.get3DDataValue());
    }

    public RedstoneMode getRedstoneMode(Direction side, PipeType pipeType) {
        return redstoneModes.getValue(side, pipeType);
    }

    public void setRedstoneMode(Direction side, PipeType pipeType, RedstoneMode redstoneMode) {
        redstoneModes.setValue(side, pipeType, redstoneMode);
    }

    public Distribution getDistribution(Direction side, PipeType pipeType) {
        return distributions.getValue(side, pipeType);
    }

    public void setDistribution(Direction side, PipeType pipeType, Distribution distribution) {
        distributions.setValue(side, pipeType, distribution);
    }

    public FilterMode getFilterMode(Direction side, PipeType pipeType) {
        return filterModes.getValue(side, pipeType);
    }

    public void setFilterMode(Direction side, PipeType pipeType, FilterMode filterMode) {
        filterModes.setValue(side, pipeType, filterMode);
    }

    public <T> List<Filter<?, ?>> getFilters(Direction side, PipeType<T, ?> pipeType) {
        return filters.getValue(side, pipeType);
    }

    public <T> void setFilters(Direction side, PipeType<T, ?> pipeType, List<Filter<?, ?>> filter) {
        filters.setValue(side, pipeType, filter);
    }

    @Override
    public void setExtracting(Direction side, boolean extracting) {
        super.setExtracting(side, extracting);
        if (!extracting) {
            ItemStack stack = upgradeInventory.get(side.get3DDataValue());
            upgradeInventory.set(side.get3DDataValue(), ItemStack.EMPTY);
            Containers.dropContents(level, worldPosition, NonNullList.of(ItemStack.EMPTY, stack));
            setChanged();
        }
    }

    public Container getUpgradeInventory() {
        return inventory;
    }

    @Override
    protected void loadAdditional(ValueInput valueInput) {
        super.loadAdditional(valueInput);
        upgradeInventory.clear();
        ItemUtils.readInventory(valueInput, "Upgrades", upgradeInventory);
        invalidateAllCaches();
    }

    @Override
    protected void saveAdditional(ValueOutput valueOutput) {
        super.saveAdditional(valueOutput);
        ItemUtils.saveInventory(valueOutput, "Upgrades", upgradeInventory);
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (level != null) {
            Containers.dropContents(level, pos, inventory);
        }
    }

    @Nullable
    public Upgrade getUpgrade(Direction direction) {
        ItemStack stack = upgradeInventory.get(direction.get3DDataValue());
        if (!(stack.getItem() instanceof UpgradeItem upgradeItem)) {
            return null;
        }
        return upgradeItem.getTier();
    }

    @Override
    public void clearContent() {
        upgradeInventory.clear();
    }

    public List<PipeTileEntity.Connection> getSortedConnections(Direction side, PipeType pipeType) {
        Distribution distribution = getDistribution(side, pipeType);
        List<Connection> connections = getConnections();
        if (distribution == Distribution.RANDOM) {
            ArrayList<Connection> shuffle = new ArrayList<>(connections);
            Collections.shuffle(shuffle);
            return shuffle;
        }
        if (sortedConnectionSource == null || !sortedConnectionSource.equals(connections)) {
            sortedConnectionSource = new ArrayList<>(connections);
            nearestConnections = null;
            furthestConnections = null;
        }
        if (distribution == Distribution.FURTHEST) {
            if (furthestConnections == null) {
                furthestConnections = new ArrayList<>(connections);
                furthestConnections.sort((a, b) -> Integer.compare(b.getDistance(), a.getDistance()));
            }
            return new ArrayList<>(furthestConnections);
        }
        if (nearestConnections == null) {
            nearestConnections = new ArrayList<>(connections);
            nearestConnections.sort(Comparator.comparingInt(Connection::getDistance));
        }
        // Preserve the public method's independently mutable result lists.
        return new ArrayList<>(nearestConnections);
    }

    public enum Distribution implements ICyclable<Distribution> {
        NEAREST("nearest"), FURTHEST("furthest"), ROUND_ROBIN("round_robin"), RANDOM("random");

        private final String name;

        Distribution(String name) {
            this.name = name;
        }

        public String getName() {
            return name;
        }

        public Distribution cycle() {
            return values()[Math.floorMod(ordinal() + 1, values().length)];
        }
    }

    public enum RedstoneMode implements ICyclable<RedstoneMode> {
        IGNORED("ignored"), OFF_WHEN_POWERED("off_when_powered"), ON_WHEN_POWERED("on_when_powered"), ALWAYS_OFF("always_off");
        private final String name;

        RedstoneMode(String name) {
            this.name = name;
        }

        public String getName() {
            return name;
        }

        public RedstoneMode cycle() {
            return values()[Math.floorMod(ordinal() + 1, values().length)];
        }
    }

    public enum FilterMode implements ICyclable<FilterMode> {
        WHITELIST("whitelist"), BLACKLIST("blacklist");
        private final String name;

        FilterMode(String name) {
            this.name = name;
        }

        public String getName() {
            return name;
        }

        @Override
        public FilterMode cycle() {
            return values()[Math.floorMod(ordinal() + 1, values().length)];
        }
    }

    public interface ICyclable<T extends Enum<?>> {
        T cycle();
    }

}

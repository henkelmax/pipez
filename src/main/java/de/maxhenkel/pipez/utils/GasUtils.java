package de.maxhenkel.pipez.utils;

import de.maxhenkel.corelib.tag.SingleElementTag;
import de.maxhenkel.corelib.tag.Tag;
import de.maxhenkel.pipez.capabilities.ModCapabilities;
import mekanism.api.MekanismRegistries;
import mekanism.api.chemical.Chemical;
import mekanism.api.chemical.ChemicalResource;
import mekanism.api.chemical.ChemicalStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.access.ItemAccess;

import javax.annotation.Nullable;
import java.util.List;

public class GasUtils {

    @Nullable
    public static Tag<Holder<Chemical>> getGas(String name) {
        boolean isTag = name.startsWith("#");
        Identifier id = Identifier.tryParse(isTag ? name.substring(1) : name);
        if (id == null) {
            return null;
        }
        if (isTag) {
            ChemicalTag tag = new ChemicalTag(id);
            return tag.getAll().isEmpty() ? null : tag;
        }
        Holder<Chemical> chemical = getChemical(id);
        return chemical == null ? null : new SingleElementTag<>(id, chemical);
    }

    @Nullable
    public static Holder<Chemical> getChemical(Identifier id) {
        HolderLookup.RegistryLookup<Chemical> lookup = CommonHooks.resolveLookup(MekanismRegistries.Keys.CHEMICAL);
        if (lookup == null) {
            return null;
        }
        return lookup.get(ResourceKey.create(MekanismRegistries.Keys.CHEMICAL, id)).orElse(null);
    }

    public static List<Holder<Chemical>> getChemicals(TagKey<Chemical> tag) {
        HolderLookup.RegistryLookup<Chemical> lookup = CommonHooks.resolveLookup(MekanismRegistries.Keys.CHEMICAL);
        if (lookup == null) {
            return List.of();
        }
        return lookup.get(tag).map(chemicals -> chemicals.stream().toList()).orElse(List.of());
    }

    public static ChemicalStack getFirstGasContained(ItemStack stack) {
        if (stack.isEmpty()) {
            return ChemicalStack.EMPTY;
        }
        ResourceHandler<ChemicalResource> handler = ItemAccess.forStack(stack).oneByOne().getCapability(ModCapabilities.CHEMICAL_HANDLER_ITEM_CAPABILITY);
        if (handler == null) {
            return ChemicalStack.EMPTY;
        }
        for (int i = 0; i < handler.size(); i++) {
            ChemicalStack gas = handler.getResource(i).toStack(handler.getAmountAsInt(i));
            if (!gas.isEmpty()) {
                return gas;
            }
        }
        return ChemicalStack.EMPTY;
    }

    public static boolean hasChemicalCapability(Level world, BlockPos pos, Direction facing) {
        return world.getCapability(ModCapabilities.CHEMICAL_HANDLER_CAPABILITY, pos, facing) != null;
    }

}

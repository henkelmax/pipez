package de.maxhenkel.pipez.capabilities;

import mekanism.api.chemical.ChemicalResource;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.capabilities.BlockCapability;
import net.neoforged.neoforge.capabilities.ItemCapability;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import org.jetbrains.annotations.Nullable;

public class ModCapabilities {

    public static final BlockCapability<ResourceHandler<ChemicalResource>, @Nullable Direction> CHEMICAL_HANDLER_CAPABILITY = BlockCapability.createSided(Identifier.fromNamespaceAndPath("mekanism", "chemical_handler"), ResourceHandler.asClass());
    public static final ItemCapability<ResourceHandler<ChemicalResource>, ItemAccess> CHEMICAL_HANDLER_ITEM_CAPABILITY = ItemCapability.create(Identifier.fromNamespaceAndPath("mekanism", "chemical_handler"), ResourceHandler.asClass(), ItemAccess.class);

}

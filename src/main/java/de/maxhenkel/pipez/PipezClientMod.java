package de.maxhenkel.pipez;

import de.maxhenkel.pipez.blocks.tileentity.ModTileEntities;
import de.maxhenkel.pipez.blocks.tileentity.render.*;
import de.maxhenkel.pipez.gui.Containers;
import de.maxhenkel.pipez.gui.ExtractScreen;
import de.maxhenkel.pipez.gui.FilterScreen;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.registries.DeferredClientRegister;

@Mod(value = PipezMod.MODID, dist = Dist.CLIENT)
public class PipezClientMod {

    private static final DeferredClientRegister.BlockEntityRenderers BLOCK_ENTITY_RENDERERS = new DeferredClientRegister.BlockEntityRenderers(PipezMod.MODID);
    private static final DeferredClientRegister.MenuScreen MENU_SCREENS = new DeferredClientRegister.MenuScreen(PipezMod.MODID);

    public PipezClientMod(IEventBus eventBus) {
        eventBus.addListener(ModelRegistry::onModelRegister);
        eventBus.addListener(ModelRegistry::onModelBake);

        BLOCK_ENTITY_RENDERERS.register(eventBus);
        MENU_SCREENS.register(eventBus);

        BLOCK_ENTITY_RENDERERS.registerRenderer(ModTileEntities.ITEM_PIPE, ItemPipeRenderer::new);
        BLOCK_ENTITY_RENDERERS.registerRenderer(ModTileEntities.FLUID_PIPE, FluidPipeRenderer::new);
        BLOCK_ENTITY_RENDERERS.registerRenderer(ModTileEntities.ENERGY_PIPE, EnergyPipeRenderer::new);
        BLOCK_ENTITY_RENDERERS.registerRenderer(ModTileEntities.GAS_PIPE, GasPipeRenderer::new);
        BLOCK_ENTITY_RENDERERS.registerRenderer(ModTileEntities.UNIVERSAL_PIPE, UniversalPipeRenderer::new);

        MENU_SCREENS.registerScreen(Containers.EXTRACT, ExtractScreen::new);
        MENU_SCREENS.registerScreen(Containers.FILTER, FilterScreen::new);
    }

}

package de.maxhenkel.pipez.utils;

import de.maxhenkel.corelib.helpers.AbstractStack;
import mekanism.api.chemical.Chemical;
import mekanism.api.chemical.ChemicalStack;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Holder;
import net.minecraft.data.AtlasIds;
import net.minecraft.network.chat.Component;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

public class WrappedGasStack extends AbstractStack<ChemicalStack> {

    public WrappedGasStack(ChemicalStack stack) {
        super(stack);
    }

    @Nullable
    public static WrappedGasStack dummyStack(Object o) {
        if (o instanceof Holder<?> holder && holder.value() instanceof Chemical) {
            return new WrappedGasStack(new ChemicalStack((Holder<Chemical>) holder, 1000));
        }
        return null;
    }

    @Override
    public void render(GuiGraphicsExtractor guiGraphics, int x, int y) {
        TextureAtlasSprite texture = Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(AtlasIds.BLOCKS).getSprite(stack.getChemical().icon());
        guiGraphics.blitSprite(GuiPipeline.TEXTURED, texture, x, y, 16, 16, stack.getChemical().tint());
    }

    @Override
    public List<Component> getTooltip() {
        List<Component> tooltip = new ArrayList<>();

        tooltip.add(getDisplayName());

        if (Minecraft.getInstance().options.advancedItemTooltips) {
            tooltip.add(Component.literal(stack.typeHolder().getRegisteredName()).withStyle(ChatFormatting.DARK_GRAY));
        }

        return tooltip;
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable(stack.getTranslationKey());
    }

    @Override
    public boolean isEmpty() {
        return stack.isEmpty();
    }
}

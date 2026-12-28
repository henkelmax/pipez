package de.maxhenkel.pipez.utils;

import de.maxhenkel.corelib.tag.Tag;
import mekanism.api.MekanismRegistries;
import mekanism.api.chemical.Chemical;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;

import java.util.List;

public class ChemicalTag implements Tag<Holder<Chemical>> {

    private final TagKey<Chemical> tag;

    public ChemicalTag(Identifier id) {
        this.tag = TagKey.create(MekanismRegistries.Keys.CHEMICAL, id);
    }

    @Override
    public Identifier getName() {
        return tag.location();
    }

    @Override
    public boolean contains(Holder<Chemical> chemical) {
        return chemical.is(tag);
    }

    @Override
    public List<Holder<Chemical>> getAll() {
        return GasUtils.getChemicals(tag);
    }

}

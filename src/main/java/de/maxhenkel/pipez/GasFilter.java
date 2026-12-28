package de.maxhenkel.pipez;

import com.mojang.serialization.Codec;
import de.maxhenkel.corelib.tag.SingleElementTag;
import de.maxhenkel.corelib.tag.Tag;
import de.maxhenkel.pipez.utils.ChemicalTag;
import de.maxhenkel.pipez.utils.GasUtils;
import mekanism.api.chemical.Chemical;
import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;

import javax.annotation.Nullable;
import java.util.UUID;

public class GasFilter extends Filter<GasFilter, Holder<Chemical>> {

    private static final TagConverter<Holder<Chemical>> TAG_CONVERTER = (single, location) -> {
        if (single) {
            return new SingleElementTag<>(location, GasUtils.getChemical(location));
        } else {
            return new ChemicalTag(location);
        }
    };
    public static final Codec<Tag<Holder<Chemical>>> TAG_CODEC = tagCodec(TAG_CONVERTER);
    public static final StreamCodec<RegistryFriendlyByteBuf, Tag<Holder<Chemical>>> STREAM_TAG_CODEC = tagStreamCodec(TAG_CONVERTER);

    public static final Codec<GasFilter> CODEC = codec(GasFilter.class, TAG_CODEC);
    public static final StreamCodec<RegistryFriendlyByteBuf, GasFilter> STREAM_CODEC = streamCodec(GasFilter.class, STREAM_TAG_CODEC);

    public GasFilter(UUID id, @Nullable Tag<Holder<Chemical>> tag, @Nullable CompoundTag metadata, boolean exactMetadata, @Nullable DirectionalPosition destination, boolean invert) {
        super(id, tag, metadata, exactMetadata, destination, invert);
    }

    public GasFilter() {
        this(UUID.randomUUID(), null, null, false, null, false);
    }

    @Override
    public Codec<GasFilter> getCodec() {
        return CODEC;
    }

    @Override
    public StreamCodec<RegistryFriendlyByteBuf, GasFilter> getStreamCodec() {
        return STREAM_CODEC;
    }

}

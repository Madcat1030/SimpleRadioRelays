package dev.paul.simpleradiorepeaters.network;

import dev.paul.simpleradiorepeaters.SimpleRadioRepeaters;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

public final class CatalystPackets {
    private CatalystPackets() {}

    public record Catalog(List<ResourceLocation> items) implements CustomPacketPayload {
        public static final Type<Catalog> TYPE = new Type<>(SimpleRadioRepeaters.id("catalysts"));
        public static final StreamCodec<ByteBuf, Catalog> CODEC = StreamCodec.composite(
                ResourceLocation.STREAM_CODEC.apply(ByteBufCodecs.list()), Catalog::items, Catalog::new);

        public Catalog {
            items = List.copyOf(items);
        }

        @Override public Type<Catalog> type() { return TYPE; }
    }

    public record Request() implements CustomPacketPayload {
        public static final Request INSTANCE = new Request();
        public static final Type<Request> TYPE = new Type<>(SimpleRadioRepeaters.id("request_catalysts"));
        public static final StreamCodec<ByteBuf, Request> CODEC = StreamCodec.unit(INSTANCE);

        @Override public Type<Request> type() { return TYPE; }
    }
}

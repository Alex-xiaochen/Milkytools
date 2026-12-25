package com.milky.milkytools.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * Client -> server pickup request for Carpet-HYW-Addition's fake-player mail pickup.
 * <p>
 * The payload only carries the item id picked from the Litematica schematic. Count,
 * storage lookup and all validation stay on the server.
 * <p>
 * This class is only used (and registered) when Carpet-HYW-Addition is not installed on
 * the client. If it is installed, its own payload class with the same channel id and
 * format is used instead, because registering the same payload type twice would fail.
 */
public record ProjectionPickPayload(Identifier itemId) implements CustomPacketPayload {
    public static final Type<ProjectionPickPayload> TYPE = new Type<>(
            Identifier.fromNamespaceAndPath("carpet-hyw-addition", "projection_pick"));
    public static final StreamCodec<FriendlyByteBuf, ProjectionPickPayload> STREAM_CODEC =
            StreamCodec.of(ProjectionPickPayload::encode, ProjectionPickPayload::decode);

    private static void encode(FriendlyByteBuf buf, ProjectionPickPayload payload) {
        buf.writeIdentifier(payload.itemId);
    }

    private static ProjectionPickPayload decode(FriendlyByteBuf buf) {
        return new ProjectionPickPayload(buf.readIdentifier());
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

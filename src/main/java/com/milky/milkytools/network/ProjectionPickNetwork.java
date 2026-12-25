package com.milky.milkytools.network;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Sends a projection pick request to a server that has Carpet-HYW-Addition installed.
 * <p>
 * Milkytools has its own copy of the payload class for servers where Carpet-HYW is only
 * installed on the server side. When Carpet-HYW is also present on the client, its
 * payload class is the canonical one (its common initializer already registers the
 * channel), so we instantiate that class reflectively instead of registering a duplicate
 * payload type under the same id. {@link ClientPlayNetworking#canSend} is checked before
 * sending so servers without the channel receive nothing.
 */
public final class ProjectionPickNetwork {
    private static final Logger LOGGER = LoggerFactory.getLogger("Milkytools/ProjectionPick");
    private static final String HYW_MOD_ID = "carpet-hyw-addition";
    private static final String HYW_PAYLOAD_CLASS = "top.gcawebsite.network.ProjectionPickPayload";

    private static boolean hywLoaded;
    private static boolean payloadReady;

    private ProjectionPickNetwork() {
    }

    public static void register() {
        hywLoaded = FabricLoader.getInstance().isModLoaded(HYW_MOD_ID);
        if (!hywLoaded) {
            //? if >=26.1.2 {
            PayloadTypeRegistry.serverboundPlay().register(ProjectionPickPayload.TYPE, ProjectionPickPayload.STREAM_CODEC);
            //?} else {
            /*PayloadTypeRegistry.playC2S().register(ProjectionPickPayload.TYPE, ProjectionPickPayload.STREAM_CODEC);*/
            //?}
            payloadReady = true;
        }
    }

    public static void request(Identifier itemId) {
        if (itemId == null) {
            return;
        }
        try {
            if (hywLoaded) {
                Class<?> payloadClass = Class.forName(HYW_PAYLOAD_CLASS);
                Object type = payloadClass.getField("TYPE").get(null);
                if (!ClientPlayNetworking.canSend((CustomPacketPayload.Type<?>) type)) {
                    return;
                }
                Object payload = payloadClass.getConstructor(Identifier.class).newInstance(itemId);
                ClientPlayNetworking.send((CustomPacketPayload) payload);
            } else {
                if (!payloadReady || !ClientPlayNetworking.canSend(ProjectionPickPayload.TYPE)) {
                    return;
                }
                ClientPlayNetworking.send(new ProjectionPickPayload(itemId));
            }
        } catch (Throwable t) {
            LOGGER.warn("Failed to send projection pick request for {}", itemId, t);
        }
    }
}

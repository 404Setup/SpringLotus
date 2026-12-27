/*
 * Copyright (C) 2026  404Setup.
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the Free Software Foundation, either version 3 of the License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License along with this program. If not, see <https://www.gnu.org/licenses/>.
 */

package one.pkg.libsl.fabric.loader.network;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerConfigurationNetworking;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import one.pkg.libsl.api.loader.JavaLoader;
import one.pkg.libsl.api.network.*;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class FNet implements INet {
    private static final class ClientNetHolder {
        private static final ICNet INSTANCE = new FCNet();
    }

    private final Set<Identifier> playServerBound = ConcurrentHashMap.newKeySet();
    private final Set<Identifier> playClientBound = ConcurrentHashMap.newKeySet();
    private final Set<Identifier> configServerBound = ConcurrentHashMap.newKeySet();
    private final Set<Identifier> configClientBound = ConcurrentHashMap.newKeySet();

    @Override
    public ICNet client() {
        if (!JavaLoader.INSTANCE.isClient()) {
            return null;
        }
        return ClientNetHolder.INSTANCE;
    }

    @Override
    public boolean canSend(ServerPlayer player, Identifier channelName) {
        return ServerPlayNetworking.canSend(player, channelName);
    }

    @Override
    public boolean canSend(ServerPlayer player, CustomPacketPayload payload) {
        return ServerPlayNetworking.canSend(player, payload.type());
    }

    @Override
    public boolean canSend(@NotNull ServerPlayer player, CustomPacketPayload.Type<?> type) {
        return ServerPlayNetworking.canSend(player, type);
    }

    @Override
    public boolean canSend(ServerGamePacketListenerImpl listener, Identifier channelName) {
        return ServerPlayNetworking.canSend(listener, channelName);
    }

    @Override
    public boolean canSend(ServerGamePacketListenerImpl listener, CustomPacketPayload.Type<?> type) {
        return ServerPlayNetworking.canSend(listener, type);
    }

    @Override
    public boolean canSend(ServerGamePacketListenerImpl listener, CustomPacketPayload payload) {
        return ServerPlayNetworking.canSend(listener, payload.type());
    }

    @Override
    public <T extends CustomPacketPayload> void registerPayload(
            @NotNull CustomPacketPayload.Type<T> type,
            @NotNull StreamCodec<FriendlyByteBuf, T> codec,
            @Nullable NetSrc.Direction direction,
            boolean clientBound,
            boolean serverBound
    ) {
        boolean isConfig = direction == NetSrc.Direction.CONFIGURATION;
        if (serverBound) {
            if (isConfig) {
                PayloadTypeRegistry.serverboundConfiguration().register(type, codec);
                configServerBound.add(type.id());
            } else {
                PayloadTypeRegistry.serverboundPlay().register(type, codec);
                playServerBound.add(type.id());
            }
        }
        if (clientBound) {
            if (isConfig) {
                PayloadTypeRegistry.clientboundConfiguration().register(type, codec);
                configClientBound.add(type.id());
            } else {
                PayloadTypeRegistry.clientboundPlay().register(type, codec);
                playClientBound.add(type.id());
            }
        }
    }

    @Override
    public <T extends CustomPacketPayload> void serverHandler(
            @NotNull CustomPacketPayload.Type<T> type,
            @NotNull NetHandler handler
    ) {
        if (playServerBound.contains(type.id())) {
            ServerPlayNetworking.registerGlobalReceiver(type, (payload, ctx) -> {
                var run = handler.handle(ctx.server(), ctx.player(), null, payload);
                if (run != null) ctx.server().execute(run);
            });
        }
        if (configServerBound.contains(type.id())) {
            ServerConfigurationNetworking.registerGlobalReceiver(type, (payload, ctx) -> {
                var run = handler.handle(ctx.server(), null, ctx.packetListener(), payload);
                if (run != null) ctx.server().execute(run);
            });
        }
    }

    @Override
    public <T extends CustomPacketPayload> void clientHandler(
            @NotNull CustomPacketPayload.Type<T> type,
            @NotNull CNetHandler handler
    ) {
        if (!JavaLoader.INSTANCE.isClient()) {
            return;
        }
        ICNet clientNet = client();
        if (playClientBound.contains(type.id())) {
            clientNet.registerGlobalReceiver(type, handler, NetSrc.Direction.PLAY);
        }
        if (configClientBound.contains(type.id())) {
            clientNet.registerGlobalReceiver(type, handler, NetSrc.Direction.CONFIGURATION);
        }
    }
}

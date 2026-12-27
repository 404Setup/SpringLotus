/*
 * Copyright (C) 2026  404Setup.
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the Free Software Foundation, either version 3 of the License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License along with this program. If not, see <https://www.gnu.org/licenses/>.
 */

package one.pkg.libsl.neoforge.loader.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerConfigurationPacketListenerImpl;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.handling.IPayloadHandler;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import one.pkg.libsl.api.loader.JavaLoader;
import one.pkg.libsl.api.network.*;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@SuppressWarnings("all")
public class NFNet implements INet, NetPayloadRegistrar,
        IPayloadHandler<CustomPacketPayload> {
    private record PhaseKey(Identifier id, NetSrc.Direction direction) {
    }

    public final Map<Identifier, NetSrc> REGISTRIES = new ConcurrentHashMap<>();
    private final Map<PhaseKey, NetSrc> entriesByPhase = new ConcurrentHashMap<>();
    private final Set<Identifier> optionalIds = ConcurrentHashMap.newKeySet();
    private final Map<Identifier, NetHandler> pendingServerHandlers = new ConcurrentHashMap<>();
    private final Map<Identifier, CNetHandler> pendingClientHandlers = new ConcurrentHashMap<>();
    private volatile ICNet client;
    private final NFONet optional;

    public NFNet() {
        this.optional = new NFONet(this);
    }

    NFNet(Void v) {
        this.optional = null;
    }

    @Override
    public NFONet optional() {
        return optional;
    }

    @Override
    public boolean canSend(ServerPlayer player, Identifier channelName) {
        return player.connection != null && player.connection.hasChannel(channelName);
    }

    @Override
    public boolean canSend(ServerPlayer player, CustomPacketPayload payload) {
        return player.connection != null && player.connection.hasChannel(payload);
    }

    @Override
    public boolean canSend(@NotNull ServerPlayer player, CustomPacketPayload.Type<?> type) {
        return player.connection != null && player.connection.hasChannel(type);
    }

    @Override
    public boolean canSend(ServerGamePacketListenerImpl listener, Identifier channelName) {
        return listener.hasChannel(channelName);
    }

    @Override
    public boolean canSend(ServerGamePacketListenerImpl listener, CustomPacketPayload.Type<?> type) {
        return listener.hasChannel(type);
    }

    @Override
    public boolean canSend(ServerGamePacketListenerImpl listener, CustomPacketPayload payload) {
        return listener.hasChannel(payload);
    }

    @Override
    public <T extends CustomPacketPayload> void registerPayload(
            @NotNull CustomPacketPayload.Type<T> type,
            @NotNull StreamCodec<FriendlyByteBuf, T> codec,
            @Nullable NetSrc.Direction direction,
            boolean clientBound,
            boolean serverBound
    ) {
        registerPayloadInternal(type, codec, direction, clientBound, serverBound, false);
    }

    <T extends CustomPacketPayload> void registerPayloadInternal(
            @NotNull CustomPacketPayload.Type<T> type,
            @NotNull StreamCodec<FriendlyByteBuf, T> codec,
            @Nullable NetSrc.Direction direction,
            boolean clientBound,
            boolean serverBound,
            boolean isOptional
    ) {
        NetSrc.Direction effectiveDir = direction != null ? direction : NetSrc.Direction.PLAY;
        PhaseKey key = new PhaseKey(type.id(), effectiveDir);
        NetSrc<T> n = entriesByPhase.computeIfAbsent(key, _ -> new NetSrc<>(type, codec));
        n.direction = effectiveDir;
        if (clientBound) n.isClientBound = true;
        if (serverBound) n.isServerBound = true;

        NetHandler pendingServer = pendingServerHandlers.get(type.id());
        if (pendingServer != null && n.Handler == null) {
            n.Handler = pendingServer;
        }
        CNetHandler pendingClient = pendingClientHandlers.get(type.id());
        if (pendingClient != null && n.ClientHandler == null) {
            n.ClientHandler = pendingClient;
        }

        if (isOptional) {
            optionalIds.add(type.id());
        } else {
            optionalIds.remove(type.id());
        }
        REGISTRIES.put(type.id(), n);
    }

    @Override
    public <T extends CustomPacketPayload> void serverHandler(
            @NotNull CustomPacketPayload.Type<T> type,
            @NotNull NetHandler handler
    ) {
        pendingServerHandlers.put(type.id(), handler);
        boolean found = false;
        for (Map.Entry<PhaseKey, NetSrc> entry : entriesByPhase.entrySet()) {
            if (entry.getKey().id().equals(type.id())) {
                entry.getValue().Handler = handler;
                found = true;
            }
        }
        if (!found) {
            NetSrc<T> v = REGISTRIES.get(type.id());
            if (v != null) {
                v.Handler = handler;
            }
        }
    }

    @Override
    public <T extends CustomPacketPayload> void clientHandler(
            @NotNull CustomPacketPayload.Type<T> type,
            @NotNull CNetHandler handler
    ) {
        pendingClientHandlers.put(type.id(), handler);
        boolean found = false;
        for (Map.Entry<PhaseKey, NetSrc> entry : entriesByPhase.entrySet()) {
            if (entry.getKey().id().equals(type.id())) {
                entry.getValue().ClientHandler = handler;
                found = true;
            }
        }
        if (!found) {
            NetSrc<T> v = REGISTRIES.get(type.id());
            if (v != null) {
                v.ClientHandler = handler;
            }
        }
    }

    NetSrc<?> getEntry(Identifier id, NetSrc.Direction direction) {
        NetSrc<?> entry = entriesByPhase.get(new PhaseKey(id, direction));
        return entry != null ? entry : REGISTRIES.get(id);
    }

    @Override
    public void handle(@NotNull CustomPacketPayload payload, @NotNull IPayloadContext context) {
        boolean isConfig = context.listener() instanceof ServerConfigurationPacketListenerImpl;
        NetSrc.Direction direction = isConfig ? NetSrc.Direction.CONFIGURATION : NetSrc.Direction.PLAY;
        var v = getEntry(payload.type().id(), direction);
        if (v == null || v.Handler == null) return;
        Runnable runnable;
        if (isConfig) {
            runnable = v.Handler.handle(JavaLoader.INSTANCE.server(),
                    null, (ServerConfigurationPacketListenerImpl) context.listener(), payload);
        } else if (context.player() instanceof ServerPlayer serverPlayer) {
            runnable = v.Handler.handle(serverPlayer.level().getServer(),
                    serverPlayer, null, payload);
        } else {
            return;
        }
        if (runnable != null) context.enqueueWork(runnable);
    }

    @Override
    public void onPayloadRegistrar(PayloadRegistrar registrar) {
        registerWithOptionalFilter(registrar, false);
    }

    void registerWithOptionalFilter(PayloadRegistrar registrar, boolean matchOptional) {
        for (Map.Entry<PhaseKey, NetSrc> entry : entriesByPhase.entrySet()) {
            Identifier id = entry.getKey().id();
            if (optionalIds.contains(id) != matchOptional) continue;
            var v = entry.getValue();

            boolean bidirectional = v.isClientBound && v.isServerBound;
            boolean isPlay = entry.getKey().direction() == NetSrc.Direction.PLAY;

            if (bidirectional) {
                if (isPlay) registrar.playBidirectional(v.TYPE, v.CODEC, this);
                else registrar.configurationBidirectional(v.TYPE, v.CODEC, this);
            } else if (v.isServerBound) {
                if (isPlay) registrar.playToServer(v.TYPE, v.CODEC, this);
                else registrar.configurationToServer(v.TYPE, v.CODEC, this);
            } else if (v.isClientBound) {
                if (isPlay) registrar.playToClient(v.TYPE, v.CODEC);
                else registrar.configurationToClient(v.TYPE, v.CODEC);
            }
        }
    }

    @Override
    public ICNet client() {
        if (!JavaLoader.INSTANCE.isClient()) {
            return null;
        }
        ICNet local = this.client;
        if (local == null) {
            synchronized (this) {
                local = this.client;
                if (local == null) {
                    local = new NFCNet(this);
                    this.client = local;
                }
            }
        }
        return local;
    }
}

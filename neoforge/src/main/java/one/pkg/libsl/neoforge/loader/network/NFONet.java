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
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import one.pkg.libsl.api.network.CNetHandler;
import one.pkg.libsl.api.network.ICNet;
import one.pkg.libsl.api.network.NetHandler;
import one.pkg.libsl.api.network.NetSrc;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Optional networking implementation for NeoForge.
 */
@SuppressWarnings("unchecked")
public class NFONet extends NFNet {
    private final NFNet parent;

    /**
     * Constructs an {@code Optional} networking instance.
     *
     * @param parent the parent {@code NeoForgeNetworking} instance
     */
    public NFONet(NFNet parent) {
        super((Void) null);
        this.parent = parent;
    }

    @Override
    public NFONet optional() {
        return this;
    }

    @Override
    public boolean canSend(ServerPlayer player, Identifier channelName) {
        return parent.canSend(player, channelName);
    }

    @Override
    public boolean canSend(ServerPlayer player, CustomPacketPayload payload) {
        return parent.canSend(player, payload);
    }

    @Override
    public boolean canSend(@NotNull ServerPlayer player, CustomPacketPayload.Type<?> type) {
        return parent.canSend(player, type);
    }

    @Override
    public boolean canSend(ServerGamePacketListenerImpl listener, Identifier channelName) {
        return parent.canSend(listener, channelName);
    }

    @Override
    public boolean canSend(ServerGamePacketListenerImpl listener, CustomPacketPayload.Type<?> type) {
        return parent.canSend(listener, type);
    }

    @Override
    public boolean canSend(ServerGamePacketListenerImpl listener, CustomPacketPayload payload) {
        return parent.canSend(listener, payload);
    }

    @Override
    public <T extends CustomPacketPayload> void registerPayload(
            @NotNull CustomPacketPayload.Type<T> type,
            @NotNull StreamCodec<FriendlyByteBuf, T> codec,
            @Nullable NetSrc.Direction direction,
            boolean clientBound,
            boolean serverBound
    ) {
        parent.registerPayloadInternal(type, codec, direction, clientBound, serverBound, true);
    }

    @Override
    public <T extends CustomPacketPayload> void serverHandler(
            @NotNull CustomPacketPayload.Type<T> type,
            @NotNull NetHandler handler
    ) {
        parent.serverHandler(type, handler);
    }

    @Override
    public <T extends CustomPacketPayload> void clientHandler(
            @NotNull CustomPacketPayload.Type<T> type,
            @NotNull CNetHandler handler
    ) {
        parent.clientHandler(type, handler);
    }

    @Override
    public void handle(@NotNull CustomPacketPayload payload, @NotNull IPayloadContext context) {
        parent.handle(payload, context);
    }

    @Override
    public void onPayloadRegistrar(PayloadRegistrar registrar) {
        parent.registerWithOptionalFilter(registrar, true);
    }

    @Override
    public ICNet client() {
        return parent.client();
    }
}

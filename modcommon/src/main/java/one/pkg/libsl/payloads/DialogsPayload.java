/*
 * Copyright (C) 2026  404Setup.
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the Free Software Foundation, either version 3 of the License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License along with this program. If not, see <https://www.gnu.org/licenses/>.
 */

package one.pkg.libsl.payloads;

import com.google.gson.Gson;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import one.pkg.libsl.api.loader.JavaLoader;
import one.pkg.libsl.api.ui.oreui.OreUIDialog;
import one.pkg.libsl.internal.InternalShared;
import org.jspecify.annotations.NonNull;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

@SuppressWarnings("unused")
public class DialogsPayload implements CustomPacketPayload {
    /**
     * The type of the dialogs payload.
     */
    public static final CustomPacketPayload.Type<DialogsPayload> TYPE = InternalShared.type("dialogs");
    /**
     * The codec for the dialogs payload.
     */
    public static final StreamCodec<FriendlyByteBuf, DialogsPayload> CODEC =
            DialogPayload.CODEC.apply(ByteBufCodecs.list())
                    .map(DialogsPayload::new, DialogsPayload::dialogPayloadList);

    private static final Gson GSON = new Gson();

    private String dialogs;
    private final List<DialogPayload> dialogPayloadList;

    public DialogsPayload(String dialogs) {
        DialogPayload[] parsed = GSON.fromJson(Objects.requireNonNull(dialogs, "dialogs must not be null"), DialogPayload[].class);
        if (parsed == null) {
            throw new IllegalArgumentException("dialogs JSON must decode to a non-null array");
        }
        this.dialogPayloadList = copyValidated(Arrays.asList(parsed));
        this.dialogs = dialogs;
    }

    public DialogsPayload(DialogPayload... payloads) {
        Objects.requireNonNull(payloads, "payloads must not be null");
        this.dialogPayloadList = copyValidated(Arrays.asList(payloads));
    }

    public DialogsPayload(List<DialogPayload> payloads) {
        Objects.requireNonNull(payloads, "payloads must not be null");
        this.dialogPayloadList = copyValidated(payloads);
    }

    private static List<DialogPayload> copyValidated(List<DialogPayload> payloads) {
        List<DialogPayload> copy = new ArrayList<>(payloads.size());
        for (DialogPayload payload : payloads) {
            Objects.requireNonNull(payload, "dialog payload element must not be null");
            Objects.requireNonNull(payload.title(), "dialog payload title must not be null");
            Objects.requireNonNull(payload.desc(), "dialog payload desc must not be null");
            copy.add(payload);
        }
        return List.copyOf(copy);
    }

    public void send(ServerPlayer player) {
        if (JavaLoader.INSTANCE.net().canSend(player, this)) {
            JavaLoader.INSTANCE.net().send(player, this);
        }
    }

    public String dialogs() {
        String cached = this.dialogs;
        if (cached == null) {
            cached = GSON.toJson(this.dialogPayloadList);
            this.dialogs = cached;
        }
        return cached;
    }

    public DialogPayload[] dialogPayloads() {
        return dialogPayloadList.toArray(new DialogPayload[0]);
    }

    public List<DialogPayload> dialogPayloadList() {
        return dialogPayloadList;
    }

    @Override
    public @NonNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static class ClientHandle {
        private ClientHandle() {
        }

        public static void send(LocalPlayer player, DialogPayload payload) {
            JavaLoader.INSTANCE.net().client().send(player, payload);
        }

        /**
         * Handles the dialog payload on the client.
         *
         * @param payload The dialog payload.
         */
        public static void handle(DialogsPayload payload) {
            if (!payload.dialogPayloadList.isEmpty()) {
                showDialog(payload, 0, null);
            }
        }

        private static void showDialog(DialogsPayload payload, int index, Screen cachedScreen) {
            JavaLoader.INSTANCE.client()
                    .setScreen((currentScreen) -> buildDialog(payload, index,
                            cachedScreen != null ? cachedScreen : currentScreen));
        }

        private static OreUIDialog buildDialog(DialogsPayload payload, int index, Screen actualLastScreen) {
            List<DialogPayload> list = payload.dialogPayloadList;
            DialogPayload current = list.get(index);
            boolean isFirst = index == 0;
            boolean isLast = index == list.size() - 1;
            boolean showCancel = !isFirst || (list.size() > 1 && current.showCanceled());

            return new OreUIDialog(Component.literal(current.title()), actualLastScreen)
                    .content(Component.literal(current.desc()))
                    .showCancel(showCancel)
                    .confirmText(Component.literal(isLast ? "Close" : "Next"))
                    .cancelText(Component.literal(isFirst ? "Close" : "Previous"))
                    .onConfirm(() -> {
                        if (!isLast) {
                            Minecraft.getInstance().execute(() ->
                                    Minecraft.getInstance().gui.setScreen(buildDialog(payload, index + 1, actualLastScreen)));
                        }
                    })
                    .onCancel(() -> {
                        if (!isFirst) {
                            Minecraft.getInstance().execute(() ->
                                    Minecraft.getInstance().gui.setScreen(buildDialog(payload, index - 1, actualLastScreen)));
                        }
                    });
        }
    }
}

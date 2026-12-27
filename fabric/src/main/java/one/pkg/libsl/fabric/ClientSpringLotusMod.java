/*
 * Copyright (C) 2026  404Setup.
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the Free Software Foundation, either version 3 of the License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License along with this program. If not, see <https://www.gnu.org/licenses/>.
 */

package one.pkg.libsl.fabric;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;

/**
 * Client-only Fabric initializer keeping client API references out of the common entrypoint.
 */
public class ClientSpringLotusMod implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientLifecycleEvents.CLIENT_STARTED.register(
                client ->
                        one.pkg.libsl.api.event.client.lifecycle.ClientLifecycleEvents
                                .CLIENT_STARTED.invoker().onClientStarted(client)
        );

        ClientLifecycleEvents.CLIENT_STOPPING.register(
                client ->
                        one.pkg.libsl.api.event.client.lifecycle.ClientLifecycleEvents
                                .CLIENT_STOPPING.invoker().onClientStopping(client)
        );
    }
}

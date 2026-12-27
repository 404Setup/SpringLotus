/*
 * Copyright (C) 2026  404Setup.
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the Free Software Foundation, either version 3 of the License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License along with this program. If not, see <https://www.gnu.org/licenses/>.
 */

package one.pkg.libsl.neoforge.listener;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import one.pkg.libsl.api.event.entity.ServerLivingEntityEvents;

public class ServerLivingEntityListener {
    @SubscribeEvent
    public void onLivingIncomingDamage(LivingIncomingDamageEvent event) {
        if (ServerLivingEntityEvents.ALLOW_DAMAGE.canSkip()) return;
        if (!ServerLivingEntityEvents.ALLOW_DAMAGE.invoker()
                .allowDamage(event.getEntity(), event.getSource(), event.getAmount()))
            event.setCanceled(true);
    }

    @SubscribeEvent
    public void onLivingEntityDeath(LivingDeathEvent event) {
        if (ServerLivingEntityEvents.AFTER_DEATH.canSkip()) return;
        ServerLivingEntityEvents.AFTER_DEATH.invoker().afterDeath(event.getEntity(), event.getSource());
    }

    @SubscribeEvent
    public void onLivingDamage(LivingDamageEvent.Post event) {
        if (ServerLivingEntityEvents.AFTER_DAMAGE.canSkip() || event.getEntity().isDeadOrDying()) return;
        float blocked = event.getBlockedDamage();
        float damageTaken = Math.max(0f, event.getOriginalDamage() - blocked);
        ServerLivingEntityEvents.AFTER_DAMAGE.invoker().afterDamage(
                event.getEntity(),
                event.getSource(),
                event.getOriginalDamage(),
                damageTaken,
                blocked != 0f
        );
    }
}

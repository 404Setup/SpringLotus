/*
 * Copyright (C) 2026  404Setup.
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the Free Software Foundation, either version 3 of the License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License along with this program. If not, see <https://www.gnu.org/licenses/>.
 */

package one.pkg.libsl.neoforge.loader;

import net.neoforged.fml.loading.moddiscovery.ModFileInfo;
import one.pkg.libsl.api.loader.Mod;

public class NFMod implements Mod {
    private final String version;

    public NFMod(ModFileInfo info) {
        this(info, null);
    }

    public NFMod(ModFileInfo info, String modid) {
        String resolved = null;
        if (modid != null) {
            for (var modInfo : info.getMods()) {
                if (modid.equals(modInfo.getModId())) {
                    resolved = modInfo.getVersion().toString();
                    break;
                }
            }
        }
        this.version = resolved != null ? resolved : info.versionString();
    }

    @Override
    public String version() {
        return version;
    }
}

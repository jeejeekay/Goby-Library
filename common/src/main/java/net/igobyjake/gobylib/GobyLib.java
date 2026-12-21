package net.igobyjake.gobylib;

import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Goby Lib: shared code for igobyjake's mods, open for anyone to build on.
 *
 * What's in it (each package has its own notes):
 *  - ability:  behaviours a mob effect can carry (echolocation, deflect, sonic counter, zap, blast protection).
 *              Mods register their own effects and bind abilities to them with Abilities.bind.
 *  - setbonus: armor sets that give an effect while worn (SetBonus.builder(...).register()), so a set bonus and
 *              a potion can be the very same effect.
 *  - shine:    client-only looks: the tool pull-out shine (item model property "gobylib:pullout") and the worn
 *              armor's animated shine layers and shifting tint (ArmorShine).
 *
 * The library registers no items, blocks or effects of its own. It only ships one damage type (gobylib:zap),
 * the default for the Zap ability. Everything in this source folder is vanilla-only and shared by the NeoForge
 * and Fabric builds; each loader has a small entry class that hooks the events up.
 */
public final class GobyLib {
    public static final String MOD_ID = "gobylib";
    public static final Logger LOGGER = LoggerFactory.getLogger("Goby Lib");

    private GobyLib() {}

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }
}

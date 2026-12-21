package net.igobyjake.gobylib.ability;

/**
 * Something an effect does while an entity has it (or wears a set bonus that gives it).
 * Abilities are plain objects holding their settings; bind them to an effect with {@link Abilities#bind}.
 * The library's own abilities: {@link Echolocation}, {@link Deflect}, {@link SonicCounter}, {@link Zap},
 * {@link BlastProtection}. Other mods can make their own and look them up with {@link Abilities#find}.
 */
public interface Ability {
}

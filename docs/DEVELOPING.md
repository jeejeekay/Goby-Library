# Goby Lib: developer notes

## Repo layout
One branch per Minecraft version: `mc/1.21.11`, `mc/26.1`, `mc/26.2`, `mc/26.3`. Each branch holds:

| Folder | What |
|---|---|
| `common/src/main` | All the library's code and data, vanilla-only (Mojang names). Both loaders compile these same files. |
| `common/src/gametest` | The GameTests (`GobyChecks`), shared by both loaders. |
| `neoforge/` | NeoForge project: `GobyLibNeoForge` (events), `GobyLibNeoForgeClient` (client events), `neoforge.mods.toml`, mixin config. |
| `fabric/` | Fabric project: `GobyLibFabric`, `GobyLibFabricClient`, two Fabric-only mixins, `fabric.mod.json`, mixin config. |
| `tools/` | `pullout_frames.py` and `shine_frames.py` make the shine frames (Python + Pillow). |

Each loader folder builds on its own (`cd neoforge && ./gradlew build`), with the Java its Minecraft version runs on
(`java_version` in its `gradle.properties`). Jars: `gobylib-<loader>-mc<version>-<mod version>.jar`.
`./gradlew publish` also writes a Maven repository to `<loader>/repo`. GitHub Actions builds both loaders on every push,
runs the GameTests and uploads the jars.

Differences between the version branches are kept small:
- the build settings (`gradle.properties`, plugin versions, wrapper, workflow Java);
- `Zap.clearHitCooldown`: `damageCooldownTime` on 26.3, `invulnerableTime` before;
- the Fabric `EquipmentLayerRendererMixin`: the `armorCutoutNoCullGlint` hook only exists on 26.3;
- 1.21.11 Fabric uses `fabric-loom-remap` with Mojang mappings and `modImplementation`.

When a fix touches `common/`, make it on every branch.

## Using it from a mod

### Depending on it
Goby Lib is **not bundled** inside other mods. It is uploaded on its own, and mods list it as a required dependency,
so players install it next to them (Modrinth and CurseForge show it as a required dependency and install it with the mod).

1. Declare it.
   - NeoForge `neoforge.mods.toml`:
     ```toml
     [[dependencies.${mod_id}]]
         modId="gobylib"
         type="required"
         versionRange="[1.0.0,2)"
         ordering="AFTER"
         side="BOTH"
     ```
   - Fabric `fabric.mod.json`: `"depends": { "gobylib": ">=1.0.0" }`.
2. Compile against it, and have it at runtime in dev (runClient / GameTests). Build the library's Maven repo with
   `./gradlew publish` in the library's loader folder, then:
   ```groovy
   repositories { maven { url = file('../../Goby-Library/neoforge/repo') } }   // wherever the library is checked out
   dependencies {
       implementation "net.igobyjake.gobylib:gobylib-neoforge-mc26.3:1.0.0"            // NeoForge
       // Fabric 26.x: implementation "net.igobyjake.gobylib:gobylib-fabric-mc26.3:1.0.0"
       // Fabric 1.21.11 (remapped): modImplementation "net.igobyjake.gobylib:gobylib-fabric-mc1.21.11:1.0.0"
   }
   ```
   No `jarJar` / `include`.
3. CI: check out `jeejeekay/Goby-Library` at the same branch name and run `./gradlew publish` in the loader
   folder before building the mod, the same way the Rose Gold sister mods build Rose Gold Equipment first.

### Effects and abilities
A mod registers its own effects as usual (any `MobEffect`; a plain subclass with a colour is enough). If an effect
should *do* something (e.g. a potion), the mod binds abilities to the effect's id during setup:
```java
Abilities.bind(Identifier.fromNamespaceAndPath("deeprosegold", "deep_vision"),
        Echolocation.builder().range(() -> DrgConfig.echolocationRange).build());
```
Every ability's settings take suppliers, so a config value is read each time and a change applies straight away.
Defaults match the Rose Gold sister mods. See each class's comment:
- `Echolocation`: `enabled`, `sneakOnly`, `range`, `fullGlow`, `heartbeatInterval`, `mountShareRange`.
- `Deflect`: `chance`, `sneakMultiplier`, `sound`, `particles`, `sneakCue`. It has no sound or particles unless you give them, so it works on versions without the creaking.
- `SonicCounter`: `chance`, `damage`, `cooldown`.
- `Zap`: `chance`, `damage`, `damageType` (default `gobylib:zap`), `color`.
- `BlastProtection.of(reduction)`.

The library hooks the events once for every mod, so a mod using these abilities needs no event code of its own.
An entity has an ability while it has an effect it's bound to, or while it wears a set bonus that has it.

Your own abilities: implement `Ability`, bind them the same way, and find them with `Abilities.find(entity, MyAbility.class)`.

### Set bonuses
A set bonus has its own abilities, and a label effect that only shows the bonus in the inventory (the label does nothing
by itself, so giving it by command gives no bonus):
```java
SetBonus.builder(Identifier.fromNamespaceAndPath("deeprosegold", "deep_rosey"))   // the label effect
        .armor(ModTags.Items.ARMOR)                 // the 4 armor slots
        .mountArmor(ModTags.Items.MOUNT_ARMOR)      // optional
        .abilities(echolocation, sonicCounter)      // what the set does
        .showEffect(() -> DrgConfig.setBonusEffect) // optional
        .register();
```
Players wearing the set get the label (infinite, no particles) and lose it when they take the set off. Mobs aren't given
the label, but their armor still gives the abilities. A mount in the mount armor has the bonus, and so does whoever rides it.
A potion that does part of the same thing is its own effect, with the same ability objects bound to it.

### Pull-out shine
No code. Run `tools/pullout_frames.py` on your item definitions. It makes 8 frame textures and models, and wraps the
item model in a `range_dispatch` on `gobylib:pullout`. Optional fields on the property: `"frames"` (default 8) and
`"frame_ms"` (default 60).

### Armor shine
1. Add an extra layer to the armor's equipment JSON. It holds only the shine pixels, e.g. `"texture": "deeprosegold:deep_rose_gold_glint"`.
2. Make its frames with `tools/shine_frames.py <equipment folder> <name> [--twinkle]`.
3. From your client setup (NeoForge client mod constructor, Fabric client entrypoint):
```java
ArmorShine.forItems(ModItems.HELMET, ModItems.CHESTPLATE, ModItems.LEGGINGS, ModItems.BOOTS)
        .animate("deeprosegold", "deep_rose_gold_glint", ShineAnimation.SWEEP)
        .tint(ColorCycle.WITHER_ROSE)   // optional shifting tint
        .register();
```
On NeoForge the library gives those items an `IClientItemExtensions`. NeoForge allows only one per item, so if your item
already has one, call `ArmorShine.texture(...)` / `ArmorShine.tint(...)` from it instead.

## GameTests
`GobyChecks` binds each ability to a vanilla effect that nothing else uses in a test world (luck, unluck, dolphin's grace,
hero of the village, conduit power). It then checks that the loader's hooks fire:
- a deflected hit does no damage;
- blast protection about halves explosion damage;
- a zap and a sonic counter hurt the attacker;
- a set bonus gives and removes its effect, gives its abilities with the armor alone, works through mount armor and for the rider, and never removes a potion's effect.

Run them with `./gradlew runGameTestServer` (NeoForge) or `./gradlew runGameTest` (Fabric).

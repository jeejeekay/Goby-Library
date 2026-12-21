# Goby Lib

Shared code for igobyjake's mods (Wither, Deep and Creaking Rose Gold Equipment, Neopian Omelettes and more).
**It adds nothing to the game by itself.** Install it when a mod needs it (it is a separate download, listed as a required dependency).

Anyone is welcome to build on it. It provides:

- **Effect abilities.** You register your own mob effect and bind abilities to it. The library runs them:
  - **Echolocation:** sneak to send out a heartbeat ring that outlines mobs through walls. Noisy mobs glow.
  - **Deflect:** a chance to cancel a hit completely, higher while sneaking.
  - **Sonic counter:** a chance to answer a hit with a small warden sonic boom.
  - **Zap:** a chance to shock a melee attacker. The shock ignores armor.
  - **Blast protection:** explosions do less damage.
- **Set bonuses.** An armor set (and optionally horse or nautilus armor) has abilities while it is worn, with an effect shown in the inventory as its label.
- **Shine effects (client):**
  - The tool pull-out shine is an item model property, `gobylib:pullout`, that you use in JSON with no code.
  - Worn armor can have animated shine layers and a slowly shifting tint (`ArmorShine`).

Versions: Minecraft 1.21.11, 26.1, 26.2 and 26.3, each for NeoForge and Fabric (Fabric needs Fabric API).
Older versions will follow, with the parts that version can't support left out.

How to use it from a mod: [docs/DEVELOPING.md](docs/DEVELOPING.md).

License: MIT.

package net.igobyjake.gobylib.gametest;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

// Fabric runs every @GameTest method listed through the "fabric-gametest" entrypoint
// (src/gametest/resources/fabric.mod.json). The checks themselves are in GobyChecks (common/src/gametest).
public class GobyGameTests {
    // An empty 13x9x13 room (common/src/gametest/resources/data/gobylib/structure/arena.nbt).
    private static final String ARENA = "gobylib:arena";

    @GameTest(structure = ARENA, maxTicks = 100)
    public void deflect(GameTestHelper helper) { GobyChecks.deflect(helper); }

    @GameTest(structure = ARENA, maxTicks = 100)
    public void blastProtection(GameTestHelper helper) { GobyChecks.blastProtection(helper); }

    @GameTest(structure = ARENA, maxTicks = 100)
    public void zap(GameTestHelper helper) { GobyChecks.zap(helper); }

    @GameTest(structure = ARENA, maxTicks = 100)
    public void sonicCounter(GameTestHelper helper) { GobyChecks.sonicCounter(helper); }

    @GameTest(structure = ARENA, maxTicks = 100)
    public void setBonus(GameTestHelper helper) { GobyChecks.setBonus(helper); }
}

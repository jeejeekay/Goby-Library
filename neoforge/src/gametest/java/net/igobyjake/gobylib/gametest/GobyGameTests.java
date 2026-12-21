package net.igobyjake.gobylib.gametest;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;

/**
 * Registers each check in GobyChecks (common/src/gametest) as a GameTest function. Each one also has a
 * data/gobylib/test_instance/<name>.json saying how to run it. Run them all with: gradlew runGameTestServer
 */
@EventBusSubscriber(modid = "gobylib")
public final class GobyGameTests {
    @SubscribeEvent
    public static void register(RegisterEvent event) {
        event.register(Registries.TEST_FUNCTION, helper -> {
            helper.register(id("deflect"), GobyChecks::deflect);
            helper.register(id("blast_protection"), GobyChecks::blastProtection);
            helper.register(id("zap"), GobyChecks::zap);
            helper.register(id("sonic_counter"), GobyChecks::sonicCounter);
            helper.register(id("set_bonus"), GobyChecks::setBonus);
        });
    }

    private static Identifier id(String name) {
        return Identifier.fromNamespaceAndPath("gobylib", name);
    }
}

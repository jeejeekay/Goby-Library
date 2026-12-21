package net.igobyjake.gobylib.shine;

import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Client only: animated shine layers and a shifting tint on worn armor.
 *
 * Worn armor textures aren't on a texture atlas, so .mcmeta animation doesn't work for them. Instead the armor's
 * equipment JSON gets an extra layer (e.g. <code>deeprosegold:deep_rose_gold_glint</code>) holding only the shine
 * pixels, and this class swaps that layer's texture for the current frame, <code>deep_rose_gold_glint_&lt;n&gt;.png</code>,
 * in the same folder (frames made by tools/shine_frames.py). The base texture can be repainted without touching them.
 *
 * Register once from your client setup (NeoForge: the client mod class's constructor; Fabric: the client entrypoint):
 * <pre>
 *   ArmorShine.forItems(ModItems.HELMET, ModItems.CHESTPLATE, ModItems.LEGGINGS, ModItems.BOOTS)
 *           .animate("witherrosegold", "wither_rose_gold_glint", ShineAnimation.SWEEP)
 *           .animate("witherrosegold", "wither_rose_gold_twinkle", ShineAnimation.TWINKLE)
 *           .tint(ColorCycle.WITHER_ROSE)        // optional
 *           .register();
 * </pre>
 * The texture is matched by namespace and file name in any layer folder (humanoid, humanoid_leggings,
 * humanoid_baby...). The items are needed on NeoForge, where the library hooks the armor through
 * IClientItemExtensions; an item can only have one of those, so if your item already has its own, call
 * {@link #texture} and {@link #tint} from it instead of using forItems. Fabric hooks every armor layer with a mixin.
 */
public final class ArmorShine {
    /** One registration: the items, plus what to do to them. */
    public record Spec(List<ItemLike> items, Map<String, ShineAnimation> animations, ColorCycle tint) {}

    private record Animated(Identifier[] frames, ShineAnimation animation) {}

    private static final Animated NONE = new Animated(new Identifier[0], null);
    private static final List<Spec> SPECS = new CopyOnWriteArrayList<>();
    /** "namespace:file name" -> animation, from every spec. */
    private static final Map<String, ShineAnimation> ANIMATIONS = new ConcurrentHashMap<>();
    /** Every texture asked about so far, with its frames (or NONE). */
    private static final Map<Identifier, Animated> CACHE = new ConcurrentHashMap<>();
    private static volatile Map<Item, ColorCycle> tints;

    private ArmorShine() {}

    /**
     * The armor items (NeoForge: DeferredItems are fine, they're only looked at once the game has started;
     * a DeferredHolder can be passed as <code>() -> HOLDER.get()</code>).
     */
    public static Builder forItems(ItemLike... items) {
        return new Builder(List.of(items));
    }

    /** Every registration (the NeoForge entry class hooks their items up). */
    public static List<Spec> specs() {
        return SPECS;
    }

    /** The texture for the current frame if this is an animated layer; any other texture comes back unchanged. */
    public static Identifier texture(Identifier texture) {
        if (ANIMATIONS.isEmpty()) return texture;
        Animated animated = CACHE.computeIfAbsent(texture, ArmorShine::lookUp);
        if (animated == NONE) return texture;
        return animated.frames[animated.animation.frameAt(System.currentTimeMillis())];
    }

    /** The layer colour with the item's shifting tint multiplied in (unchanged for items without one). */
    public static int tint(ItemStack stack, int color) {
        if (stack.isEmpty()) return color;
        Map<Item, ColorCycle> map = tints;
        if (map == null) map = buildTints();
        ColorCycle cycle = map.get(stack.getItem());
        return cycle == null ? color : cycle.apply(color, System.currentTimeMillis());
    }

    private static Animated lookUp(Identifier texture) {
        String path = texture.getPath();
        if (!path.endsWith(".png")) return NONE;
        String stem = path.substring(0, path.length() - 4);
        ShineAnimation animation = ANIMATIONS.get(texture.getNamespace() + ":" + stem.substring(stem.lastIndexOf('/') + 1));
        if (animation == null) return NONE;
        Identifier[] frames = new Identifier[animation.frames() + 1];
        for (int i = 0; i < frames.length; i++) {
            // Without a rest frame, frameAt never returns `frames`; the extra entry just repeats frame 0.
            int file = i < animation.frames() || animation.hasRestFrame() ? i : 0;
            frames[i] = Identifier.fromNamespaceAndPath(texture.getNamespace(), stem + "_" + file + ".png");
        }
        return new Animated(frames, animation);
    }

    private static synchronized Map<Item, ColorCycle> buildTints() {
        if (tints != null) return tints;
        Map<Item, ColorCycle> map = new IdentityHashMap<>();
        for (Spec spec : SPECS) {
            if (spec.tint() == null) continue;
            for (ItemLike item : spec.items()) map.put(item.asItem(), spec.tint());
        }
        tints = map;
        return map;
    }

    public static final class Builder {
        private final List<ItemLike> items;
        private final Map<String, ShineAnimation> animations = new LinkedHashMap<>();
        private ColorCycle tint;

        private Builder(List<ItemLike> items) {
            this.items = items;
        }

        /**
         * Animate the layer texture <code>&lt;namespace&gt;:.../&lt;textureName&gt;.png</code> (in any layer folder).
         * Name it in the equipment JSON as a layer of its own, on top of the armor.
         */
        public Builder animate(String namespace, String textureName, ShineAnimation animation) {
            animations.put(namespace + ":" + textureName, animation);
            return this;
        }

        /** A slowly shifting tint on every layer of these items. */
        public Builder tint(ColorCycle cycle) {
            this.tint = cycle;
            return this;
        }

        public Spec register() {
            Spec spec = new Spec(List.copyOf(items), Map.copyOf(animations), tint);
            SPECS.add(spec);
            ANIMATIONS.putAll(spec.animations());
            CACHE.clear();
            tints = null;
            return spec;
        }
    }
}

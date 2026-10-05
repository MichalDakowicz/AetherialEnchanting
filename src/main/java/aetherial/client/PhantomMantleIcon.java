package aetherial.client;

import aetherial.enchant.AeEnchantments;
import aetherial.enchant.AePhantomMantle;
import aetherial.mixin.ItemStackRenderStateAccessor;
import aetherial.registry.AeDataComponents;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.Level;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.jspecify.annotations.Nullable;

/** Adds vanilla elytra art behind a bonded chestplate's live inventory model. */
public final class PhantomMantleIcon {
    private static final float PIXEL = 1.0F / 16.0F;
    private static final Map<TextureAtlasSprite, Float> CROP_HEIGHTS = new WeakHashMap<>();
    private static final Map<BakedQuad, Optional<BakedQuad>> ALIGNED_QUADS = new WeakHashMap<>();

    private PhantomMantleIcon() {}

    public static boolean hasBondedWings(ItemStack stack) {
        return stack.is(ItemTags.CHEST_ARMOR_ENCHANTABLE) && !stack.is(Items.ELYTRA)
            && stack.has(AeDataComponents.PHANTOM_GLIDER_WEAR)
            && stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY).keySet().stream()
                .anyMatch(enchantment -> enchantment.is(AeEnchantments.PHANTOM_MANTLE));
    }

    public static void appendUnderlay(ItemModelResolver resolver, ItemStackRenderState output, ItemStack chestplate,
                                      ItemDisplayContext context, @Nullable Level level, @Nullable ItemOwner owner,
                                      int seed) {
        if (context != ItemDisplayContext.GUI || !hasBondedWings(chestplate)) return;

        // Keep Minecraft's live model and broken-wing selection rather than baking a replacement chestplate
        // texture. Only the appended wing layers are cropped/shifted; the chestplate still supplies its own
        // resource-pack model, dye and glint. Cached baked quads belong to other Elytra too, so never mutate them.
        ItemStack wings = new ItemStack(Items.ELYTRA);
        wings.setDamageValue(AePhantomMantle.wear(chestplate));
        ItemStackRenderStateAccessor layers = (ItemStackRenderStateAccessor) (Object) output;
        int firstWingLayer = layers.aetherial$getActiveLayerCount();
        resolver.appendItemLayers(output, wings, context, level, owner, seed);
        for (int index = firstWingLayer; index < layers.aetherial$getActiveLayerCount(); index++) {
            ItemStackRenderState.LayerRenderState layer = layers.aetherial$getLayers()[index];
            List<BakedQuad> quads = layer.prepareQuadList();
            if (quads.isEmpty()) continue;
            List<BakedQuad> aligned = quads.stream()
                .map(quad -> ALIGNED_QUADS.computeIfAbsent(quad, PhantomMantleIcon::alignQuad))
                .flatMap(Optional::stream).toList();
            quads.clear();
            quads.addAll(aligned);
            Vector3fc[] extents = aligned.stream().flatMap(quad -> java.util.stream.IntStream.range(0, 4)
                .mapToObj(quad::position)).toArray(Vector3fc[]::new);
            layer.setExtents(() -> extents);
        }
    }

    private static float cropHeight(TextureAtlasSprite sprite) {
        SpriteContents image = sprite.contents();
        for (int row = 0; row < image.height(); row++) {
            for (int column = 0; column < image.width(); column++) {
                for (int frame : image.getUniqueFrames()) {
                    if (!image.isTransparent(frame, column, row)) {
                        // A native pixel is 1/16 of the icon even when a resource pack supplies denser art.
                        return 1.0F - (float) row / image.height() - PIXEL;
                    }
                }
            }
        }
        return 0.0F;
    }

    private static Optional<BakedQuad> alignQuad(BakedQuad quad) {
        // The crop describes builtin/generated's sprite slab, not arbitrary 3D resource-pack models.
        float ceiling = isGeneratedSpriteQuad(quad)
            ? CROP_HEIGHTS.computeIfAbsent(quad.materialInfo().sprite(), PhantomMantleIcon::cropHeight)
            : Float.POSITIVE_INFINITY;
        float minimumY = Math.min(Math.min(quad.position0().y(), quad.position1().y()),
            Math.min(quad.position2().y(), quad.position3().y()));
        if (minimumY >= ceiling) return Optional.empty();

        Vector3fc[] positions = new Vector3fc[4];
        long[] uvs = new long[4];
        for (int vertex = 0; vertex < 4; vertex++) {
            Vector3fc original = quad.position(vertex);
            Vector3f position = new Vector3f(original);
            long uv = quad.packedUV(vertex);
            if (original.y() > ceiling) {
                for (int neighbor : new int[] {(vertex + 1) % 4, (vertex + 3) % 4}) {
                    Vector3fc lower = quad.position(neighbor);
                    if (lower.y() >= ceiling || original.x() != lower.x() || original.z() != lower.z()) continue;
                    float fraction = (original.y() - ceiling) / (original.y() - lower.y());
                    position.lerp(lower, fraction);
                    long lowerUv = quad.packedUV(neighbor);
                    float u = UVPair.unpackU(uv);
                    float v = UVPair.unpackV(uv);
                    uv = UVPair.pack(u + (UVPair.unpackU(lowerUv) - u) * fraction,
                        v + (UVPair.unpackV(lowerUv) - v) * fraction);
                    break;
                }
            }
            positions[vertex] = position.add(0.0F, -PIXEL, 0.0F);
            uvs[vertex] = uv;
        }
        return Optional.of(new BakedQuad(positions[0], positions[1], positions[2], positions[3],
            uvs[0], uvs[1], uvs[2], uvs[3], quad.direction(), quad.materialInfo(),
            quad.bakedNormals(), quad.bakedColors()));
    }

    private static boolean isGeneratedSpriteQuad(BakedQuad quad) {
        for (int vertex = 0; vertex < 4; vertex++) {
            Vector3fc position = quad.position(vertex);
            if (position.x() < 0.0F || position.x() > 1.0F || position.y() < 0.0F || position.y() > 1.0F
                || (position.z() != 7.5F / 16.0F && position.z() != 8.5F / 16.0F)) return false;
            Vector3fc next = quad.position((vertex + 1) % 4);
            int changedAxes = (position.x() != next.x() ? 1 : 0) + (position.y() != next.y() ? 1 : 0)
                + (position.z() != next.z() ? 1 : 0);
            if (changedAxes > 1) return false;
        }
        return true;
    }
}

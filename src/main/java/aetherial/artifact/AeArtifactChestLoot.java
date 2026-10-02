package aetherial.artifact;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.common.loot.LootModifier;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import aetherial.enchant.AeEnchantments;
import aetherial.enchant.AePhantomMantle;
import aetherial.rune.AeRunes;

/** Rolls during loot generation, so a chest's saved inventory cannot be rerolled by reopening it. */
public final class AeArtifactChestLoot extends LootModifier {
    public static final DeferredRegister<MapCodec<? extends IGlobalLootModifier>> SERIALIZERS =
        DeferredRegister.create(NeoForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, "aetherial");
    public static final DeferredHolder<MapCodec<? extends IGlobalLootModifier>, MapCodec<AeArtifactChestLoot>> CODEC =
        SERIALIZERS.register("artifact_chests", () -> RecordCodecBuilder.mapCodec(
            instance -> codecStart(instance).apply(instance, AeArtifactChestLoot::new)));

    private AeArtifactChestLoot(LootItemCondition[] conditions, int priority) {
        super(conditions, priority);
    }

    @Override
    public MapCodec<? extends IGlobalLootModifier> codec() {
        return CODEC.get();
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext context) {
        Identifier id = context.getQueriedLootTableId();
        if (!id.getNamespace().equals("minecraft")) return loot;
        for (String reward : ArtifactChestRules.roll(id.getPath(), context.getRandom()::nextDouble)) {
            if (reward.startsWith("rune:")) {
                String power = reward.substring("rune:".length());
                ResourceKey<Enchantment> key = switch (power) {
                    case "renewal" -> AeEnchantments.RENEWAL;
                    case "soulbound" -> AeEnchantments.SOULBOUND;
                    case "stasis" -> AeEnchantments.STASIS;
                    case "phantom_mantle" -> AeEnchantments.PHANTOM_MANTLE;
                    case "aim_assist" -> AeEnchantments.AIM_ASSIST;
                    default -> throw new IllegalStateException("unknown found rune " + power);
                };
                addRune(loot, context, key, power.equals("phantom_mantle"));
            } else {
                loot.add(new ItemStack(AeArtifacts.item(reward)));
            }
        }
        return loot;
    }

    private static void addRune(ObjectArrayList<ItemStack> loot, LootContext context,
                                ResourceKey<Enchantment> enchantment, boolean bondedWing) {
        ItemStack rune = AeRunes.create(context.getLevel().registryAccess()
            .lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(enchantment), 1);
        if (bondedWing) AePhantomMantle.bind(rune, 0);
        loot.add(rune);
    }
}

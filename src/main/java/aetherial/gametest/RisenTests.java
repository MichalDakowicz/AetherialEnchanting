package aetherial.gametest;

import java.util.function.DoubleSupplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import aetherial.enchant.AeCurseDice;
import aetherial.enchant.AeEnchantments;
import aetherial.registry.AeAttachments;

public final class RisenTests {
    private RisenTests() {}

    public static void register(RegisterGameTestsEvent event) {
        AeGameTest.register(event, "risen_maps_counterparts_and_returns_once_after_reload", RisenTests::mappings);
        AeGameTest.register(event, "risen_arrow_uses_fired_weapon_and_misses_do_nothing", RisenTests::arrows);
    }

    private static ItemStack cursed(GameTestHelper helper, boolean bow) {
        ItemStack stack = new ItemStack(bow ? Items.BOW : Items.DIAMOND_SWORD);
        stack.enchant(helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
            .getOrThrow(AeEnchantments.RISEN), 1);
        return stack;
    }

    private static void mappings(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, cursed(helper, false));
        EntityType<?>[] originals = {EntityTypes.VILLAGER, EntityTypes.PIGLIN, EntityTypes.HORSE,
            EntityTypes.ZOMBIE, EntityTypes.HUSK, EntityTypes.DROWNED, EntityTypes.ZOMBIFIED_PIGLIN,
            EntityTypes.ZOMBIE_VILLAGER};
        EntityType<?>[] targets = {EntityTypes.ZOMBIE_VILLAGER, EntityTypes.ZOMBIFIED_PIGLIN, EntityTypes.ZOMBIE_HORSE,
            EntityTypes.ZOMBIE, EntityTypes.HUSK, EntityTypes.DROWNED, EntityTypes.ZOMBIFIED_PIGLIN,
            EntityTypes.ZOMBIE_VILLAGER};
        DoubleSupplier before = AeCurseDice.hold(() -> 0.0);
        try {
            for (int i = 0; i < originals.length; i++) {
                Mob original = (Mob) helper.spawn(originals[i], new BlockPos(0, 2, 0));
                original.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.DIAMOND_AXE));
                original.hurtServer(helper.getLevel(), helper.getLevel().damageSources().playerAttack(player), 1000.0F);
                var replacements = helper.getLevel().getEntitiesOfClass(Mob.class,
                    original.getBoundingBox().inflate(1)).stream()
                    .filter(mob -> mob != original && mob.isAlive() && mob.getData(AeAttachments.RISEN_RETURNED)).toList();
                check(helper, replacements.size() == 1 && replacements.getFirst().getType() == targets[i],
                    "Wrong replacement for " + originals[i]);
                Mob risen = replacements.getFirst();
                check(helper, risen.getMainHandItem().isEmpty(), "Risen copied equipment");
                TagValueOutput saved = TagValueOutput.createWithContext(ProblemReporter.DISCARDING,
                    helper.getLevel().registryAccess());
                risen.saveWithoutId(saved);
                risen.load(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), saved.buildResult()));
                check(helper, risen.getData(AeAttachments.RISEN_RETURNED), "Return marker vanished on reload");
                risen.invulnerableTime = 0;
                risen.hurtServer(helper.getLevel(), helper.getLevel().damageSources().playerAttack(player), 1000.0F);
                check(helper, helper.getLevel().getEntitiesOfClass(Mob.class, original.getBoundingBox().inflate(1))
                    .stream().noneMatch(mob -> mob.isAlive() && mob.getData(AeAttachments.RISEN_RETURNED)),
                    "Mob returned twice");
                original.discard();
                risen.discard();
            }
            Mob cow = helper.spawn(EntityTypes.COW, new BlockPos(0, 2, 0));
            cow.hurtServer(helper.getLevel(), helper.getLevel().damageSources().playerAttack(player), 1000.0F);
            check(helper, helper.getLevel().getEntitiesOfClass(Mob.class, cow.getBoundingBox().inflate(1))
                .stream().noneMatch(Mob::isAlive), "Unsupported mob returned");
            var zombie = helper.spawn(EntityTypes.ZOMBIE, new BlockPos(0, 2, 0));
            zombie.setData(AeAttachments.RISEN_RETURNED, true);
            var drowned = zombie.convertTo(EntityTypes.DROWNED,
                net.minecraft.world.entity.ConversionParams.single(zombie, false, false), mob -> {});
            check(helper, drowned != null && drowned.getData(AeAttachments.RISEN_RETURNED),
                "Conversion erased the once-per-mob return limit");
        } finally {
            AeCurseDice.hold(before);
        }
        helper.succeed();
    }

    private static void arrows(GameTestHelper helper) {
        Player shooter = helper.makeMockPlayer(GameType.SURVIVAL);
        Arrow cursedArrow = new Arrow(helper.getLevel(), shooter, new ItemStack(Items.ARROW), cursed(helper, true));
        shooter.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        Mob victim = helper.spawn(EntityTypes.ZOMBIE, new BlockPos(0, 2, 0));
        DoubleSupplier before = AeCurseDice.hold(() -> 0.0);
        try {
            victim.hurtServer(helper.getLevel(), helper.getLevel().damageSources().arrow(cursedArrow, shooter), 1000.0F);
            var returned = helper.getLevel().getEntitiesOfClass(Mob.class, victim.getBoundingBox().inflate(1)).stream()
                .filter(mob -> mob.isAlive() && mob.getData(AeAttachments.RISEN_RETURNED)).toList();
            check(helper, returned.size() == 1, "Swapping fired bow removed arrow curse");
            returned.forEach(Mob::discard);
            victim.discard();
            shooter.setItemInHand(InteractionHand.MAIN_HAND, cursed(helper, false));
            AeCurseDice.hold(() -> 0.1);
            Mob missed = helper.spawn(EntityTypes.ZOMBIE, new BlockPos(0, 2, 0));
            missed.hurtServer(helper.getLevel(), helper.getLevel().damageSources().playerAttack(shooter), 1000.0F);
            check(helper, helper.getLevel().getEntitiesOfClass(Mob.class, missed.getBoundingBox().inflate(1))
                .stream().noneMatch(Mob::isAlive), "Missed curse returned a mob");
        } finally {
            AeCurseDice.hold(before);
        }
        helper.succeed();
    }

    private static void check(GameTestHelper helper, boolean condition, String message) {
        if (!condition) helper.fail(Component.literal(message));
    }
}

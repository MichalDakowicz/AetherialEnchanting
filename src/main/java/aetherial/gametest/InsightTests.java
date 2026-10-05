package aetherial.gametest;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

import aetherial.enchant.AeEnchantments;
import aetherial.enchant.AeBacklash;
import aetherial.enchant.AeEnchantmentProfile;
import aetherial.AeConfig;
import aetherial.essence.EssenceGain;
import aetherial.essence.EssenceOrb;
import aetherial.registry.AeEntities;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.Blaze;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.event.entity.living.LivingExperienceDropEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

public final class InsightTests {
    private static final BlockPos VICTIM = new BlockPos(0, 1, 0);

    private InsightTests() {}

    public static void register(RegisterGameTestsEvent event) {
        AeGameTest.register(event, "insight_is_three_level_altar_book_for_sword_and_axe", InsightTests::definition);
        AeGameTest.register(event, "insight_direct_charged_kill_pays_xp_and_essence_once", InsightTests::chargedKill);
        AeGameTest.register(event, "insight_charged_axe_kill_pays_level_one_bonus", InsightTests::chargedAxe);
        AeGameTest.register(event, "insight_nonfatal_hit_and_weak_kill_pay_no_bonus", InsightTests::weakKill);
        AeGameTest.register(event, "insight_uses_striking_weapon_after_inventory_swap", InsightTests::weaponSwap);
        AeGameTest.register(event, "insight_nested_damage_cannot_claim_primary_melee_bonus", InsightTests::nestedDamage);
        AeGameTest.register(event, "insight_cannot_create_xp_from_a_zero_xp_mob", InsightTests::zeroXpMob);
    }

    private static void definition(GameTestHelper helper) {
        var enchantment = helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
            .getOrThrow(AeEnchantments.INSIGHT);
        if (enchantment.value().getMaxLevel() != 3 || enchantment.is(EnchantmentTags.IN_ENCHANTING_TABLE)
                || AeEnchantmentProfile.isAetherial(enchantment) || AeEnchantmentProfile.isRune(enchantment)
                || AeBacklash.canBacklash(helper.getLevel().registryAccess(), enchantment, 3)
                || enchantment.is(EnchantmentTags.ON_RANDOM_LOOT)
                || !enchantment.value().isSupportedItem(new ItemStack(Items.IRON_SWORD))
                || !enchantment.value().isSupportedItem(new ItemStack(Items.IRON_AXE))
                || enchantment.value().isSupportedItem(new ItemStack(Items.IRON_PICKAXE))) {
            helper.fail("Insight definition lost sword/axe I–III altar-only access");
        }
        helper.succeed();
    }

    private static void chargedKill(GameTestHelper helper) {
        TestAttacker player = attacker(helper, Items.DIAMOND_SWORD, 3, 100);
        try {
            Blaze blaze = blaze(helper, 1.0F);
            XpProbe payout = capture(blaze);
            try {
                player.attack(blaze);
            } finally {
                NeoForge.EVENT_BUS.unregister(payout.observer());
            }
            LivingExperienceDropEvent event = payout.event().get();
            if (event == null || !blaze.isDeadOrDying()) helper.fail("Charged melee did not kill or drop XP");
            int original = event.getOriginalExperience();
            int paid = event.getDroppedExperience();
            int minimumBonus = (int) Math.floor(original * AeConfig.insightBonus(3));
            if (original <= 0 || paid < original + minimumBonus || paid > original + minimumBonus + 1) {
                helper.fail("Insight III paid " + paid + " XP from " + original);
            }
            if (experienceNear(helper) != paid) helper.fail("XP orbs disagree with the modified drop event");
            int essence = essenceNear(helper);
            int minimumEssence = (int) Math.floor(paid * EssenceGain.PER_EXPERIENCE);
            if (essence < minimumEssence || essence > minimumEssence + 1) {
                helper.fail("Essence " + essence + " does not match the one conversion of " + paid + " XP");
            }
            helper.succeed();
        } finally {
            remove(helper, player);
        }
    }

    private static void weakKill(GameTestHelper helper) {
        TestAttacker player = attacker(helper, Items.DIAMOND_AXE, 3, 100);
        try {
            Blaze blaze = blaze(helper, 20.0F);
            XpProbe payout = capture(blaze);
            try {
                player.attack(blaze);
                if (blaze.isDeadOrDying() || payout.event().get() != null) {
                    helper.fail("Nonfatal Insight hit already paid XP");
                }
                blaze.invulnerableTime = 0;
                blaze.setHealth(0.05F);
                player.charge(0);
                player.attack(blaze);
            } finally {
                NeoForge.EVENT_BUS.unregister(payout.observer());
            }
            LivingExperienceDropEvent event = payout.event().get();
            if (event == null || !blaze.isDeadOrDying()) helper.fail("Weak follow-up did not kill");
            if (event.getDroppedExperience() != event.getOriginalExperience()) {
                helper.fail("Low-charge axe kill gained Insight XP");
            }
            helper.succeed();
        } finally {
            remove(helper, player);
        }
    }

    private static void chargedAxe(GameTestHelper helper) {
        TestAttacker player = attacker(helper, Items.DIAMOND_AXE, 1, 100);
        try {
            Blaze blaze = blaze(helper, 1.0F);
            XpProbe payout = capture(blaze);
            try {
                player.attack(blaze);
            } finally {
                NeoForge.EVENT_BUS.unregister(payout.observer());
            }
            LivingExperienceDropEvent event = payout.event().get();
            if (event == null || !blaze.isDeadOrDying()) helper.fail("Charged axe did not kill");
            int base = event.getOriginalExperience();
            int extra = event.getDroppedExperience() - base;
            int whole = (int) Math.floor(base * AeConfig.insightBonus(1));
            if (base <= 0 || extra < whole || extra > whole + 1) {
                helper.fail("Insight I axe paid " + extra + " extra XP from " + base);
            }
            helper.succeed();
        } finally {
            remove(helper, player);
        }
    }

    private static void weaponSwap(GameTestHelper helper) {
        TestAttacker player = attacker(helper, Items.DIAMOND_SWORD, 3, 100);
        try {
            Blaze blaze = blaze(helper, 1.0F);
            XpProbe payout = capture(blaze);
            Consumer<LivingIncomingDamageEvent> swap = event -> {
                if (event.getEntity() == blaze) player.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.STICK));
            };
            NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, swap);
            try {
                player.attack(blaze);
            } finally {
                NeoForge.EVENT_BUS.unregister(swap);
                NeoForge.EVENT_BUS.unregister(payout.observer());
            }
            LivingExperienceDropEvent event = payout.event().get();
            if (event == null || event.getDroppedExperience() <= event.getOriginalExperience()) {
                helper.fail("Weapon swap erased the striking sword's Insight");
            }
            helper.succeed();
        } finally {
            remove(helper, player);
        }
    }

    private static void nestedDamage(GameTestHelper helper) {
        TestAttacker player = attacker(helper, Items.DIAMOND_SWORD, 3, 100);
        try {
            Blaze blaze = blaze(helper, 1.0F);
            XpProbe payout = capture(blaze);
            AtomicBoolean nested = new AtomicBoolean();
            Consumer<LivingIncomingDamageEvent> secondary = event -> {
                if (event.getEntity() == blaze && nested.compareAndSet(false, true)) {
                    // A second player-attack source is still attributed to the player, but it is not the
                    // primary damage source passed by Player.attack to hurtOrSimulate.
                    blaze.hurtServer(helper.getLevel(), helper.getLevel().damageSources().playerAttack(player), 20.0F);
                }
            };
            NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, secondary);
            try {
                player.attack(blaze);
            } finally {
                NeoForge.EVENT_BUS.unregister(secondary);
                NeoForge.EVENT_BUS.unregister(payout.observer());
            }
            LivingExperienceDropEvent event = payout.event().get();
            if (!nested.get() || event == null || !blaze.isDeadOrDying()) {
                helper.fail("Nested damage fixture did not kill the mob");
            }
            if (event.getDroppedExperience() != event.getOriginalExperience()) {
                helper.fail("Nested damage claimed the primary Insight bonus");
            }
            helper.succeed();
        } finally {
            remove(helper, player);
        }
    }

    private static void zeroXpMob(GameTestHelper helper) {
        TestAttacker player = attacker(helper, Items.DIAMOND_SWORD, 3, 100);
        try {
            var baby = helper.spawn(EntityTypes.COW, VICTIM);
            baby.setBaby(true);
            baby.setHealth(1.0F);
            AtomicBoolean eventSeen = new AtomicBoolean();
            Consumer<LivingExperienceDropEvent> observer = event -> {
                if (event.getEntity() == baby) eventSeen.set(true);
            };
            NeoForge.EVENT_BUS.addListener(observer);
            try {
                player.attack(baby);
            } finally {
                NeoForge.EVENT_BUS.unregister(observer);
            }
            if (!baby.isDeadOrDying() || eventSeen.get() || experienceNear(helper) != 0 || essenceNear(helper) != 0) {
                helper.fail("Zero-XP baby mob produced Insight XP or essence");
            }
            helper.succeed();
        } finally {
            remove(helper, player);
        }
    }

    private record XpProbe(AtomicReference<LivingExperienceDropEvent> event,
                           Consumer<LivingExperienceDropEvent> observer) {}

    private static XpProbe capture(Blaze blaze) {
        AtomicReference<LivingExperienceDropEvent> result = new AtomicReference<>();
        // This observer runs after Insight's HIGHEST listener and the ordinary essence listener.
        Consumer<LivingExperienceDropEvent> observer = event -> {
            if (event.getEntity() == blaze) result.set(event);
        };
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, observer);
        return new XpProbe(result, observer);
    }

    private static Blaze blaze(GameTestHelper helper, float health) {
        Blaze blaze = helper.spawn(EntityTypes.BLAZE, VICTIM);
        blaze.setHealth(health);
        return blaze;
    }

    private static TestAttacker attacker(GameTestHelper helper, Item weapon, int insight, int charge) {
        TestAttacker player = new TestAttacker(helper.getLevel());
        BlockPos pos = helper.absolutePos(VICTIM);
        player.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        ItemStack stack = new ItemStack(weapon);
        if (insight > 0) {
            stack.enchant(helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
                .getOrThrow(AeEnchantments.INSIGHT), insight);
        }
        player.setItemSlot(EquipmentSlot.MAINHAND, stack);
        player.charge(charge);
        // This headless attacker has no network connection. Combat and XP attribution only need its
        // ServerPlayer identity; adding it to chunk tracking would attempt to send client packets.
        return player;
    }

    private static void remove(GameTestHelper helper, TestAttacker player) {
        player.discard();
    }

    private static int experienceNear(GameTestHelper helper) {
        AABB box = new AABB(helper.absolutePos(VICTIM)).inflate(2.0);
        return helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.ExperienceOrb.class, box).stream()
            .mapToInt(net.minecraft.world.entity.ExperienceOrb::getValue).sum();
    }

    private static int essenceNear(GameTestHelper helper) {
        return helper.getEntities(AeEntities.ESSENCE_ORB.get(), VICTIM, 2.0).stream()
            .mapToInt(EssenceOrb::value).sum();
    }

    private static final class TestAttacker extends ServerPlayer {
        private TestAttacker(ServerLevel level) {
            super(level.getServer(), level, new GameProfile(UUID.randomUUID(), "insight-test"),
                ClientInformation.createDefault());
        }

        @Override
        public GameType gameMode() {
            return GameType.SURVIVAL;
        }

        @Override
        public boolean isClientAuthoritative() {
            return false;
        }

        private void charge(int ticks) {
            this.attackStrengthTicker = ticks;
        }
    }
}

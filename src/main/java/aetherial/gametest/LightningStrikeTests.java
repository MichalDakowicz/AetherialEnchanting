package aetherial.gametest;

import java.util.List;
import java.util.UUID;

import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.saveddata.WeatherData;
import net.minecraft.world.level.storage.ServerLevelData;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

import aetherial.enchant.AeEnchantments;
import aetherial.enchant.AeFrostbite;
import aetherial.enchant.AePilferHandler;
import aetherial.enchant.AeBacklash;
import aetherial.enchant.AeEnchantmentProfile;
import net.minecraft.tags.EnchantmentTags;

/** In-world regression cases for the actual damage event and vanilla bolt spawn. */
public final class LightningStrikeTests {
    private LightningStrikeTests() {}

    public static void register(RegisterGameTestsEvent event) {
        AeGameTest.register(event, "lightning_strike_definition", LightningStrikeTests::definition);
        AeGameTest.register(event, "lightning_strike_protects_only_own_caster", LightningStrikeTests::casterSafety);
        AeGameTest.register(event, "lightning_strike_creates_vanilla_bolt_with_player_cause",
            LightningStrikeTests::realBolt);
        AeGameTest.register(event, "lightning_strike_rejects_player_attack_damage_outside_primary_melee",
            LightningStrikeTests::rejectsAttributedDamage);
        AeGameTest.register(event, "lightning_strike_requires_thunder_and_open_sky",
            LightningStrikeTests::weatherAndSky);
        AeGameTest.register(event, "lightning_strike_cooldown_survives_weapon_swap",
            LightningStrikeTests::sharedCooldown);
        AeGameTest.register(event, "lightning_strike_ignores_sweep_arcing_and_frostbite_damage",
            LightningStrikeTests::secondaryDamage);
    }

    private static void casterSafety(GameTestHelper helper) {
        withWeather(helper, true, true, () -> {
            // Plain mock Player exercises native incoming damage without ServerPlayer's absent connection.
            var player = helper.makeMockPlayer(GameType.SURVIVAL);
            ItemStack sword = enchanted(helper, Items.DIAMOND_SWORD, false);
            player.setItemInHand(InteractionHand.MAIN_HAND, sword);
            Zombie target = victim(helper);
            var source = helper.getLevel().damageSources().playerAttack(player);
            check(helper, aetherial.enchant.AeInsight.duringPrimaryHit(player, target, source, sword,
                () -> target.hurtServer(helper.getLevel(), source, 3.0F)), "Caster safety fixture failed primary hit");
            LightningBolt own = bolts(helper).getFirst();
            player.setRemainingFireTicks(-1);
            float before = player.getHealth();
            player.thunderHit(helper.getLevel(), own);
            check(helper, Math.abs(before - player.getHealth() - own.getDamage() * 0.25F) < 0.001,
                "Own bolt did not reduce caster damage by 75 percent");
            check(helper, player.getRemainingFireTicks() == -1, "Own bolt ignited caster");
            var other = helper.makeMockPlayer(GameType.SURVIVAL);
            other.setRemainingFireTicks(-1);
            before = other.getHealth();
            other.thunderHit(helper.getLevel(), own);
            check(helper, before - other.getHealth() == own.getDamage() && other.getRemainingFireTicks() > 0,
                "Own bolt protected another player");
            var natural = EntityTypes.LIGHTNING_BOLT.create(helper.getLevel(),
                net.minecraft.world.entity.EntitySpawnReason.TRIGGERED);
            var attributedPlayer = new TestAttacker(helper.getLevel());
            attributedPlayer.setUUID(player.getUUID());
            natural.setCause(attributedPlayer); // Attribution alone must not grant Channeling protection.
            player.invulnerableTime = 0;
            player.setRemainingFireTicks(-1);
            before = player.getHealth();
            player.thunderHit(helper.getLevel(), natural);
            check(helper, before - player.getHealth() == natural.getDamage() && player.getRemainingFireTicks() > 0,
                "Unmarked lightning was protected");
            BlockPos cell = helper.absolutePos(new BlockPos(2, 1, 2));
            helper.getLevel().setBlockAndUpdate(cell.below(), Blocks.STONE.defaultBlockState());
            helper.getLevel().setBlockAndUpdate(cell, Blocks.AIR.defaultBlockState());
            player.setPos(cell.getX() + 0.5, cell.getY(), cell.getZ() + 0.5);
            var rules = helper.getLevel().getGameRules();
            int previousRadius = rules.get(net.minecraft.world.level.gamerules.GameRules.FIRE_SPREAD_RADIUS_AROUND_PLAYER);
            rules.set(net.minecraft.world.level.gamerules.GameRules.FIRE_SPREAD_RADIUS_AROUND_PLAYER, -1,
                helper.getLevel().getServer());
            try {
                own.snapTo(player.position());
                ((aetherial.mixin.LightningBoltCasterFireInvoker) own).aetherial$spawnFire(0);
                check(helper, helper.getLevel().getBlockState(cell).isAir(), "Own bolt placed fire inside caster");
                natural.snapTo(player.position());
                ((aetherial.mixin.LightningBoltCasterFireInvoker) natural).aetherial$spawnFire(0);
                check(helper, helper.getLevel().getBlockState(cell).is(Blocks.FIRE),
                    "Ordinary lightning lost native fire placement");
            } finally {
                rules.set(net.minecraft.world.level.gamerules.GameRules.FIRE_SPREAD_RADIUS_AROUND_PLAYER,
                    previousRadius, helper.getLevel().getServer());
            }
        });
        helper.succeed();
    }

    private static void definition(GameTestHelper helper) {
        var access = helper.getLevel().registryAccess();
        var enchantment = access.lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(AeEnchantments.LIGHTNING_STRIKE);
        check(helper, enchantment.value().getMaxLevel() == 1 && AeEnchantmentProfile.isAetherial(enchantment)
            && !AeEnchantmentProfile.isRune(enchantment) && !AeBacklash.canBacklash(access, enchantment, 1),
            "Lightning Strike category, level or backlash changed");
        check(helper, !enchantment.is(EnchantmentTags.IN_ENCHANTING_TABLE)
            && !enchantment.is(EnchantmentTags.ON_RANDOM_LOOT), "Lightning Strike lost altar-only acquisition");
        check(helper, enchantment.value().isSupportedItem(new ItemStack(Items.DIAMOND_SWORD))
            && enchantment.value().isSupportedItem(new ItemStack(Items.DIAMOND_AXE))
            && !enchantment.value().isSupportedItem(new ItemStack(Items.BOW)), "Lightning Strike tool support changed");
        helper.succeed();
    }

    private static void realBolt(GameTestHelper helper) {
        withWeather(helper, true, true, () -> {
            TestAttacker player = wielder(helper, Items.DIAMOND_SWORD, false);
            Zombie victim = victim(helper);
            victim.setInvulnerable(true);
            check(helper, !hit(victim, player), "invulnerable target unexpectedly took damage");
            check(helper, bolts(helper).isEmpty(), "failed hit summoned lightning");
            victim.setInvulnerable(false);
            check(helper, hit(victim, player), "primary melee hit did not land");
            List<LightningBolt> bolts = bolts(helper);
            check(helper, bolts.size() == 1, "successful hit did not summon exactly one vanilla bolt");
            check(helper, bolts.getFirst().getCause() == player, "vanilla bolt lost player cause");
            check(helper, bolts.getFirst().position().distanceTo(victim.position()) < 0.01,
                "vanilla bolt was not placed on the struck target");
        });
        helper.succeed();
    }

    private static void rejectsAttributedDamage(GameTestHelper helper) {
        withWeather(helper, true, true, () -> {
            TestAttacker player = wielder(helper, Items.DIAMOND_SWORD, false);
            Zombie victim = victim(helper);
            check(helper, victim.hurtServer(helper.getLevel(),
                helper.getLevel().damageSources().playerAttack(player), 3.0F),
                "attributed damage fixture did not land");
            check(helper, bolts(helper).isEmpty(),
                "player-attributed damage outside Player.attack summoned lightning");
        });
        helper.succeed();
    }

    private static void weatherAndSky(GameTestHelper helper) {
        withWeather(helper, false, false, () -> {
            TestAttacker player = wielder(helper, Items.DIAMOND_SWORD, false);
            check(helper, hit(victim(helper), player), "dry hit did not land");
            check(helper, bolts(helper).isEmpty(), "lightning struck outside a thunderstorm");
        });
        withWeather(helper, true, false, () -> {
            TestAttacker player = wielder(helper, Items.DIAMOND_AXE, false);
            check(helper, hit(victim(helper), player), "dry-thunder hit did not land");
            check(helper, bolts(helper).isEmpty(), "lightning struck while rain level was dry");
        });
        helper.setBlock(new BlockPos(0, 3, 0), Blocks.STONE);
        helper.startSequence().thenWaitUntil(() -> {
            if (helper.getLevel().canSeeSky(helper.absolutePos(new BlockPos(0, 1, 0)))) {
                helper.fail("Roof skylight update is still pending");
            }
        }).thenExecute(() -> withWeather(helper, true, true, () -> {
            TestAttacker player = wielder(helper, Items.DIAMOND_SWORD, false);
            Zombie sheltered = victim(helper);
            check(helper, !helper.getLevel().canSeeSky(sheltered.blockPosition()), "roof did not block sky");
            check(helper, hit(sheltered, player), "sheltered hit did not land");
            check(helper, bolts(helper).isEmpty(), "lightning struck through a roof");
        })).thenSucceed();
    }

    private static void sharedCooldown(GameTestHelper helper) {
        withWeather(helper, true, true, () -> {
            ServerLevel level = helper.getLevel();
            ServerLevelData time = (ServerLevelData) level.getLevelData();
            long original = level.getGameTime();
            try {
                time.setGameTime(1000);
                TestAttacker player = wielder(helper, Items.DIAMOND_SWORD, false);
                check(helper, hit(victim(helper), player), "first hit did not land");
                check(helper, bolts(helper).size() == 1, "first hit did not strike");

                time.setGameTime(1099);
                player.setItemInHand(InteractionHand.MAIN_HAND, enchanted(helper, Items.DIAMOND_AXE, false));
                check(helper, hit(victim(helper), player), "axe hit did not land");
                check(helper, bolts(helper).size() == 1, "switching to an axe bypassed the shared cooldown");

                time.setGameTime(1100);
                player.setItemInHand(InteractionHand.MAIN_HAND, enchanted(helper, Items.NETHERITE_SWORD, false));
                check(helper, hit(victim(helper), player), "boundary hit did not land");
                check(helper, bolts(helper).size() == 2, "five-second boundary did not allow the next bolt");
            } finally {
                time.setGameTime(original);
            }
        });
        helper.succeed();
    }

    private static void secondaryDamage(GameTestHelper helper) {
        helper.setBlock(new BlockPos(0, 3, 0), Blocks.STONE);
        helper.startSequence().thenWaitUntil(() -> {
            if (helper.getLevel().canSeeSky(helper.absolutePos(new BlockPos(0, 1, 0)))) {
                helper.fail("Roof skylight update is still pending");
            }
        }).thenExecute(() -> withWeather(helper, true, true, () -> {
            ServerLevel level = helper.getLevel();
            TestAttacker player = wielder(helper, Items.DIAMOND_SWORD, false);
            Zombie swept = helper.spawn(EntityTypes.ZOMBIE, new BlockPos(2, 1, 0));
            check(helper, level.canSeeSky(swept.blockPosition()), "sweep fixture lacks open sky");
            // The scoped sweep marker must still veto damage while a real primary-hit frame is present.
            check(helper, AePilferHandler.duringSweep(() -> hit(swept, player)), "sweep hit did not land");
            check(helper, bolts(helper).isEmpty(), "sweep damage summoned lightning");
            swept.discard();

            // A sheltered primary hit cannot strike. Its Arcing neighbour is above the roof and can see
            // the sky, so a missing own-damage guard would create a bolt despite the primary being blocked.
            player.setItemInHand(InteractionHand.MAIN_HAND, enchanted(helper, Items.DIAMOND_SWORD, true));
            Zombie primary = victim(helper);
            Zombie aboveRoof = helper.spawn(EntityTypes.ZOMBIE, new BlockPos(0, 4, 0));
            check(helper, !level.canSeeSky(primary.blockPosition()) && level.canSeeSky(aboveRoof.blockPosition()),
                "roof geometry did not separate primary and arc sky access");
            float before = aboveRoof.getHealth();
            check(helper, hit(primary, player), "primary hit did not land");
            check(helper, aboveRoof.getHealth() < before, "Arcing did not reach the exposed neighbour");
            check(helper, bolts(helper).isEmpty(), "Arcing secondary damage summoned lightning");

            primary.discard();
            aboveRoof.discard();
            double oldRoll = AeFrostbite.forceFreezeRollForTests(0.0);
            try {
                ItemStack freezing = enchanted(helper, Items.DIAMOND_SWORD, false);
                freezing.enchant(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
                    .getOrThrow(AeEnchantments.FROSTBITE), 3);
                player.setItemInHand(InteractionHand.MAIN_HAND, freezing);
                Zombie frozen = victim(helper);
                Zombie shardTarget = helper.spawn(EntityTypes.ZOMBIE, new BlockPos(2, 1, 0));
                shardTarget.setNoAi(true);
                helper.setBlock(new BlockPos(1, 1, 0), Blocks.AIR);
                helper.setBlock(new BlockPos(1, 2, 0), Blocks.AIR);
                check(helper, hit(frozen, player) && AeFrostbite.isFrozen(frozen),
                    "Frostbite did not prepare a shatter");
                float shardBefore = shardTarget.getHealth();
                check(helper, hit(frozen, player), "shatter hit did not land");
                check(helper, shardTarget.getHealth() == shardBefore, "Frostbite retained instant radius damage");
                var shards = level.getEntitiesOfClass(aetherial.enchant.FrostShard.class,
                    frozen.getBoundingBox().inflate(4.0));
                check(helper, shards.size() == 8, "Frostbite did not release physical shards");
                var shard = shards.getFirst();
                shards.stream().skip(1).forEach(aetherial.enchant.FrostShard::discard);
                // The burst angles are deliberately random. Aim one real emitted shard at an exposed mob
                // to verify its collision damage cannot synthesize a primary melee lightning activation.
                shard.setDeltaMovement(shardTarget.position().add(0.0, shardTarget.getBbHeight() * 0.55, 0.0)
                    .subtract(shard.position()).normalize().scale(0.6));
                for (int i = 0; i < 8 && shard.isAlive(); i++) shard.tick();
                check(helper, shardTarget.getHealth() < shardBefore, "physical Frostbite shard missed exposed target"
                    + " at " + shardTarget.position() + " shard=" + shard.position() + " alive=" + shard.isAlive()
                    + " velocity=" + shard.getDeltaMovement() + " health=" + shardTarget.getHealth());
                check(helper, bolts(helper).isEmpty(), "Frostbite shard damage summoned lightning");
            } finally {
                AeFrostbite.forceFreezeRollForTests(oldRoll);
            }
        })).thenSucceed();
    }

    private static TestAttacker wielder(GameTestHelper helper, Item item, boolean arcing) {
        TestAttacker player = new TestAttacker(helper.getLevel());
        BlockPos pos = helper.absolutePos(new BlockPos(0, 1, 0));
        player.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        player.setItemInHand(InteractionHand.MAIN_HAND, enchanted(helper, item, arcing));
        return player;
    }

    private static ItemStack enchanted(GameTestHelper helper, Item item, boolean arcing) {
        ItemStack stack = new ItemStack(item);
        var enchantments = helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        stack.enchant(enchantments.getOrThrow(AeEnchantments.LIGHTNING_STRIKE), 1);
        if (arcing) {
            stack.enchant(enchantments.getOrThrow(AeEnchantments.ARCING), 1);
        }
        return stack;
    }

    private static Zombie victim(GameTestHelper helper) {
        return helper.spawn(EntityTypes.ZOMBIE, new BlockPos(0, 1, 0));
    }

    private static boolean hit(Zombie victim, TestAttacker player) {
        victim.invulnerableTime = 0;
        float before = victim.getHealth();
        player.charge(100);
        player.attack(victim);
        return victim.getHealth() < before;
    }

    private static List<LightningBolt> bolts(GameTestHelper helper) {
        return helper.getLevel().getEntitiesOfClass(LightningBolt.class,
            new AABB(helper.absolutePos(new BlockPos(0, 1, 0))).inflate(3.0));
    }

    private static void withWeather(GameTestHelper helper, boolean thunder, boolean rain, Runnable test) {
        ServerLevel level = helper.getLevel();
        WeatherData weather = level.getWeatherData();
        boolean oldThunder = weather.isThundering();
        boolean oldRain = weather.isRaining();
        float oldThunderLevel = level.getThunderLevel(1.0F);
        float oldRainLevel = level.getRainLevel(1.0F);
        try {
            weather.setThundering(thunder);
            weather.setRaining(rain);
            level.setThunderLevel(thunder ? 1.0F : 0.0F);
            level.setRainLevel(rain ? 1.0F : 0.0F);
            test.run();
        } finally {
            // The headless player has no network connection. The bolt's later advancement trigger is
            // unrelated to spawn attribution and must not tick against this incomplete test fixture.
            bolts(helper).forEach(LightningBolt::discard);
            weather.setThundering(oldThunder);
            weather.setRaining(oldRain);
            level.setThunderLevel(oldThunderLevel);
            level.setRainLevel(oldRainLevel);
        }
    }

    private static void check(GameTestHelper helper, boolean condition, String message) {
        if (!condition) {
            helper.fail(message);
        }
    }

    private static final class TestAttacker extends ServerPlayer {
        private TestAttacker(ServerLevel level) {
            super(level.getServer(), level, new GameProfile(UUID.randomUUID(), "lightning-test"),
                ClientInformation.createDefault());
            // The gametest server defaults new players to Creative. Override mode and its abilities,
            // because DamageSource.isCreativePlayer reads instabuild rather than gameMode().
            GameType.SURVIVAL.updatePlayerAbilities(this.getAbilities());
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

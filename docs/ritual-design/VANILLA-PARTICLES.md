# Pinned Minecraft 26.2 particle catalogue

All 125 registered vanilla particle types, extracted from the pinned Minecraft artifact.
Provider names and full sprite lists are recorded in [JSON](vanilla-particle-catalogue.json).
[Sprite sheet](art/vanilla-particle-catalogue.png) shows first, middle and last available frames.
Special, terrain and item particles require their provider/options; a sprite sample cannot show their motion.

| Particle | Options | Provider | Sprite count |
| --- | --- | --- | --- |
| `angry_villager` | `SimpleParticleType` | `HeartParticle.AngryVillagerProvider::new` | 1 |
| `block` | `ParticleType<BlockParticleOption>` | `new TerrainParticle.Provider()` | 0 |
| `block_marker` | `ParticleType<BlockParticleOption>` | `new BlockMarker.Provider()` | 0 |
| `bubble` | `SimpleParticleType` | `BubbleParticle.Provider::new` | 1 |
| `sulfur_bubbles` | `SimpleParticleType` | `SulfurBubbleParticle.Provider::new` | 1 |
| `noxious_gas` | `SimpleParticleType` | `NoxiousGasParticle.Provider::new` | 8 |
| `noxious_gas_cloud` | `SimpleParticleType` | `new NoxiousGasCloudParticle.Provider()` | 0 |
| `geyser` | `ParticleType<GeyserParticleOptions>` | `new GeyserEruptionParticle.Provider()` | 0 |
| `geyser_base` | `ParticleType<GeyserBaseParticleOptions>` | `GeyserBaseParticle.Provider::new` | 8 |
| `geyser_poof` | `ParticleType<GeyserBaseParticleOptions>` | `GeyserBaseParticle.Provider::new` | 8 |
| `geyser_plume` | `ParticleType<GeyserParticleOptions>` | `GeyserPlumeParticle.Provider::new` | 8 |
| `cloud` | `SimpleParticleType` | `PlayerCloudParticle.Provider::new` | 8 |
| `copper_fire_flame` | `SimpleParticleType` | `FlameParticle.Provider::new` | 1 |
| `crit` | `SimpleParticleType` | `CritParticle.Provider::new` | 1 |
| `damage_indicator` | `SimpleParticleType` | `CritParticle.DamageIndicatorProvider::new` | 1 |
| `dragon_breath` | `ParticleType<PowerParticleOption>` | `DragonBreathParticle.Provider::new` | 3 |
| `dripping_lava` | `SimpleParticleType` | `DripParticle.LavaHangProvider::new` | 1 |
| `falling_lava` | `SimpleParticleType` | `DripParticle.LavaFallProvider::new` | 1 |
| `landing_lava` | `SimpleParticleType` | `DripParticle.LavaLandProvider::new` | 1 |
| `dripping_water` | `SimpleParticleType` | `DripParticle.WaterHangProvider::new` | 1 |
| `falling_water` | `SimpleParticleType` | `DripParticle.WaterFallProvider::new` | 1 |
| `dust` | `ParticleType<DustParticleOptions>` | `DustParticle.Provider::new` | 8 |
| `dust_color_transition` | `ParticleType<DustColorTransitionOptions>` | `DustColorTransitionParticle.Provider::new` | 8 |
| `effect` | `ParticleType<SpellParticleOption>` | `SpellParticle.InstantProvider::new` | 8 |
| `elder_guardian` | `SimpleParticleType` | `new ElderGuardianParticle.Provider()` | 0 |
| `enchanted_hit` | `SimpleParticleType` | `CritParticle.MagicProvider::new` | 1 |
| `enchant` | `SimpleParticleType` | `FlyTowardsPositionParticle.EnchantProvider::new` | 26 |
| `end_rod` | `SimpleParticleType` | `EndRodParticle.Provider::new` | 8 |
| `entity_effect` | `ParticleType<ColorParticleOption>` | `SpellParticle.MobEffectProvider::new` | 8 |
| `explosion_emitter` | `SimpleParticleType` | `new HugeExplosionSeedParticle.Provider()` | 0 |
| `explosion` | `SimpleParticleType` | `HugeExplosionParticle.Provider::new` | 16 |
| `gust` | `SimpleParticleType` | `GustParticle.Provider::new` | 12 |
| `small_gust` | `SimpleParticleType` | `GustParticle.SmallProvider::new` | 7 |
| `gust_emitter_large` | `SimpleParticleType` | `new GustSeedParticle.Provider(3.0, 7, 0)` | 0 |
| `gust_emitter_small` | `SimpleParticleType` | `new GustSeedParticle.Provider(1.0, 3, 2)` | 0 |
| `sonic_boom` | `SimpleParticleType` | `SonicBoomParticle.Provider::new` | 16 |
| `falling_dust` | `ParticleType<BlockParticleOption>` | `FallingDustParticle.Provider::new` | 8 |
| `firework` | `SimpleParticleType` | `FireworkParticles.SparkProvider::new` | 8 |
| `fishing` | `SimpleParticleType` | `WakeParticle.Provider::new` | 4 |
| `flame` | `SimpleParticleType` | `FlameParticle.Provider::new` | 1 |
| `infested` | `SimpleParticleType` | `SpellParticle.Provider::new` | 1 |
| `cherry_leaves` | `SimpleParticleType` | `FallingLeavesParticle.CherryProvider::new` | 12 |
| `pale_oak_leaves` | `SimpleParticleType` | `FallingLeavesParticle.PaleOakProvider::new` | 12 |
| `tinted_leaves` | `ParticleType<ColorParticleOption>` | `FallingLeavesParticle.TintedLeavesProvider::new` | 12 |
| `sculk_soul` | `SimpleParticleType` | `SoulParticle.EmissiveProvider::new` | 11 |
| `sculk_charge` | `ParticleType<SculkChargeParticleOptions>` | `SculkChargeParticle.Provider::new` | 7 |
| `sculk_charge_pop` | `SimpleParticleType` | `SculkChargePopParticle.Provider::new` | 4 |
| `soul_fire_flame` | `SimpleParticleType` | `FlameParticle.Provider::new` | 1 |
| `soul` | `SimpleParticleType` | `SoulParticle.Provider::new` | 11 |
| `flash` | `ParticleType<ColorParticleOption>` | `FireworkParticles.FlashProvider::new` | 1 |
| `happy_villager` | `SimpleParticleType` | `SuspendedTownParticle.HappyVillagerProvider::new` | 1 |
| `composter` | `SimpleParticleType` | `SuspendedTownParticle.ComposterFillProvider::new` | 1 |
| `heart` | `SimpleParticleType` | `HeartParticle.Provider::new` | 1 |
| `instant_effect` | `ParticleType<SpellParticleOption>` | `SpellParticle.InstantProvider::new` | 8 |
| `item` | `ParticleType<ItemParticleOption>` | `new BreakingItemParticle.Provider()` | 0 |
| `vibration` | `ParticleType<VibrationParticleOption>` | `VibrationSignalParticle.Provider::new` | 1 |
| `trail` | `ParticleType<TrailParticleOption>` | `TrailParticle.Provider::new` | 1 |
| `pause_mob_growth` | `SimpleParticleType` | `SimpleVerticalParticle.PauseMobGrowthProvider::new` | 1 |
| `reset_mob_growth` | `SimpleParticleType` | `SimpleVerticalParticle.ResetMobGrowthProvider::new` | 1 |
| `item_slime` | `SimpleParticleType` | `new BreakingItemParticle.SlimeProvider()` | 0 |
| `item_cobweb` | `SimpleParticleType` | `new BreakingItemParticle.CobwebProvider()` | 0 |
| `item_snowball` | `SimpleParticleType` | `new BreakingItemParticle.SnowballProvider()` | 0 |
| `large_smoke` | `SimpleParticleType` | `LargeSmokeParticle.Provider::new` | 8 |
| `lava` | `SimpleParticleType` | `LavaParticle.Provider::new` | 1 |
| `mycelium` | `SimpleParticleType` | `SuspendedTownParticle.Provider::new` | 1 |
| `note` | `SimpleParticleType` | `NoteParticle.Provider::new` | 1 |
| `poof` | `SimpleParticleType` | `ExplodeParticle.Provider::new` | 8 |
| `portal` | `SimpleParticleType` | `PortalParticle.Provider::new` | 8 |
| `rain` | `SimpleParticleType` | `WaterDropParticle.Provider::new` | 4 |
| `smoke` | `SimpleParticleType` | `SmokeParticle.Provider::new` | 8 |
| `white_smoke` | `SimpleParticleType` | `WhiteSmokeParticle.Provider::new` | 8 |
| `sneeze` | `SimpleParticleType` | `PlayerCloudParticle.SneezeProvider::new` | 8 |
| `spit` | `SimpleParticleType` | `SpitParticle.Provider::new` | 8 |
| `squid_ink` | `SimpleParticleType` | `SquidInkParticle.Provider::new` | 8 |
| `sweep_attack` | `SimpleParticleType` | `AttackSweepParticle.Provider::new` | 8 |
| `totem_of_undying` | `SimpleParticleType` | `TotemParticle.Provider::new` | 8 |
| `underwater` | `SimpleParticleType` | `SuspendedParticle.UnderwaterProvider::new` | 1 |
| `splash` | `SimpleParticleType` | `SplashParticle.Provider::new` | 4 |
| `witch` | `SimpleParticleType` | `SpellParticle.WitchProvider::new` | 8 |
| `bubble_pop` | `SimpleParticleType` | `BubblePopParticle.Provider::new` | 5 |
| `current_down` | `SimpleParticleType` | `WaterCurrentDownParticle.Provider::new` | 1 |
| `bubble_column_up` | `SimpleParticleType` | `BubbleColumnUpParticle.Provider::new` | 1 |
| `nautilus` | `SimpleParticleType` | `FlyTowardsPositionParticle.NautilusProvider::new` | 1 |
| `dolphin` | `SimpleParticleType` | `SuspendedTownParticle.DolphinSpeedProvider::new` | 1 |
| `campfire_cosy_smoke` | `SimpleParticleType` | `CampfireSmokeParticle.CosyProvider::new` | 12 |
| `campfire_signal_smoke` | `SimpleParticleType` | `CampfireSmokeParticle.SignalProvider::new` | 12 |
| `dripping_honey` | `SimpleParticleType` | `DripParticle.HoneyHangProvider::new` | 1 |
| `falling_honey` | `SimpleParticleType` | `DripParticle.HoneyFallProvider::new` | 1 |
| `landing_honey` | `SimpleParticleType` | `DripParticle.HoneyLandProvider::new` | 1 |
| `falling_nectar` | `SimpleParticleType` | `DripParticle.NectarFallProvider::new` | 1 |
| `falling_spore_blossom` | `SimpleParticleType` | `DripParticle.SporeBlossomFallProvider::new` | 1 |
| `ash` | `SimpleParticleType` | `AshParticle.Provider::new` | 1 |
| `crimson_spore` | `SimpleParticleType` | `SuspendedParticle.CrimsonSporeProvider::new` | 1 |
| `warped_spore` | `SimpleParticleType` | `SuspendedParticle.WarpedSporeProvider::new` | 1 |
| `spore_blossom_air` | `SimpleParticleType` | `SuspendedParticle.SporeBlossomAirProvider::new` | 1 |
| `dripping_obsidian_tear` | `SimpleParticleType` | `DripParticle.ObsidianTearHangProvider::new` | 1 |
| `falling_obsidian_tear` | `SimpleParticleType` | `DripParticle.ObsidianTearFallProvider::new` | 1 |
| `landing_obsidian_tear` | `SimpleParticleType` | `DripParticle.ObsidianTearLandProvider::new` | 1 |
| `reverse_portal` | `SimpleParticleType` | `ReversePortalParticle.ReversePortalProvider::new` | 8 |
| `white_ash` | `SimpleParticleType` | `WhiteAshParticle.Provider::new` | 1 |
| `small_flame` | `SimpleParticleType` | `FlameParticle.SmallFlameProvider::new` | 1 |
| `snowflake` | `SimpleParticleType` | `SnowflakeParticle.Provider::new` | 8 |
| `dripping_dripstone_lava` | `SimpleParticleType` | `DripParticle.DripstoneLavaHangProvider::new` | 1 |
| `falling_dripstone_lava` | `SimpleParticleType` | `DripParticle.DripstoneLavaFallProvider::new` | 1 |
| `dripping_dripstone_water` | `SimpleParticleType` | `DripParticle.DripstoneWaterHangProvider::new` | 1 |
| `falling_dripstone_water` | `SimpleParticleType` | `DripParticle.DripstoneWaterFallProvider::new` | 1 |
| `glow_squid_ink` | `SimpleParticleType` | `SquidInkParticle.GlowInkProvider::new` | 8 |
| `glow` | `SimpleParticleType` | `GlowParticle.GlowSquidProvider::new` | 1 |
| `wax_on` | `SimpleParticleType` | `GlowParticle.WaxOnProvider::new` | 1 |
| `wax_off` | `SimpleParticleType` | `GlowParticle.WaxOffProvider::new` | 1 |
| `electric_spark` | `SimpleParticleType` | `GlowParticle.ElectricSparkProvider::new` | 1 |
| `scrape` | `SimpleParticleType` | `GlowParticle.ScrapeProvider::new` | 1 |
| `shriek` | `ParticleType<ShriekParticleOption>` | `ShriekParticle.Provider::new` | 1 |
| `egg_crack` | `SimpleParticleType` | `SuspendedTownParticle.EggCrackProvider::new` | 1 |
| `dust_plume` | `SimpleParticleType` | `DustPlumeParticle.Provider::new` | 8 |
| `trial_spawner_detection` | `SimpleParticleType` | `TrialSpawnerDetectionParticle.Provider::new` | 5 |
| `trial_spawner_detection_ominous` | `SimpleParticleType` | `TrialSpawnerDetectionParticle.Provider::new` | 5 |
| `vault_connection` | `SimpleParticleType` | `FlyTowardsPositionParticle.VaultConnectionProvider::new` | 1 |
| `dust_pillar` | `ParticleType<BlockParticleOption>` | `new TerrainParticle.DustPillarProvider()` | 0 |
| `ominous_spawning` | `SimpleParticleType` | `FlyStraightTowardsParticle.OminousSpawnProvider::new` | 1 |
| `raid_omen` | `SimpleParticleType` | `SpellParticle.Provider::new` | 1 |
| `trial_omen` | `SimpleParticleType` | `SpellParticle.Provider::new` | 1 |
| `block_crumble` | `ParticleType<BlockParticleOption>` | `new TerrainParticle.CrumblingProvider()` | 0 |
| `firefly` | `SimpleParticleType` | `FireflyParticle.FireflyProvider::new` | 1 |
| `sulfur_cube_goo` | `SimpleParticleType` | `BreakingItemParticle.SulfurCubeProvider::new` | 1 |

package anightdazingzoroark.prift.server.entity.creatureMoves;

import anightdazingzoroark.prift.api.creature.CreatureMoveRegistry;
import anightdazingzoroark.prift.server.entity.creatureMoves.builders.*;

/**
 * Registers the built-in creature moves and their AI rules.
 * */
public class RiftMoves {
    private static boolean registered;

    public static void registerMoves() {
        if (registered) return;

        CreatureMoveRegistry.registerMove("placeholder", new PlaceholderBuilder());
        CreatureMoveRegistry.registerMove("bite", new BiteBuilder(), new BiteBuilder.Rule());
        CreatureMoveRegistry.registerMove("crunch", new CrunchBuilder(), new CrunchBuilder.Rule());
        CreatureMoveRegistry.registerMove("fire_fang", new FireFangBuilder(), new FireFangBuilder.Rule());
        CreatureMoveRegistry.registerMove("thunder_fang", new ThunderFangBuilder(), new ThunderFangBuilder.Rule());
        CreatureMoveRegistry.registerMove("ice_fang", new IceFangBuilder(), new IceFangBuilder.Rule());
        CreatureMoveRegistry.registerMove("aqua_fang", new AquaFangBuilder(), new AquaFangBuilder.Rule());
        CreatureMoveRegistry.registerMove("venom_fang", new VenomFangBuilder(), new VenomFangBuilder.Rule());
        CreatureMoveRegistry.registerMove("stomp", new StompBuilder(), new StompBuilder.Rule());
        CreatureMoveRegistry.registerMove("climate_blast", new ClimateBlastBuilder(), new ClimateBlastBuilder.Rule());
        CreatureMoveRegistry.registerMove("tremor", new TremorBuilder(), new TremorBuilder.Rule());
        CreatureMoveRegistry.registerMove("flame_spit", new FlameSpitBuilder(), new FlameSpitBuilder.Rule());
        CreatureMoveRegistry.registerMove("snarl", new SnarlBuilder(), new SnarlBuilder.Rule());
        CreatureMoveRegistry.registerMove("fireball", new FireballBuilder(), new FireballBuilder.Rule());
        CreatureMoveRegistry.registerMove("willowisp", new WillOWispBuilder(), new WillOWispBuilder.Rule());
        CreatureMoveRegistry.registerMove("power_roar", new PowerRoarBuilder(), new PowerRoarBuilder.Rule());
        CreatureMoveRegistry.registerMove("flamethrower", new FlamethrowerBuilder(), new FlamethrowerBuilder.Rule());
        CreatureMoveRegistry.registerMove("sonic_blast", new SonicBlastBuilder(), new SonicBlastBuilder.Rule());
        CreatureMoveRegistry.registerMove("toxic_haze", new ToxicHazeBuilder(), new ToxicHazeBuilder.Rule());
        CreatureMoveRegistry.registerMove("tail_stab", new TailStabBuilder(), new TailStabBuilder.Rule());
        CreatureMoveRegistry.registerMove("tail_slam", new TailSlamBuilder(), new TailSlamBuilder.Rule());
        CreatureMoveRegistry.registerMove("sonic_bang", new SonicBangBuilder(), new SonicBangBuilder.Rule());
        CreatureMoveRegistry.registerMove("tail_club", new TailClubBuilder(), new TailClubBuilder.Rule());
        CreatureMoveRegistry.registerMove("sparks", new SparksBuilder(), new SparksBuilder.Rule());
        CreatureMoveRegistry.registerMove("shellter", new ShellterBuilder(), new ShellterBuilder.Rule());
        CreatureMoveRegistry.registerMove("shell_spin", new ShellSpinBuilder(), new ShellSpinBuilder.Rule());
        CreatureMoveRegistry.registerMove("self_destruct", new SelfDestructBuilder(), new SelfDestructBuilder.Rule());
        CreatureMoveRegistry.registerMove("tail_whip", new TailWhipBuilder(), new TailWhipBuilder.Rule());
        CreatureMoveRegistry.registerMove("thagomize", new ThagomizeBuilder(), new ThagomizeBuilder.Rule());
        CreatureMoveRegistry.registerMove("plate_fling", new PlateFlingBuilder(), new PlateFlingBuilder.Rule());
        CreatureMoveRegistry.registerMove("peck", new PeckBuilder(), new PeckBuilder.Rule());
        CreatureMoveRegistry.registerMove("headbutt", new HeadbuttBuilder(), new HeadbuttBuilder.Rule());
        CreatureMoveRegistry.registerMove("charge", new ChargeBuilder(), new ChargeBuilder.Rule());
        CreatureMoveRegistry.registerMove("rollout", new RolloutBuilder(), new RolloutBuilder.Rule());
        CreatureMoveRegistry.registerMove("flame_charge", new FlameChargeBuilder(), new FlameChargeBuilder.Rule());
        CreatureMoveRegistry.registerMove("volt_tackle", new VoltTackleBuilder(), new VoltTackleBuilder.Rule());
        CreatureMoveRegistry.registerMove("slush_rush", new SlushRushBuilder(), new SlushRushBuilder.Rule());
        CreatureMoveRegistry.registerMove("belch", new BelchBuilder(), new BelchBuilder.Rule());
        CreatureMoveRegistry.registerMove("magma_storm", new MagmaStormBuilder(), new MagmaStormBuilder.Rule());
        CreatureMoveRegistry.registerMove("seed_bomb", new SeedBombBuilder(), new SeedBombBuilder.Rule());
        CreatureMoveRegistry.registerMove("scale_shed", new ScaleShedBuilder(), new ScaleShedBuilder.Rule());
        CreatureMoveRegistry.registerMove("hyper_cutter", new HyperCutterBuilder(), new HyperCutterBuilder.Rule());
        CreatureMoveRegistry.registerMove("bide", new BideBuilder(), new BideBuilder.Rule());
        CreatureMoveRegistry.registerMove("weakness_exploiter", new WeaknessExploiterBuilder(), new WeaknessExploiterBuilder.Rule());
        CreatureMoveRegistry.registerMove("bullet_seed", new BulletSeedBuilder(), new BulletSeedBuilder.Rule());
        CreatureMoveRegistry.registerMove("drill_peck", new DrillPeckBuilder(), new DrillPeckBuilder.Rule());
        CreatureMoveRegistry.registerMove("shield_bash", new ShieldBashBuilder(), new ShieldBashBuilder.Rule());
        CreatureMoveRegistry.registerMove("heavy_slam", new HeavySlamBuilder(), new HeavySlamBuilder.Rule());
        CreatureMoveRegistry.registerMove("drill_rush", new DrillRushBuilder(), new DrillRushBuilder.Rule());
        CreatureMoveRegistry.registerMove("boulder_dash", new BoulderDashBuilder(), new BoulderDashBuilder.Rule());
        CreatureMoveRegistry.registerMove("aqua_jet", new AquaJetBuilder(), new AquaJetBuilder.Rule());
        CreatureMoveRegistry.registerMove("death_roll", new DeathRollBuilder(), new DeathRollBuilder.Rule());
        CreatureMoveRegistry.registerMove("leech_life", new LeechLifeBuilder(), new LeechLifeBuilder.Rule());
        CreatureMoveRegistry.registerMove("sludge_wave", new SludgeWaveBuilder(), new SludgeWaveBuilder.Rule());
        CreatureMoveRegistry.registerMove("scratch", new ScratchBuilder(), new ScratchBuilder.Rule());
        CreatureMoveRegistry.registerMove("frenzy_claw", new FrenzyClawBuilder(), new FrenzyClawBuilder.Rule());
        CreatureMoveRegistry.registerMove("mudball", new MudballBuilder(), new MudballBuilder.Rule());
        CreatureMoveRegistry.registerMove("sticky_goo", new StickyGooBuilder(), new StickyGooBuilder.Rule());
        CreatureMoveRegistry.registerMove("poison_trap", new PoisonTrapBuilder());
        CreatureMoveRegistry.registerMove("venom_bomb", new VenomBombBuilder(), new VenomBombBuilder.Rule());
        CreatureMoveRegistry.registerMove("rock_throw", new RockThrowBuilder(), new RockThrowBuilder.Rule());
        CreatureMoveRegistry.registerMove("night_slash", new NightSlashBuilder(), new NightSlashBuilder.Rule());
        CreatureMoveRegistry.registerMove("poison_jab", new PoisonJabBuilder(), new PoisonJabBuilder.Rule());
        CreatureMoveRegistry.registerMove("pack_call", new PackCallBuilder(), new PackCallBuilder.Rule());
        CreatureMoveRegistry.registerMove("ally_call", new AllyCallBuilder(), new AllyCallBuilder.Rule());
        CreatureMoveRegistry.registerMove("hypnosis_powder", new HypnosisPowderBuilder(), new HypnosisPowderBuilder.Rule());
        CreatureMoveRegistry.registerMove("poison_powder", new PoisonPowderBuilder(), new PoisonPowderBuilder.Rule());
        CreatureMoveRegistry.registerMove("paralysis_powder", new ParalysisPowderBuilder(), new ParalysisPowderBuilder.Rule());
        CreatureMoveRegistry.registerMove("feather_dart", new FeatherDartBuilder(), new FeatherDartBuilder.Rule());
        CreatureMoveRegistry.registerMove("metal_claw", new MetalClawBuilder(), new MetalClawBuilder.Rule());
        CreatureMoveRegistry.registerMove("kick", new KickBuilder(), new KickBuilder.Rule());
        CreatureMoveRegistry.registerMove("backstab", new BackstabBuilder(), new BackstabBuilder.Rule());
        CreatureMoveRegistry.registerMove("root_spike", new RootSpikeBuilder(), new RootSpikeBuilder.Rule());
        CreatureMoveRegistry.registerMove("vine_cage", new VineCageBuilder(), new VineCageBuilder.Rule());
        CreatureMoveRegistry.registerMove("hydro_pump", new HydroPumpBuilder(), new HydroPumpBuilder.Rule());
        CreatureMoveRegistry.registerMove("umbral_ray", new UmbralRayBuilder(), new UmbralRayBuilder.Rule());
        CreatureMoveRegistry.registerMove("night_daze", new NightDazeBuilder(), new NightDazeBuilder.Rule());
        CreatureMoveRegistry.registerMove("light_blast", new LightBlastBuilder(), new LightBlastBuilder.Rule());
        CreatureMoveRegistry.registerMove("ice_beam", new IceBeamBuilder(), new IceBeamBuilder.Rule());
        CreatureMoveRegistry.registerMove("leaf_dart", new LeafDartBuilder(), new LeafDartBuilder.Rule());
        CreatureMoveRegistry.registerMove("acid_water", new AcidWaterBuilder(), new AcidWaterBuilder.Rule());
        CreatureMoveRegistry.registerMove("bubble_bomb", new BubbleBombBuilder(), new BubbleBombBuilder.Rule());
        CreatureMoveRegistry.registerMove("solar_beam", new SolarBeamBuilder(), new SolarBeamBuilder.Rule());
        CreatureMoveRegistry.registerMove("petal_storm", new PetalStormBuilder(), new PetalStormBuilder.Rule());
        CreatureMoveRegistry.registerMove("superpower", new SuperpowerBuilder(), new SuperpowerBuilder.Rule());
        CreatureMoveRegistry.registerMove("hammerhead", new HammerheadBuilder(), new HammerheadBuilder.Rule());
        CreatureMoveRegistry.registerMove("blow", new BlowBuilder(), new BlowBuilder.Rule());
        CreatureMoveRegistry.registerMove("sonic_shriek", new SonicShriekBuilder(), new SonicShriekBuilder.Rule());
        CreatureMoveRegistry.registerMove("aeroblast", new AeroblastBuilder(), new AeroblastBuilder.Rule());
        CreatureMoveRegistry.registerMove("tornado", new TornadoBuilder(), new TornadoBuilder.Rule());
        CreatureMoveRegistry.registerMove("hurricane", new HurricaneBuilder(), new HurricaneBuilder.Rule());
        CreatureMoveRegistry.registerMove("aqua_spit", new AquaSpitBuilder(), new AquaSpitBuilder.Rule());
        CreatureMoveRegistry.registerMove("hyper_beam", new HyperBeamBuilder(), new HyperBeamBuilder.Rule());
        CreatureMoveRegistry.registerMove("icicle_spear", new IcicleSpearBuilder(), new IcicleSpearBuilder.Rule());
        CreatureMoveRegistry.registerMove("icy_wind", new IcyWindBuilder(), new IcyWindBuilder.Rule());
        CreatureMoveRegistry.registerMove("glacial_shield", new GlacialShieldBuilder(), new GlacialShieldBuilder.Rule());
        CreatureMoveRegistry.registerMove("aqua_tail", new AquaTailBuilder(), new AquaTailBuilder.Rule());
        CreatureMoveRegistry.registerMove("aqua_ring", new AquaRingBuilder(), new AquaRingBuilder.Rule());
        CreatureMoveRegistry.registerMove("whirlpool", new WhirlpoolBuilder(), new WhirlpoolBuilder.Rule());
        CreatureMoveRegistry.registerMove("cloak", new CloakBuilder(), new CloakBuilder.Rule());
        CreatureMoveRegistry.registerMove("sniff", new SniffBuilder(), new SniffBuilder.Rule());
        CreatureMoveRegistry.registerMove("flash", new FlashBuilder(), new FlashBuilder.Rule());
        CreatureMoveRegistry.registerMove("orb_bomb", new OrbBombBuilder(), new OrbBombBuilder.Rule());
        CreatureMoveRegistry.registerMove("sawblade_jaw", new SawbladeJawBuilder(), new SawbladeJawBuilder.Rule());
        CreatureMoveRegistry.registerMove("axe_head", new AxeHeadBuilder(), new AxeHeadBuilder.Rule());
        CreatureMoveRegistry.registerMove("starshock", new StarshockBuilder(), new StarshockBuilder.Rule());
        CreatureMoveRegistry.registerMove("flash_cannon", new FlashCannonBuilder(), new FlashCannonBuilder.Rule());
        CreatureMoveRegistry.registerMove("star_of_doom", new StarOfDoomBuilder(), new StarOfDoomBuilder.Rule());

        registered = true;
    }
}

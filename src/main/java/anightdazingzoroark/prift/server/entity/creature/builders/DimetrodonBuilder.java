package anightdazingzoroark.prift.server.entity.creature.builders;

import anightdazingzoroark.prift.api.creature.Breeding;
import anightdazingzoroark.prift.api.PrehistoricRiftAPI;
import anightdazingzoroark.prift.api.creature.Element;
import anightdazingzoroark.prift.api.creature.RiftCreatureEnums;
import anightdazingzoroark.prift.api.creature.builder.*;
import net.minecraft.world.biome.Biome;

import java.util.Map;
import java.util.List;

public class DimetrodonBuilder extends RiftCreatureBuilder {
    public DimetrodonBuilder() {
        this.setName("dimetrodon")
                .setCreatureCategory(RiftCreatureEnums.CreatureCategory.MAMMAL)
                .setCreatureDiet(RiftCreatureEnums.CreatureDiet.CARNIVORE)
                .setCreatureElement(Element.NEUTRAL)
                .setTributeItemPartName("sail")
                .setStats(3, 2, 2, 5, 2)
                .setScaleRangeForAge(0.4f, 1.25f)
                .setSpawnEggColors(10968581, 13198105)
                .setMainHitboxSize(1f, 1f)
                .setMaxFallHeight(4)
                .setCanBeKnockedBack()
                .setDaysUntilAdult(3)
                .setNavigation(new CreatureNavigationBuilder().setCanWalk())
                .setDomestication(new CreatureDomesticationBuilder()
                        .setInventorySize(9)
                        .setTamingMethod(RiftCreatureEnums.TamingMethod.TRANQ_THEN_FEED)
                        .setLevelupRate(RiftCreatureEnums.LevelupRate.NORMAL)
                )
                //---phase stuff---
                .addPhase("fire_active", new CreaturePhaseBuilder()
                        .setHasDifferentTexture()
                        .setCreatureElement(Element.FIRE)
                        .addParticle("sailEmitter", "prift:dimetrodon_fire")
                        .setMaximumMoveSlots(3)
                        .setSpawnMoves("bite", "fire_fang", "climate_blast")
                        .setLevelupMoves(Map.of(
                                1, List.of("snarl", "fireball"),
                                5, List.of("scale_shed", "willowisp", "flame_spit"),
                                9, List.of("flamethrower")
                        ))
                        .setMoveAnimations("fire_fang", "bite")
                        .setMoveAnimations("fireball", "spit")
                        .setMoveAnimations("flamethrower", "beam")
                        .setMoveAnimations("willowisp", "spit")
                        .setMoveAnimations("flame_spit", "spit")
                )
                .addPhase("ice_active", new CreaturePhaseBuilder()
                        .setHasDifferentModel().setHasDifferentTexture()
                        .setCreatureElement(Element.ICE, Element.WATER)
                        .addParticle("sailEmitter", "prift:dimetrodon_ice")
                        .setMaximumMoveSlots(3)
                        .setSpawnMoves("bite", "ice_fang", "climate_blast")
                        .setLevelupMoves(Map.of(
                                1, List.of("snarl", "aqua_spit", "icicle_spear"),
                                5, List.of("scale_shed", "bubble_bomb", "icy_wind"),
                                9, List.of("ice_beam", "hydro_pump")
                        ))
                        .setMoveAnimations("ice_fang", "bite")
                        .setMoveAnimations("aqua_spit", "spit")
                        .setMoveAnimations("hydro_pump", "beam")
                        .setMoveAnimations("bubble_bomb", "spit")
                        .setMoveAnimations("icy_wind", "spit")
                        .setMoveAnimations("icicle_spear", "spit")
                        .setMoveAnimations("ice_beam", "beam")
                )
                .setUpdateEffect(creature -> {
                    Biome biome = creature.getEntityWorld().getBiome(creature.getPosition());
                    float temperature = biome.getTemperature(creature.getPosition());

                    if (temperature < 0.5f && !creature.getPhase().equals("fire_active")) {
                        creature.setPhase("fire_active");
                    }
                    else if (temperature >= 1f && !creature.getPhase().equals("ice_active")) {
                        creature.setPhase("ice_active");
                    }
                    else if (temperature >= 0.5f && temperature < 1f && !creature.getPhase().isEmpty()) {
                        creature.setPhase("");
                    }
                })
                //---moves---
                .setMoveSelector(new CreatureMoveSelectorBuilder()
                        .setMoveCategorySelector((creature, target) -> {
                            if (target == null || !target.isEntityAlive()) return new MoveRuleBuilder.MoveCategory[0];
                            if (creature.isUnableToPathToTarget()) return new MoveRuleBuilder.MoveCategory[]{MoveRuleBuilder.MoveCategory.RANGED};
                            return new MoveRuleBuilder.MoveCategory[]{MoveRuleBuilder.MoveCategory.MELEE, MoveRuleBuilder.MoveCategory.RANGED};
                        })
                )
                .setMaximumMoveSlots(2)
                .setSpawnMoves("bite", "climate_blast")
                .setLevelupMoves(Map.of(
                        1, List.of("snarl"),
                        5, List.of("scale_shed"),
                        9, List.of("crunch", "hyper_beam")
                ))
                .setMoveAnimations("bite", "bite")
                .setMoveAnimations("climate_blast", "climate_blast")
                .setMoveAnimations("snarl", "snarl")
                .setMoveAnimations("scale_shed", "scale_shed")
                .setMoveAnimations("crunch", "bite")
                .setMoveAnimations("hyper_beam", "beam")
                //---targeting---
                .addDefaultTargetWhitelistEntry("animal")
                .addDefaultTargetWhitelistEntry("herbivoreCreature")
                .addDefaultFoodItemWhitelistEntry("meat")
                .setRetaliateWhenAttacked()
                .setFleeBehavior(
                        16f,
                        (creature, threat) -> {
                            return creature.getHealth() <= creature.getMaxHealth() * 0.15f
                                    && PrehistoricRiftAPI.entityInTargetGroup(threat, "human");
                        }
                )
                //---targeting---
                .setRememberPlayerAttacker()
                .setSpawnRules(
                        new CreatureSpawnRuleBuilder()
                                .setCategory(CreatureSpawnRuleBuilder.SpawnCategory.LAND)
                                .setOnLand(true)
                                .setMustSeeSky(true)
                                .setTimeRange(0, 12000)
                                .setWeight(10)
                                .setSpawnAmntRange(1, 1)
                                .setDensityLimit(4)
                                .setBiomes("tag:sandy", "tag:savanna")
                )
                //---breeding---
                .setBreeding(new Breeding(Breeding.Method.EGG, 90, 0.5f, Breeding.Temperature.NEUTRAL), "minecraft:cake");
    }
}

package anightdazingzoroark.prift.server.entity.creature.builders;

import anightdazingzoroark.prift.api.creature.Breeding;
import anightdazingzoroark.prift.api.PrehistoricRiftAPI;
import anightdazingzoroark.prift.api.creature.Element;
import anightdazingzoroark.prift.api.creature.RiftCreatureEnums;
import anightdazingzoroark.prift.api.creature.builder.*;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.MobEffects;
import net.minecraft.potion.PotionEffect;

import java.util.List;
import java.util.Map;

public class BaryonyxBuilder extends RiftCreatureBuilder {
    public BaryonyxBuilder() {
        this.setName("baryonyx")
                .setCreatureCategory(RiftCreatureEnums.CreatureCategory.DINOSAUR)
                .setCreatureDiet(RiftCreatureEnums.CreatureDiet.PISCIVORE)
                .setCreatureElement(Element.WATER, Element.POISON)
                .setTributeItemPartName("claw")
                .setStats(5, 5, 5, 5, 2)
                .setScaleRangeForAge(0.5f, 1.5f)
                .setSpawnEggColors(1277213, 4674683)
                .setMainHitboxSize(1.25f, 2.75f)
                .setHitboxInformation()
                .setMaxFallHeight(4)
                .setDaysUntilAdult(3)
                .setBreathableBlocks("water", "air")
                .addParticle("poisonAura", "prift:baryonyx_poison_aura", creature -> creature.isInWater() && creature.isEntityAlive())
                .setUpdateEffect(creature -> {
                    if (!creature.isEntityAlive() || !creature.isInWater() || creature.getTicksExisted() % 20 != 0) return;

                    creature.getEntityWorld().getEntitiesWithinAABB(
                            EntityLivingBase.class, creature.getAreaAroundCreature(3D),
                            target -> target != null && target != creature && target.isEntityAlive() && target.isInWater() && !creature.isRelatedToEntity(target)
                    ).forEach(target -> target.addPotionEffect(new PotionEffect(MobEffects.POISON, 60, 0)));
                })
                .setNavigation(new CreatureNavigationBuilder().setCanWalk().setCanSprint().setCanSwim().setSwimSpeed(2.5D))
                .setDomestication(new CreatureDomesticationBuilder()
                        .setInventorySize(18)
                        .setControllerRideLocator("controllerPos")
                        .setTamingMethod(RiftCreatureEnums.TamingMethod.TRANQ_THEN_FEED)
                        .setLevelupRate(RiftCreatureEnums.LevelupRate.NORMAL)
                        .setTameFactor(0.75f)
                )
                .addBlockBreakLevel("pickaxe", 0)
                .addBlockBreakLevel("axe", 0)
                .addBlockBreakLevel("shovel", 0)
                .setBlockBreakAnimations("bite")
                //---moves---
                .setSpawnMoves("bite", "poison_jab", "aqua_tail")
                .setMoveAnimations("bite", "bite")
                .setMoveAnimations("scratch", "scratch_1", "scratch_2")
                .setMoveAnimations("metal_claw", "scratch_1", "scratch_2")
                .setMoveAnimations("poison_jab", "scratch_1", "scratch_2")
                .setMoveAnimations("aqua_tail", "tail_whip")
                .setMoveAnimations("kick", "kick")
                .setMoveAnimations("acid_water", "spit")
                .setMoveAnimations("hydro_pump", "beam")
                .setMoveAnimations("sludge_wave", "beam")
                .setMoveAnimations("scale_shed", "scale_shed")
                .setMoveAnimations("thunder_fang", "bite")
                .setMoveAnimations("crunch", "bite")
                .setMoveAnimations("aqua_ring", "warn")
                .setMaximumMoveSlots(3)
                .setLevelupMoves(Map.of(
                        1, List.of("scratch", "kick", "acid_water"),
                        4, List.of("scale_shed", "thunder_fang", "metal_claw"),
                        8, List.of("crunch", "aqua_ring"),
                        10, List.of("hydro_pump", "sludge_wave")
                ))
                .setMoveSelector(new CreatureMoveSelectorBuilder()
                        .setMoveCategorySelector((creature, target) -> new MoveRuleBuilder.MoveCategory[]{MoveRuleBuilder.MoveCategory.MELEE, MoveRuleBuilder.MoveCategory.RANGED})
                        .setCanSprintToAttack(4D, 16D)
                )
                //---food---
                .addDefaultFoodItemWhitelistEntry("meat")
                .addDefaultFoodItemWhitelistEntry("fish")
                //---targeting---
                .setAdditionalTargetPredicate((creature, target) -> creature.isTamed() || (creature.isInWater() && target.isInWater()) || (!creature.isInWater() && !target.isInWater()))
                .addDefaultTargetWhitelistEntry("animal")
                .addDefaultTargetWhitelistEntry("herbivoreCreature")
                .addDefaultTargetWhitelistEntry("prift:megapiranha")
                .setRetaliateWhenAttacked()
                .setFleeBehavior(
                        16f,
                        (creature, threat) -> {
                            return creature.getHealth() <= creature.getMaxHealth() * 0.15f
                                    && PrehistoricRiftAPI.entityInTargetGroup(threat, "human");
                        }
                )
                .setRememberPlayerAttacker()
                .setSpawnRules(
                        new CreatureSpawnRuleBuilder()
                                .setCategory(CreatureSpawnRuleBuilder.SpawnCategory.LAND)
                                .setOnLand(true)
                                .setInWater(true)
                                .setMustSeeSky(true)
                                .setYLevelRange("SEA_LEVEL - 8", "MAX_WORLD_HEIGHT")
                                .setTimeRange(0, 12000)
                                .setWeight(15)
                                .setSpawnAmntRange(1, 1)
                                .setDensityLimit(2)
                                .setBiomes("tag:swamp")
                )
                //---breeding---
                .setBreeding(new Breeding(Breeding.Method.EGG, 300, 1f, Breeding.Temperature.COLD), "minecraft:cake");
    }
}

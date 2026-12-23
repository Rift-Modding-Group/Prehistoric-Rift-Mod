package anightdazingzoroark.prift.server.entity.creature.builders;

import anightdazingzoroark.prift.api.creature.Breeding;
import anightdazingzoroark.prift.api.creature.Element;
import anightdazingzoroark.prift.api.creature.RiftCreatureEnums;
import anightdazingzoroark.prift.api.creature.builder.*;
import anightdazingzoroark.prift.api.creature.builder.MoveRuleBuilder.MoveCategory;
import anightdazingzoroark.prift.api.creature.config.RiftCreatureFood;
import net.minecraft.util.DamageSource;

import java.util.List;
import java.util.Map;

public class AnkylosaurusBuilder extends RiftCreatureBuilder {
    public AnkylosaurusBuilder() {
        this.setName("ankylosaurus")
                .setCreatureCategory(RiftCreatureEnums.CreatureCategory.DINOSAUR)
                .setCreatureDiet(RiftCreatureEnums.CreatureDiet.HERBIVORE)
                .setCreatureElement(Element.GUARD, Element.FIRE)
                .setTributeItemPartName("club")
                .setStats(7, 7, 4, 4, 1)
                .setScaleRangeForAge(0.5f, 2.125f)
                .setSpawnEggColors(4338984, 4343887)
                .setMainHitboxSize(2f, 2.5f)
                .setMaxFallHeight(2)
                .setDaysUntilAdult(3)
                .setNavigation(new CreatureNavigationBuilder().setCanWalk())
                .setHitboxInformation(Map.of(
                        "body", (creature, source) -> source.isExplosion() || source == DamageSource.MAGIC ? 1D : 0.125D
                ))
                .setIsHerder(4)
                .setDomestication(new CreatureDomesticationBuilder()
                        .setInventorySize(27)
                        .setControllerRideLocator("controllerPos")
                        .setTamingMethod(RiftCreatureEnums.TamingMethod.TRANQ_THEN_FEED)
                        .setLevelupRate(RiftCreatureEnums.LevelupRate.SLOW)
                        .setTameFactor(0.75f)
                )
                .addBlockBreakLevel("shovel", 0)
                .addBlockBreakLevel("axe", 0)
                .addBlockBreakLevel("pickaxe", 2)
                .setBlockBreakAnimations("tail_slam")
                //---phase stuff---
                .addPhase("shell", new CreaturePhaseBuilder()
                        .setPreventMovement()
                        .setPreventLookingAround()
                        .setSetupAnimations(Map.of(
                                "shell_mode", creature -> creature.getCurrentMove().isEmpty()
                        ))
                        .setMoveFadeOutSeconds(0D)
                        .setMaximumMoveSlots(3)
                        .setSpawnMoves("shell_spin", "rollout", "self_destruct")
                        .setLockedMoves("shellter")
                        .setLevelupMoves(Map.of(
                                1, List.of("willowisp"),
                                5, List.of("flame_spit"),
                                9, List.of("hyper_beam", "flamethrower")
                        ))
                        .setMoveAnimations("shellter", "exit_shell")
                        .setMoveAnimations("shell_spin", "shell_spin")
                        .setMoveAnimations("rollout", "rollout")
                        .setMoveAnimations("self_destruct", "self_destruct")
                        .setMoveAnimations("willowisp", "shell_flame_spit")
                        .setMoveAnimations("flame_spit", "shell_flame_spit")
                        .setMoveAnimations("hyper_beam", "shell_flamethrower")
                        .setMoveAnimations("flamethrower", "shell_flamethrower")
                        .setMoveSelector(new CreatureMoveSelectorBuilder()
                                .setMoveCategorySelector((creature, target) -> {
                                    if (target == null || !target.isEntityAlive()) return new MoveCategory[0];
                                    return new MoveCategory[]{MoveCategory.RANGED, MoveCategory.MELEE};
                                })
                        )
                )
                .setUpdateEffect(creature -> {
                    if (creature.getPhase().equals("shell") && creature.isEntityAlive()
                            && creature.getTicksExisted() % 40 == 0 && creature.getHealth() < creature.getMaxHealth()
                    ) {
                        creature.heal(creature.getMaxHealth() * 0.01f);
                    }
                })
                //---moves---
                .setMaximumMoveSlots(3)
                .setSpawnMoves("tail_club", "stomp", "sparks")
                .setLevelupMoves(Map.of(
                        1, List.of("tail_slam"),
                        4, List.of("tremor"),
                        8, List.of("sonic_bang"),
                        10, List.of("superpower")
                ))
                .setMoveAnimations("tail_club", "tail_club")
                .setMoveAnimations("tail_slam", "tail_slam")
                .setMoveAnimations("sonic_bang", "tail_slam")
                .setMoveAnimations("stomp", "stomp")
                .setMoveAnimations("sparks", "sparks")
                .setMoveAnimations("shellter", "enter_shell")
                .setMoveAnimations("tremor", "stomp")
                .setMoveAnimations("superpower", "tail_club")
                .setMoveSelector(new CreatureMoveSelectorBuilder()
                        .setMoveCategorySelector((creature, target) -> {
                            if (target == null || !target.isEntityAlive()) return new MoveCategory[0];
                            return new MoveCategory[]{MoveCategory.MELEE, MoveCategory.RANGED};
                        })
                )
                .setLockedMoves("shellter")
                //---targeting---
                .addDefaultFoodItemWhitelistEntry("vegetable")
                .addDefaultFoodItemWhitelistEntry(new RiftCreatureFood.Builder("minecraft:cactus").setPercentHealed(0.15f).setTamingEffectiveness(0.1f).build())
                .setRetaliateWhenAttacked()
                .setRememberPlayerAttacker()
                //---spawning---
                .setSpawnRules(
                        new CreatureSpawnRuleBuilder()
                                .setCategory(CreatureSpawnRuleBuilder.SpawnCategory.LAND)
                                .setOnLand(true)
                                .setMustSeeSky(true)
                                .setTimeRange(0, 12000)
                                .setWeight(15)
                                .setSpawnAmntRange(4, 6)
                                .setDensityLimit(12)
                                .setBiomes("tag:sandy")
                )
                //---breeding---
                .setBreeding(new Breeding(Breeding.Method.EGG, 300, 1f, Breeding.Temperature.COLD), "minecraft:cake");
    }
}

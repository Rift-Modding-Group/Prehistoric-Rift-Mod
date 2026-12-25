package anightdazingzoroark.prift.server.entity.creature.builders;

import anightdazingzoroark.prift.api.creature.Breeding;
import anightdazingzoroark.prift.api.creature.Element;
import anightdazingzoroark.prift.api.creature.RiftCreatureEnums;
import anightdazingzoroark.prift.api.creature.builder.*;
import net.minecraft.init.Items;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemStack;

import java.util.List;
import java.util.Map;

public class MegalocerosBuilder extends RiftCreatureBuilder {
    public MegalocerosBuilder() {
        this.setName("megaloceros")
                .setCreatureCategory(RiftCreatureEnums.CreatureCategory.MAMMAL)
                .setCreatureDiet(RiftCreatureEnums.CreatureDiet.HERBIVORE)
                .setCreatureElement(Element.NEUTRAL)
                .setTributeItemPartName("antler")
                .setStats(1, 3, 1, 5, 4)
                .setScaleRangeForAge(0.3f, 1f)
                .setSpawnEggColors(6048296, 4666924)
                .setMainHitboxSize(1f, 1.125f)
                .setMaxFallHeight(8)
                .setDaysUntilAdult(3)
                .setHitboxInformation()
                .setCanBeKnockedBack()
                .setNavigation(new CreatureNavigationBuilder().setCanWalk().setCanSprint().setCanLeap(6, 0, 16))
                .setSprint(new CreatureSprintBuilder()
                        .setSprintBasePower(50)
                        .setSprintCooldown(100)
                )
                .setDomestication(new CreatureDomesticationBuilder()
                        .setInventorySize(9)
                        .setTamingMethod(RiftCreatureEnums.TamingMethod.FEED)
                        .setLevelupRate(RiftCreatureEnums.LevelupRate.FAST)
                        .setControllerRideLocator("controllerPos")
                )
                .setIsHerder(8)
                .addBlockBreakLevel("axe", 1)
                .addBlockBreakLevel("shovel", 0)
                .setBlockBreakAnimations("headbutt")
                .addInteraction((creature, player, hand) -> {
                    ItemStack heldItem = player.getHeldItem(hand);
                    if (heldItem.getItem() != Items.BUCKET || creature.isBaby()) {
                        return false;
                    }
                    if (creature.getEntityWorld().isRemote) return true;

                    player.playSound(SoundEvents.ENTITY_COW_MILK, 1f, 1f);
                    heldItem.shrink(1);
                    if (heldItem.isEmpty()) player.setHeldItem(hand, new ItemStack(Items.MILK_BUCKET));
                    else if (!player.inventory.addItemStackToInventory(new ItemStack(Items.MILK_BUCKET))) {
                        player.dropItem(new ItemStack(Items.MILK_BUCKET), false);
                    }
                    return true;
                })
                //---moves---
                .setMoveSelector(new CreatureMoveSelectorBuilder()
                        .setMoveCategorySelector((creature, target) -> {
                            return new MoveRuleBuilder.MoveCategory[]{MoveRuleBuilder.MoveCategory.MELEE, MoveRuleBuilder.MoveCategory.RANGED};
                        })
                        .setCanSprintToAttack(4D, 16D)
                )
                .setMaximumMoveSlots(2)
                .setSpawnMoves("kick", "headbutt")
                .setLevelupMoves(Map.of(
                        1, List.of("stomp"),
                        5, List.of("charge"),
                        9, List.of("slush_rush")
                ))
                .setMoveAnimations("kick", "kick")
                .setMoveAnimations("headbutt", "headbutt")
                .setMoveAnimations("stomp", "stomp")
                .setMoveAnimations("charge", "charge")
                .setMoveAnimations("slush_rush", "charge")
                //---targeting---
                .setRetaliateWhenAttacked()
                .setFleeBehavior(
                        16f,
                        (creature, threat) -> !creature.isInHerd()
                )
                //---food---
                .addDefaultFoodItemWhitelistEntry("fruit")
                .addDefaultFoodItemWhitelistEntry("vegetable")
                .addDefaultFoodItemWhitelistEntry("grass")
                .setSpawnRules(
                        new CreatureSpawnRuleBuilder()
                                .setCategory(CreatureSpawnRuleBuilder.SpawnCategory.LAND)
                                .setOnLand(true)
                                .setMustSeeSky(true)
                                .setTimeRange(0, 12000)
                                .setWeight(15)
                                .setSpawnAmntRange(4, 6)
                                .setDensityLimit(10)
                                .setBiomes("tag:snowy", "-tag:forest")
                )
                //---breeding---
                .setBreeding(new Breeding(Breeding.Method.PREGNANCY, 90, 1f, null), "minecraft:cake");
    }
}

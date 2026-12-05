package anightdazingzoroark.prift.server.effect;

import anightdazingzoroark.prift.RiftInitialize;
import anightdazingzoroark.prift.server.entity.creature.RiftCreature;
import anightdazingzoroark.prift.server.properties.OtherEntityProperties;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AbstractAttributeMap;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.jetbrains.annotations.NotNull;

public class RiftStunnedEffect extends Potion {
    protected RiftStunnedEffect() {
        super(true, 0xFFE45C);
        this.setPotionName("effect.stunned");
        this.setRegistryName(RiftInitialize.MODID, "stunned");
        this.registerPotionAttributeModifier(SharedMonsterAttributes.MOVEMENT_SPEED,
                "a3cb8983-d54f-4880-a3a1-9384d656e5ae", -1D, 2);
    }

    @Override
    public double getAttributeModifierAmount(int amplifier, @NotNull AttributeModifier modifier) {
        return modifier.getAmount();
    }

    @Override
    public boolean isReady(int duration, int amplifier) {
        return true;
    }

    @Override
    public void performEffect(@NotNull EntityLivingBase entity, int amplifier) {
        stopActions(entity);
    }

    @Override
    public void applyAttributesModifiersToEntity(@NotNull EntityLivingBase entity, @NotNull AbstractAttributeMap attributes, int amplifier) {
        super.applyAttributesModifiersToEntity(entity, attributes, amplifier);
        OtherEntityProperties properties = OtherEntityProperties.get(entity);
        if (!entity.world.isRemote && properties != null) properties.set("Stunned", true);
        stopActions(entity);
    }

    @Override
    public void removeAttributesModifiersFromEntity(@NotNull EntityLivingBase entity, @NotNull AbstractAttributeMap attributes, int amplifier) {
        super.removeAttributesModifiersFromEntity(entity, attributes, amplifier);
        OtherEntityProperties properties = OtherEntityProperties.get(entity);
        if (!entity.world.isRemote && properties != null) properties.set("Stunned", false);
        if (!entity.world.isRemote && entity instanceof EntityLiving mob && properties != null
                && (boolean) properties.get("StunDisabledAI")) {
            mob.setNoAI(false);
            properties.set("StunDisabledAI", false, false);
        }
    }

    public static boolean isStunned(@NotNull EntityLivingBase entity) {
        if (!entity.world.isRemote) return entity.isPotionActive(RiftEffects.STUNNED);
        OtherEntityProperties properties = OtherEntityProperties.get(entity);
        return properties != null && (boolean) properties.get("Stunned");
    }

    public static void stopActions(@NotNull EntityLivingBase entity) {
        entity.stopActiveHand();
        entity.setSprinting(false);
        entity.setJumping(false);
        entity.moveForward = 0f;
        entity.moveStrafing = 0f;
        entity.moveVertical = 0f;
        // Airborne leaps retain their trajectory until gravity or collisions stop them.
        if (!(entity instanceof RiftCreature creature && creature.isLeaping())) {
            entity.motionX = 0D;
            entity.motionZ = 0D;
        }
        if (entity.world.isRemote) return;

        if (entity instanceof EntityLiving mob) {
            OtherEntityProperties properties = OtherEntityProperties.get(mob);
            if (!mob.isAIDisabled() && properties != null) {
                properties.set("StunDisabledAI", true, false);
                mob.setNoAI(true);
                mob.tasks.executingTaskEntries.forEach(entry -> {
                    entry.action.resetTask();
                    entry.using = false;
                });
                mob.tasks.executingTaskEntries.clear();
                mob.targetTasks.executingTaskEntries.forEach(entry -> {
                    entry.action.resetTask();
                    entry.using = false;
                });
                mob.targetTasks.executingTaskEntries.clear();
            }
            mob.getNavigator().clearPath();
            mob.setAttackTarget(null);
        }
        if (entity instanceof RiftCreature creature) {
            creature.interruptMoveUse();
            creature.getSprintHelper().endSprint();
            if (!creature.isLeaping()) creature.getCreatureMoveHelper().stopMovement();
        }
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void renderInventoryEffect(@NotNull PotionEffect effect, @NotNull Gui gui, int x, int y, float z) {
        Minecraft.getMinecraft().getTextureManager().bindTexture(new ResourceLocation("textures/particle/particles.png"));
        Gui.drawModalRectWithCustomSizedTexture(x + 6, y + 7, 8, 32, 8, 8, 128, 128);
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void renderHUDEffect(@NotNull PotionEffect effect, @NotNull Gui gui, int x, int y, float z, float alpha) {
        Minecraft.getMinecraft().getTextureManager().bindTexture(new ResourceLocation("textures/particle/particles.png"));
        Gui.drawModalRectWithCustomSizedTexture(x + 8, y + 8, 8, 32, 8, 8, 128, 128);
    }
}

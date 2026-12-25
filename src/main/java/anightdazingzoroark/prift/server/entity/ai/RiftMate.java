package anightdazingzoroark.prift.server.entity.ai;

import anightdazingzoroark.prift.api.creature.Breeding;
import anightdazingzoroark.prift.api.creature.RiftCreatureEnums;
import anightdazingzoroark.prift.server.entity.creature.RiftCreature;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.item.EntityXPOrb;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.stats.StatList;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.BabyEntitySpawnEvent;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class RiftMate extends EntityAIBase {
    @NotNull
    private final RiftCreature creature;
    @Nullable
    private RiftCreature mate;
    private int ticks;

    public RiftMate(@NotNull RiftCreature creature) {
        this.creature = creature;
        this.setMutexBits(3);
    }

    @Override
    public boolean shouldExecute() {
        if (!this.creature.isInLove()) return false;
        double nearest = Double.MAX_VALUE;
        this.mate = null;
        for (RiftCreature candidate : this.creature.world.getEntitiesWithinAABB(RiftCreature.class,
                this.creature.getEntityBoundingBox().grow(8D))) {
            double distance = this.creature.getDistanceSq(candidate);
            if (distance < nearest && this.creature.canMateWith(candidate)) {
                this.mate = candidate;
                nearest = distance;
            }
        }
        return this.mate != null;
    }

    @Override
    public boolean shouldContinueExecuting() {
        return this.ticks < 60 && this.mate != null && this.creature.canMateWith(this.mate);
    }

    @Override
    public void resetTask() {
        this.mate = null;
        this.ticks = 0;
        this.creature.getNavigator().clearPath();
    }

    @Override
    public void updateTask() {
        if (this.mate == null || !this.creature.canMateWith(this.mate)) return;
        this.creature.getLookHelper().setLookPositionWithEntity(this.mate, 10f, this.creature.getVerticalFaceSpeed());
        if (this.ticks % 5 == 0) this.creature.getNavigator().tryMoveToEntityLiving(this.mate, 1D);
        if (++this.ticks < 20 || this.creature.getDistanceSq(this.mate) > 24D) return;

        World world = this.creature.world;
        Breeding breeding = this.creature.getCreatureType().getBreeding();
        if (breeding == null) return;
        EntityPlayer player = this.creature.getLoveCause();
        if (player == null) player = this.mate.getLoveCause();
        EntityAgeable child = this.creature.createChild(this.mate);
        this.creature.resetInLove();
        this.mate.resetInLove();
        this.creature.setGrowingAge(breeding.cooldownSeconds() * 20);
        this.mate.setGrowingAge(breeding.cooldownSeconds() * 20);

        if (breeding.method() == Breeding.Method.PREGNANCY) {
            this.creature.setPregnancyTicks(breeding.seconds() * 20);
            this.creature.setTameTargeting(RiftCreatureEnums.TameTargeting.PASSIVE);
            this.creature.getNavigator().clearPath();
        }
        else {
            BabyEntitySpawnEvent event = new BabyEntitySpawnEvent(this.creature, this.mate, child);
            if (MinecraftForge.EVENT_BUS.post(event) || event.getChild() == null) return;
            child = event.getChild();
            child.setLocationAndAngles(this.creature.posX, this.creature.posY, this.creature.posZ, 0f, 0f);
            if (!world.spawnEntity(child)) return;
            world.setEntityState(this.creature, (byte) 18);
        }
        if (player != null) player.addStat(StatList.ANIMALS_BRED);
        if (world.getGameRules().getBoolean("doMobLoot")) {
            world.spawnEntity(new EntityXPOrb(
                    world, this.creature.posX, this.creature.posY, this.creature.posZ,
                    this.creature.getRNG().nextInt(1, 8)
            ));
        }
    }
}

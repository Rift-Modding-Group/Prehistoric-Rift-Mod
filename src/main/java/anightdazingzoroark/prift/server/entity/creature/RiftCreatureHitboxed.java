package anightdazingzoroark.prift.server.entity.creature;

import anightdazingzoroark.riftlib.hitbox.HitboxBounds;
import anightdazingzoroark.prift.api.creature.ICreature;
import anightdazingzoroark.riftlib.hitbox.IMultiHitboxUser;
import anightdazingzoroark.riftlib.hitbox.MultiHitboxList;
import anightdazingzoroark.riftlib.hitbox.RiftLibCollisionHitbox;
import net.minecraft.entity.Entity;
import net.minecraft.util.DamageSource;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.block.material.Material;
import net.minecraft.world.World;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.Nullable;

import java.util.Map;
import java.util.function.Consumer;
import java.util.function.BiFunction;

/**
 * Any creature that has hitboxes must extend this class
 * */
public class RiftCreatureHitboxed extends RiftCreature implements IMultiHitboxUser<RiftCreatureHitboxed> {
    @NotNull
    private MultiHitboxList<RiftCreatureHitboxed> multiHitboxList;
    @Nullable
    private AxisAlignedBB checkedBody;
    private boolean bodyInLiquid;

    public RiftCreatureHitboxed(World worldIn) {
        this(worldIn, RiftCreatureRegistry.PLACEHOLDER_CREATURE);
    }

    public RiftCreatureHitboxed(World worldIn, String creatureName) {
        super(worldIn, creatureName);
        this.multiHitboxList = new MultiHitboxList<>(this, this.getAnimationData());
    }

    @Override
    protected void onCreatureTypeChanged() {
        this.multiHitboxList = new MultiHitboxList<>(this, this.getAnimationData());
    }

    /**
     * hitboxed creatures use their main body hitbox
     * */
    @Override
    public boolean bodyTouchingLiquid() {
        if (this.multiHitboxList == null || !this.multiHitboxList.hasCollisionHitboxByName("body")) return super.bodyTouchingLiquid();
        RiftLibCollisionHitbox<RiftCreatureHitboxed> bodyHitbox = this.multiHitboxList.getCollisionHitboxByName("body");
        AxisAlignedBB body = bodyHitbox.getEntityBoundingBox();
        // A new bounds instance is published for each pose, even if the body has stayed still.
        if (this.checkedBody != body) {
            this.checkedBody = body;
            this.bodyInLiquid = this.world.isMaterialInBB(body, Material.WATER) || this.world.isMaterialInBB(body, Material.LAVA);
        }
        return this.bodyInLiquid;
    }

    @Override
    public boolean hasCollisionHitboxes() {
        return true;
    }

    @Override
    public void createOffenseHitboxesByTag(@NotNull String tagName, int lifetime) {
        this.multiHitboxList.createOffenseHitboxesByTag(tagName, lifetime);
    }

    @Override
    public void createOffenseHitboxesByTag(@NotNull String tagName, int lifetime, @Nullable Consumer<Entity> entityHitEffect) {
        this.multiHitboxList.createOffenseHitboxesByTag(tagName, lifetime, entityHitEffect);
    }

    //-----methods from IMultiHitboxUser start here-----
    @Override
    @NotNull
    public RiftCreatureHitboxed getMultiHitboxUser() {
        return this;
    }

    @Override
    @NotNull
    public MultiHitboxList<RiftCreatureHitboxed> getMultiHitboxList() {
        return this.multiHitboxList;
    }

    @Override
    public void attackEntityWithHitbox(@NotNull Entity entity) {
        this.attackEntityWithMove(entity);
    }

    @Override
    public float hitboxDamageMultiplier(RiftLibCollisionHitbox<RiftCreatureHitboxed> collisionHitbox, DamageSource source) {
        Map<String, BiFunction<ICreature, DamageSource, Double>> hitboxHitInfo = this.getCreatureType().getHitboxInformation();
        if (hitboxHitInfo == null) return 1f;
        for (Map.Entry<String, BiFunction<ICreature, DamageSource, Double>> hitEntry : hitboxHitInfo.entrySet()) {
            if (!collisionHitbox.hasHitboxTag(hitEntry.getKey())) continue;
            return hitEntry.getValue().apply(this, source).floatValue();
        }
        return 1f;
    }

    @Override
    @NotNull
    public AxisAlignedBB getCombatBounds() {
        return HitboxBounds.of(this);
    }
}

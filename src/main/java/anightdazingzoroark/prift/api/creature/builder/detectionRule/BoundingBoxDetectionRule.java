package anightdazingzoroark.prift.api.creature.builder.detectionRule;

import anightdazingzoroark.prift.api.creature.ICreature;
import net.minecraft.entity.EntityLivingBase;
import org.jetbrains.annotations.NotNull;
import net.minecraft.util.math.AxisAlignedBB;

public class BoundingBoxDetectionRule extends DetectionRule {
    @NotNull
    private final String boundingBoxName;
    private final boolean useTagName;

    public BoundingBoxDetectionRule(@NotNull String boundingBoxName) {
        this(boundingBoxName, false);
    }

    public BoundingBoxDetectionRule(@NotNull String boundingBoxName, boolean useTagName) {
        this.boundingBoxName = boundingBoxName;
        this.useTagName = useTagName;
    }

    @NotNull
    public String getBoundingBoxName() {
        return this.boundingBoxName;
    }

    public boolean getUseTagName() {
        return this.useTagName;
    }

    @Override
    public boolean targetWithinRange(@NotNull ICreature user, @NotNull EntityLivingBase target) {
        for (AxisAlignedBB bounds : AnimatedHitboxDetectionRule.getTargetBounds(target)) {
            if (this.useTagName) {
                if (user.aabbIntersectsBoundingBoxTag(bounds, this.boundingBoxName)) return true;
            }
            else if (user.aabbIntersectsBoundingBox(bounds, this.boundingBoxName)) return true;
        }
        return false;
    }
}

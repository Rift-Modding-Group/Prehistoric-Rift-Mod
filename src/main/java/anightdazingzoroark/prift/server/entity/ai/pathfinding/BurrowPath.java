package anightdazingzoroark.prift.server.entity.ai.pathfinding;

import anightdazingzoroark.prift.api.util.MathUtil;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.Vec3d;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/** A swept, body-sized dive, underground approach, and emergence route. */
public record BurrowPath(@NotNull List<Vec3d> positions) {
    public BurrowPath {
        positions = List.copyOf(positions);
    }

    @Nullable
    public static BurrowPath create(@NotNull Vec3d origin, @NotNull Vec3d destination, double width, double height,
                                   @NotNull Predicate<AxisAlignedBB> passage, @NotNull Predicate<AxisAlignedBB> underground) {
        if (origin.squareDistanceTo(destination) > 256D || width <= 0D || height <= 0D) return null;
        double depth = Math.max(1.5D, height + 0.5D);
        double undergroundY = Math.min(origin.y, destination.y) - depth;
        List<Vec3d> corners = List.of(origin, new Vec3d(origin.x, undergroundY, origin.z),
                new Vec3d(destination.x, undergroundY, destination.z), destination);
        List<Vec3d> positions = new ArrayList<>();
        positions.add(origin);
        for (int leg = 0; leg < 3; leg++) {
            Vec3d start = corners.get(leg);
            Vec3d end = corners.get(leg + 1);
            int samples = Math.max(1, (int) Math.ceil(start.distanceTo(end) / 0.2D));
            for (int sample = 1; sample <= samples; sample++) {
                Vec3d position = new Vec3d(
                        MathUtil.slopeResult(sample, true, 0, samples, start.x, end.x),
                        MathUtil.slopeResult(sample, true, 0, samples, start.y, end.y),
                        MathUtil.slopeResult(sample, true, 0, samples, start.z, end.z));
                // The swept union also checks corners crossed between successive samples.
                AxisAlignedBB bounds = boundsAt(position, width, height)
                        .union(boundsAt(positions.getLast(), width, height));
                if (!passage.test(bounds) || leg == 1 && !underground.test(bounds)) return null;
                positions.add(position);
            }
        }
        return new BurrowPath(positions);
    }

    @NotNull
    public static AxisAlignedBB boundsAt(@NotNull Vec3d position, double width, double height) {
        return new AxisAlignedBB(position.x - width / 2D, position.y, position.z - width / 2D,
                position.x + width / 2D, position.y + height, position.z + width / 2D);
    }
}

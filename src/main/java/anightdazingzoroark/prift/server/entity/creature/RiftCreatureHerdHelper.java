package anightdazingzoroark.prift.server.entity.creature;

import anightdazingzoroark.prift.api.creature.builder.RiftCreatureBuilder;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;

/**
 * everything relating to herding is done here
 */
public class RiftCreatureHerdHelper {
    private static final double HERD_DISCOVERY_RANGE = 12D;
    private static final double MAXIMUM_JOIN_DISTANCE_SQ = HERD_DISCOVERY_RANGE * HERD_DISCOVERY_RANGE;
    private static final double MAXIMUM_LEADER_DISTANCE_SQ = 16D * 16D;
    private static final double MAXIMUM_RETREAT_LEADER_DISTANCE_SQ = 32D * 32D;
    private static final double FORMATION_DIRECTION_UPDATE_DISTANCE_SQ = 1D;
    private static final double MINIMUM_FORMATION_SPACING = 2D;
    private static final double FORMATION_MEMBER_PADDING = 2D;
    private static final int HERD_DISCOVERY_INTERVAL = 20;

    @NotNull
    private HerdState state;
    private double backwardOffset;
    private double lateralOffset;
    private double formationDistance;
    private long lastDiscoveryTime = Long.MIN_VALUE;

    public RiftCreatureHerdHelper(@NotNull RiftCreature initialMember) {
        this.state = new HerdState(initialMember);
    }

    public void onUpdate() {
        HerdState updatingState = this.state;
        long worldTime = updatingState.world.getTotalWorldTime();
        if (updatingState.lastUpdateTime == worldTime) return;
        updatingState.lastUpdateTime = worldTime;
        this.validateMembers(updatingState);
        if (updatingState.leader == null) return;

        // Membership changes replace the ordered list, so this snapshot is safe across splits and merges.
        List<RiftCreature> memberSnapshot = updatingState.rankedMembers;
        if (memberSnapshot.size() > 1) {
            this.updateFormationDirection(updatingState, updatingState.leader);
            double minimumLimitSq = updatingState.retreating
                    ? MAXIMUM_RETREAT_LEADER_DISTANCE_SQ : MAXIMUM_LEADER_DISTANCE_SQ;
            for (RiftCreature member : memberSnapshot) {
                if (member == updatingState.leader) continue;
                double distanceSq = member.getDistanceSq(updatingState.leader);
                if (distanceSq <= minimumLimitSq) continue;

                RiftCreatureHerdHelper follower = member.getHerd();
                if (follower == null || follower.state != updatingState) continue;
                double limit = follower.formationDistance + Math.max(4D, member.width + 2D);
                if (distanceSq > limit * limit) this.removeMember(updatingState, member);
            }
        }

        if (updatingState.retreating) return;
        for (RiftCreature member : memberSnapshot) {
            if (Math.floorMod(worldTime + member.getEntityId(), (long) HERD_DISCOVERY_INTERVAL) != 0L) continue;
            if (!member.getIdleAiRate().allowsTick(worldTime, member.getEntityId(), HERD_DISCOVERY_INTERVAL)) continue;
            RiftCreatureHerdHelper memberHerd = member.getHerd();
            if (memberHerd == null || memberHerd.state != updatingState || memberHerd.lastDiscoveryTime == worldTime) continue;
            memberHerd.lastDiscoveryTime = worldTime;
            List<RiftCreature> nearbyCreatures = updatingState.world.getEntitiesWithinAABB(
                    RiftCreature.class,
                    member.getEntityBoundingBox().grow(HERD_DISCOVERY_RANGE),
                    candidate -> candidate != null
                            && candidate.getCreatureType() == updatingState.creatureType
                            && !updatingState.members.contains(candidate)
                            && candidate.isAddedToWorld()
                            && candidate.isEntityAlive()
                            && member.getDistanceSq(candidate) <= MAXIMUM_JOIN_DISTANCE_SQ
                            && candidate.canDoHerding()
            );
            if (nearbyCreatures.size() > 1) nearbyCreatures.sort((first, second) -> this.compareLeadership(second, first));
            for (RiftCreature nearbyCreature : nearbyCreatures) member.mergeHerdWith(nearbyCreature);
        }
    }

    /**
     * Moves as many high-ranking members as capacity allows into the herd whose
     * leader wins the combined leadership comparison.
     */
    public void mergeWith(@NotNull RiftCreatureHerdHelper otherHerd) {
        HerdState firstState = this.state;
        HerdState secondState = otherHerd.state;
        if (firstState == secondState) return;

        this.validateMembers(firstState);
        this.validateMembers(secondState);
        firstState = this.state;
        secondState = otherHerd.state;
        if (firstState == secondState || firstState.leader == null || secondState.leader == null
                || firstState.world != secondState.world
                || firstState.creatureType != secondState.creatureType
                || firstState.retreating || secondState.retreating
        ) {
            return;
        }

        HerdState receivingState;
        HerdState donatingState;
        if (this.compareLeadership(firstState.leader, secondState.leader) >= 0) {
            receivingState = firstState;
            donatingState = secondState;
        }
        else {
            receivingState = secondState;
            donatingState = firstState;
        }

        int availableSlots = receivingState.maximumSize - receivingState.members.size();
        if (availableSlots <= 0) return;

        RiftCreature receivingLeader = receivingState.leader;
        int transferredMembers = 0;
        for (RiftCreature member : donatingState.rankedMembers) {
            if (transferredMembers >= availableSlots) break;
            if (member.getDistanceSq(receivingLeader) > MAXIMUM_JOIN_DISTANCE_SQ) continue;

            RiftCreatureHerdHelper memberHerd = member.getHerd();
            if (memberHerd == null || memberHerd.state != donatingState || !donatingState.members.remove(member)) continue;

            receivingState.members.add(member);
            memberHerd.state = receivingState;
            transferredMembers++;
        }

        if (transferredMembers == 0) return;
        this.updateLeadership(receivingState);
        this.updateLeadership(donatingState);
    }

    public void removeMember(@NotNull RiftCreature member) {
        this.removeMember(this.state, member);
    }

    @Nullable
    public RiftCreature getLeader() {
        return this.state.leader;
    }

    public int getSize() {
        return this.state.members.size();
    }

    @NotNull
    public Set<RiftCreature> getMembers() {
        return this.state.memberView;
    }

    public boolean isRetreating() {
        return this.state.retreating;
    }

    @Nullable
    public Vec3d getRetreatThreatPosition() {
        return this.state.retreatThreatPosition;
    }

    @Nullable
    public Vec3d getRetreatOriginPosition() {
        return this.state.retreatOriginPosition;
    }

    @Nullable
    public Vec3d getRetreatDestination() {
        return this.state.retreatDestination;
    }

    public void beginRetreat(@NotNull RiftCreature source, @NotNull Vec3d threatPosition) {
        HerdState currentState = this.state;
        if (source != currentState.leader || !currentState.members.contains(source) || currentState.retreating) return;

        currentState.retreating = true;
        currentState.retreatThreatPosition = threatPosition;
        currentState.retreatOriginPosition = source.getPositionVector();
        currentState.retreatDestination = null;
        this.setAllAttackTargets(currentState, null);
    }

    public void setRetreatDestination(@NotNull RiftCreature source, @NotNull Vec3d destination) {
        HerdState currentState = this.state;
        if (source == currentState.leader && currentState.retreating) currentState.retreatDestination = destination;
    }

    public void clearRetreatDestination(@NotNull RiftCreature source) {
        HerdState currentState = this.state;
        if (source == currentState.leader && currentState.retreating) currentState.retreatDestination = null;
    }

    public void finishRetreat(@NotNull RiftCreature source) {
        HerdState currentState = this.state;
        if (source != currentState.leader || !currentState.retreating) return;

        currentState.retreating = false;
        currentState.retreatThreatPosition = null;
        currentState.retreatOriginPosition = null;
        currentState.retreatDestination = null;
        this.setAllAttackTargets(currentState, null);
    }

    public boolean isAssembledForRetreat() {
        HerdState currentState = this.state;
        RiftCreature currentLeader = currentState.leader;
        if (currentLeader == null) return true;

        for (RiftCreature member : currentState.members) {
            if (member != currentLeader && member.getDistanceSq(currentLeader) > MAXIMUM_LEADER_DISTANCE_SQ) return false;
        }
        return true;
    }

    /**
     * Returns this member's width-scaled position in the rows trailing the leader.
     */
    @Nullable
    public Vec3d getFollowPosition(@NotNull RiftCreature member) {
        HerdState currentState = this.state;
        RiftCreature currentLeader = currentState.leader;
        RiftCreatureHerdHelper memberHerd = member.getHerd();
        if (currentLeader == null || member == currentLeader || memberHerd == null
                || memberHerd.state != currentState || !currentState.members.contains(member)
        ) {
            return null;
        }

        this.updateFormationDirection(currentState, currentLeader);
        return new Vec3d(
                currentLeader.posX + currentState.sinYaw * memberHerd.backwardOffset + currentState.cosYaw * memberHerd.lateralOffset,
                currentLeader.posY,
                currentLeader.posZ - currentState.cosYaw * memberHerd.backwardOffset + currentState.sinYaw * memberHerd.lateralOffset
        );
    }

    private void updateFormationDirection(@NotNull HerdState herd, @NotNull RiftCreature leader) {
        if (herd.formationLeader != leader) {
            herd.formationLeader = leader;
            double yaw = Math.toRadians(leader.rotationYaw);
            herd.sinYaw = Math.sin(yaw);
            herd.cosYaw = Math.cos(yaw);
        }
        else {
            double dx = leader.posX - herd.formationLeaderX;
            double dz = leader.posZ - herd.formationLeaderZ;
            double distanceSq = dx * dx + dz * dz;
            if (distanceSq < FORMATION_DIRECTION_UPDATE_DISTANCE_SQ) return;
            double distance = Math.sqrt(distanceSq);
            herd.sinYaw = -dx / distance;
            herd.cosYaw = dz / distance;
        }
        herd.formationLeaderX = leader.posX;
        herd.formationLeaderZ = leader.posZ;
    }

    public boolean contains(@Nullable RiftCreature creature) {
        if (creature == null) return false;

        RiftCreatureHerdHelper creatureHerd = creature.getHerd();
        return creatureHerd != null && creatureHerd.state == this.state && this.state.members.contains(creature);
    }

    /**
     * Propagates a target chosen by the current leader.
     */
    public void updateLeaderTarget(@NotNull RiftCreature source, @Nullable EntityLivingBase target) {
        HerdState currentState = this.state;
        if (currentState.settingAttackTargets || source != currentState.leader || !currentState.members.contains(source)) return;

        this.setAllAttackTargets(currentState, target);
    }

    /**
     * The attacked member is allowed to make the entire herd retaliate.
     */
    public void retaliate(@NotNull RiftCreature attackedMember, @Nullable EntityLivingBase attacker) {
        HerdState currentState = this.state;
        if (!this.contains(attackedMember) || attacker == null || !attacker.isEntityAlive()) return;
        if (attacker instanceof RiftCreature attackerCreature && this.contains(attackerCreature)) return;

        this.setAllAttackTargets(currentState, attacker);
    }

    private void validateMembers(@NotNull HerdState validatingState) {
        Iterator<RiftCreature> memberIterator = validatingState.members.iterator();
        while (memberIterator.hasNext()) {
            RiftCreature member = memberIterator.next();
            RiftCreatureHerdHelper memberHerd = member.getHerd();
            if (memberHerd != null && memberHerd.state == validatingState
                    && member.world == validatingState.world && member.isAddedToWorld()
                    && member.isEntityAlive() && member.canDoHerding()
                    && member.getCreatureType() == validatingState.creatureType
            ) {
                continue;
            }

            memberIterator.remove();
            if (memberHerd != null && memberHerd.state == validatingState) {
                memberHerd.state = new HerdState(member);
            }
        }
        this.updateLeadership(validatingState);
    }

    private void removeMember(@NotNull HerdState previousState, @NotNull RiftCreature member) {
        RiftCreatureHerdHelper memberHerd = member.getHerd();
        if (memberHerd == null || memberHerd.state != previousState || !previousState.members.remove(member)) return;

        memberHerd.state = new HerdState(member);
        this.updateLeadership(previousState);
    }

    /**
     * A positive result means the first creature is the better leader.
     */
    private int compareLeadership(@NotNull RiftCreature first, @NotNull RiftCreature second) {
        int levelComparison = Integer.compare(first.getLevel(), second.getLevel());
        if (levelComparison != 0) return levelComparison;
        return Integer.compare(first.getEntityId(), second.getEntityId());
    }

    private void updateLeadership(@NotNull HerdState updatedState) {
        if (updatedState.members.isEmpty()) {
            updatedState.leader = null;
            updatedState.rankedMembers = List.of();
            return;
        }

        // Each membership operation only adds or only removes members. A level change
        // can also reorder an otherwise unchanged herd.
        boolean reorder = updatedState.rankedMembers.size() != updatedState.members.size();
        if (!reorder) {
            for (int i = 1; i < updatedState.rankedMembers.size(); i++) {
                if (this.compareLeadership(updatedState.rankedMembers.get(i - 1), updatedState.rankedMembers.get(i)) < 0) {
                    reorder = true;
                    break;
                }
            }
        }
        if (reorder) {
            List<RiftCreature> ranked = new ArrayList<>(updatedState.members);
            ranked.sort((first, second) -> this.compareLeadership(second, first));
            updatedState.rankedMembers = ranked;
            updatedState.leader = ranked.getFirst();
            if (updatedState.formationLeader != updatedState.leader) updatedState.formationLeader = null;
        }

        if (updatedState.members.size() > 1) {
            double maximumWidth = 0D;
            for (RiftCreature member : updatedState.members) maximumWidth = Math.max(maximumWidth, member.width);
            double spacing = Math.max(MINIMUM_FORMATION_SPACING, maximumWidth + FORMATION_MEMBER_PADDING);
            if (reorder || updatedState.spacing != spacing) {
                updatedState.spacing = spacing;
                // Formation slots follow entity ID order, independent of leadership rank.
                List<RiftCreature> followers = new ArrayList<>(updatedState.members);
                followers.remove(updatedState.leader);
                followers.sort(Comparator.comparingInt(RiftCreature::getEntityId));
                int start = 0;
                for (int row = 1; start < followers.size(); row++) {
                    int count = Math.min(row + 1, followers.size() - start);
                    for (int index = 0; index < count; index++) {
                        RiftCreatureHerdHelper follower = followers.get(start + index).getHerd();
                        if (follower == null || follower.state != updatedState) continue;
                        follower.backwardOffset = row * spacing;
                        follower.lateralOffset = (index - (count - 1) * 0.5D) * spacing;
                        follower.formationDistance = Math.hypot(follower.backwardOffset, follower.lateralOffset);
                    }
                    start += count;
                }
            }
        }
        this.setAllAttackTargets(updatedState, updatedState.leader.getAttackTarget());
    }

    private void setAllAttackTargets(@NotNull HerdState targetState, @Nullable EntityLivingBase target) {
        EntityLivingBase resolvedTarget = !targetState.retreating && target != null && target.world == targetState.world
                && target.isAddedToWorld() && target.isEntityAlive()
                && (!(target instanceof RiftCreature targetCreature) || !targetState.members.contains(targetCreature))
                ? target : null;

        targetState.settingAttackTargets = true;
        for (RiftCreature member : targetState.members) {
            if (member.getAttackTarget() != resolvedTarget) member.setAttackTarget(resolvedTarget);
        }
        targetState.settingAttackTargets = false;
    }

    private static class HerdState {
        @NotNull
        private final World world;
        @NotNull
        private final RiftCreatureBuilder creatureType;
        private final int maximumSize;
        @NotNull
        private final Set<RiftCreature> members = new HashSet<>();
        @NotNull
        private final Set<RiftCreature> memberView = Collections.unmodifiableSet(this.members);
        @NotNull
        private List<RiftCreature> rankedMembers;
        private double spacing;
        @Nullable
        private RiftCreature leader;
        @Nullable
        private RiftCreature formationLeader;
        private double formationLeaderX;
        private double formationLeaderZ;
        private double sinYaw;
        private double cosYaw;
        private long lastUpdateTime = Long.MIN_VALUE;
        private boolean settingAttackTargets;
        private boolean retreating;
        @Nullable
        private Vec3d retreatThreatPosition;
        @Nullable
        private Vec3d retreatOriginPosition;
        @Nullable
        private Vec3d retreatDestination;

        private HerdState(@NotNull RiftCreature initialMember) {
            this.world = initialMember.world;
            this.creatureType = initialMember.getCreatureType();
            this.maximumSize = initialMember.getPhaseConfiguration().getMaxHerdSize();
            this.members.add(initialMember);
            this.rankedMembers = List.of(initialMember);
            this.leader = initialMember;
        }
    }
}

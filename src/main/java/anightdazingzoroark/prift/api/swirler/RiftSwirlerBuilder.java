package anightdazingzoroark.prift.api.swirler;

import anightdazingzoroark.riftlib.particle.ParticleBuilder;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Configuration shared by moving and stationary particle swirlers.
 * */
public class RiftSwirlerBuilder {
    private double speed = 0.8D;
    private double maximumDistance = 16D;
    private double radius = 3D;
    private float height = 16f;
    private float collisionWidth = 1f;
    private float collisionHeight = 1f;
    private int lifetime = 81;
    private int emissionTicks = 15;
    private boolean fireEffects;
    private boolean breaksBlocks = true;
    private int count = 1;
    private boolean spawnAtTarget;
    private boolean vortex;
    private double vortexPullRadius = 6D;
    private double vortexPullVerticalRange = 1D;
    @NotNull
    private String loopingSound = "generic_wind.use_loop";
    @NotNull
    private List<ParticleBuilder> particles = List.of();

    @NotNull
    public RiftSwirlerBuilder setSpeed(double speed) {
        if (speed < 0D) throw new IllegalArgumentException("Invalid swirler speed: " + speed);
        this.speed = speed;
        return this;
    }

    public double getSpeed() {
        return this.speed;
    }

    @NotNull
    public RiftSwirlerBuilder setMaximumDistance(double maximumDistance) {
        if (maximumDistance <= 0D) throw new IllegalArgumentException("Invalid swirler maximumDistance: " + maximumDistance);
        this.maximumDistance = maximumDistance;
        return this;
    }

    public double getMaximumDistance() {
        return this.maximumDistance;
    }

    @NotNull
    public RiftSwirlerBuilder setRadius(double radius) {
        if (radius <= 0D) throw new IllegalArgumentException("Invalid swirler radius: " + radius);
        this.radius = radius;
        return this;
    }

    public double getRadius() {
        return this.radius;
    }

    @NotNull
    public RiftSwirlerBuilder setHeight(float height) {
        if (height <= 0f) throw new IllegalArgumentException("Invalid swirler height: " + height);
        this.height = height;
        return this;
    }

    public float getHeight() {
        return this.height;
    }

    @NotNull
    public RiftSwirlerBuilder setCollisionWidth(float collisionWidth) {
        if (collisionWidth <= 0f) throw new IllegalArgumentException("Invalid swirler collisionWidth: " + collisionWidth);
        this.collisionWidth = collisionWidth;
        return this;
    }

    public float getCollisionWidth() {
        return this.collisionWidth;
    }

    @NotNull
    public RiftSwirlerBuilder setCollisionHeight(float collisionHeight) {
        if (collisionHeight <= 0f) throw new IllegalArgumentException("Invalid swirler collisionHeight: " + collisionHeight);
        this.collisionHeight = collisionHeight;
        return this;
    }

    public float getCollisionHeight() {
        return this.collisionHeight;
    }

    @NotNull
    public RiftSwirlerBuilder setLifetime(int lifetime) {
        if (lifetime < 1) throw new IllegalArgumentException("Invalid swirler lifetime: " + lifetime);
        this.lifetime = lifetime;
        return this;
    }

    public int getLifetime() {
        return this.lifetime;
    }

    @NotNull
    public RiftSwirlerBuilder setEmissionTicks(int emissionTicks) {
        if (emissionTicks < 1) throw new IllegalArgumentException("Invalid swirler emissionTicks: " + emissionTicks);
        this.emissionTicks = emissionTicks;
        return this;
    }

    public int getEmissionTicks() {
        return this.emissionTicks;
    }

    @NotNull
    public RiftSwirlerBuilder setFireEffects(boolean fireEffects) {
        this.fireEffects = fireEffects;
        return this;
    }

    public boolean getFireEffects() {
        return this.fireEffects;
    }

    @NotNull
    public RiftSwirlerBuilder setBreaksBlocks(boolean breaksBlocks) {
        this.breaksBlocks = breaksBlocks;
        return this;
    }

    public boolean getBreaksBlocks() {
        return this.breaksBlocks;
    }

    @NotNull
    public RiftSwirlerBuilder setCount(int count) {
        if (count < 1) throw new IllegalArgumentException("Invalid swirler count: " + count);
        this.count = count;
        return this;
    }

    public int getCount() {
        return this.count;
    }

    @NotNull
    public RiftSwirlerBuilder setSpawnAtTarget(boolean spawnAtTarget) {
        this.spawnAtTarget = spawnAtTarget;
        return this;
    }

    public boolean getSpawnAtTarget() {
        return this.spawnAtTarget;
    }

    @NotNull
    public RiftSwirlerBuilder setVortex(boolean vortex) {
        this.vortex = vortex;
        return this;
    }

    public boolean getVortex() {
        return this.vortex;
    }

    @NotNull
    public RiftSwirlerBuilder setVortexPullRange(double radius, double verticalRange) {
        if (radius <= 0D || verticalRange < 0D) throw new IllegalArgumentException("Invalid vortex pull range");
        this.vortexPullRadius = radius;
        this.vortexPullVerticalRange = verticalRange;
        return this;
    }

    public double getVortexPullRadius() {
        return this.vortexPullRadius;
    }

    public double getVortexPullVerticalRange() {
        return this.vortexPullVerticalRange;
    }

    @NotNull
    public RiftSwirlerBuilder setLoopingSound(@NotNull String loopingSound) {
        this.loopingSound = loopingSound;
        return this;
    }

    @NotNull
    public String getLoopingSound() {
        return this.loopingSound;
    }

    @NotNull
    public RiftSwirlerBuilder setParticles(@NotNull ParticleBuilder... particles) {
        this.particles = List.of(particles);
        return this;
    }

    @NotNull
    public List<ParticleBuilder> getParticles() {
        return this.particles;
    }
}

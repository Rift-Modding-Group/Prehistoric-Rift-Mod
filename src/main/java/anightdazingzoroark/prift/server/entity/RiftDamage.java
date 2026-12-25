package anightdazingzoroark.prift.server.entity;

import anightdazingzoroark.prift.api.creature.Element;
import net.minecraft.entity.Entity;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EntityDamageSource;
import net.minecraft.util.EntityDamageSourceIndirect;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * All custom damage sources are defined here
 * */
public class RiftDamage {
    public static DamageSource RIFT_BLEED = new DamageSource("prift_bleed").setDamageBypassesArmor();
    public static DamageSource RIFT_RECOIL = new DamageSource("prift_recoil").setDamageBypassesArmor().setDamageIsAbsolute();
    public static DamageSource RIFT_SELF_DESTRUCT = new DamageSource("prift_self_destruct")
            .setDamageBypassesArmor().setDamageIsAbsolute().setDamageAllowedInCreativeMode();

    public static RiftElementDamageSource getElementDamageSource(
            @NotNull String damageType, @NotNull Entity immediateSource,
            @Nullable Entity trueSource, @NotNull Element element
    ) {
        return getElementDamageSource(damageType, immediateSource, trueSource, element, false);
    }

    public static RiftElementDamageSource getElementDamageSource(
            @NotNull String damageType, @NotNull Entity immediateSource,
            @Nullable Entity trueSource, @NotNull Element element, boolean makesContact
    ) {
        return new RiftElementDamageSource(damageType, immediateSource, trueSource, element, makesContact);
    }

    public static class CometDamageSource extends EntityDamageSource {
        public CometDamageSource(@NotNull Entity attacker) {
            super("mob", attacker);
            this.setDamageBypassesArmor();
            this.setDamageIsAbsolute();
            // Vanilla uses this flag to skip totems. The impact filters out creative and spectator players.
            this.setDamageAllowedInCreativeMode();
        }

        @Override
        public boolean isDifficultyScaled() {
            return false;
        }
    }

    public static class RiftElementDamageSource extends EntityDamageSourceIndirect {
        @NotNull
        public final Element element;
        public final boolean makesContact;

        private RiftElementDamageSource(
                @NotNull String damageType, @NotNull Entity immediateSource,
                @Nullable Entity trueSource, @NotNull Element element, boolean makesContact
        ) {
            super(damageType, immediateSource, trueSource);
            this.element = element;
            this.makesContact = makesContact;
            if (element == Element.FIRE) this.setFireDamage();
        }
    }
}

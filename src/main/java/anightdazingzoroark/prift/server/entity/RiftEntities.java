package anightdazingzoroark.prift.server.entity;

import anightdazingzoroark.prift.RiftInitialize;
import anightdazingzoroark.prift.server.entity.creature.RiftCreature;
import anightdazingzoroark.prift.server.entity.creature.RiftCreatureHitboxed;
import anightdazingzoroark.prift.server.entity.creature.RiftCreatureRegistry;
import anightdazingzoroark.prift.server.entity.projectile.RiftProjectile;
import anightdazingzoroark.prift.server.entity.largeWeapon.RiftCannon;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.registry.EntityEntry;
import net.minecraftforge.fml.common.registry.EntityEntryBuilder;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import org.jetbrains.annotations.NotNull;

public class RiftEntities {
    //builder friendly implementation of entity registry
    public static void registerEntities() {
        for (String creatureName : RiftCreatureRegistry.getCreatureNames()) {
            ResourceLocation registryName = new ResourceLocation(RiftInitialize.MODID, creatureName);
            ForgeRegistries.ENTITIES.register(new CreatureTypeEntry(creatureName).setRegistryName(registryName));
        }

        //---internals---
        ResourceLocation creatureRegistryName = new ResourceLocation(RiftInitialize.MODID, "internal/creature");
        ForgeRegistries.ENTITIES.register(EntityEntryBuilder.<RiftCreature>create()
                .entity(RiftCreature.class)
                .factory(RiftCreature::new)
                .id(creatureRegistryName, 0)
                .name("rift_creature")
                .tracker(64, 1, true)
                .build()
        );

        ResourceLocation hitboxedCreatureRegistryName = new ResourceLocation(RiftInitialize.MODID, "internal/creature_hitboxed");
        ForgeRegistries.ENTITIES.register(EntityEntryBuilder.<RiftCreatureHitboxed>create()
                .entity(RiftCreatureHitboxed.class)
                .factory(RiftCreatureHitboxed::new)
                .id(hitboxedCreatureRegistryName, 1)
                .name("rift_creature_hitboxed")
                .tracker(64, 1, true)
                .build()
        );

        ResourceLocation projectileRegistryName = new ResourceLocation(RiftInitialize.MODID, "internal/projectile");
        ForgeRegistries.ENTITIES.register(EntityEntryBuilder.<RiftProjectile>create()
                .entity(RiftProjectile.class)
                .factory(RiftProjectile::new)
                .id(projectileRegistryName, 2)
                .name("rift_projectile")
                .tracker(64, 1, true)
                .build()
        );

        //---others---
        ForgeRegistries.ENTITIES.register(EntityEntryBuilder.<RiftMagmaStorm>create()
                .entity(RiftMagmaStorm.class)
                .factory(RiftMagmaStorm::new)
                .id(new ResourceLocation(RiftInitialize.MODID, "magma_storm"), 3)
                .name("magma_storm")
                .tracker(64, 1, true)
                .build());

        ForgeRegistries.ENTITIES.register(EntityEntryBuilder.<RiftVineCage>create()
                .entity(RiftVineCage.class)
                .factory(RiftVineCage::new)
                .id(new ResourceLocation(RiftInitialize.MODID, "vine_cage"), 4)
                .name("vine_cage")
                .tracker(64, 1, false)
                .build());

        ForgeRegistries.ENTITIES.register(EntityEntryBuilder.<RiftPetalStorm>create()
                .entity(RiftPetalStorm.class)
                .factory(RiftPetalStorm::new)
                .id(new ResourceLocation(RiftInitialize.MODID, "petal_storm"), 5)
                .name("petal_storm")
                .tracker(64, 1, false)
                .build());

        ForgeRegistries.ENTITIES.register(EntityEntryBuilder.<RiftCannon>create()
                .entity(RiftCannon.class)
                .factory(RiftCannon::new)
                .id(new ResourceLocation(RiftInitialize.MODID, "cannon"), 6)
                .name("cannon")
                .tracker(64, 1, true)
                .build());

        ForgeRegistries.ENTITIES.register(EntityEntryBuilder.<RiftTornado>create()
                .entity(RiftTornado.class)
                .factory(RiftTornado::new)
                .id(new ResourceLocation(RiftInitialize.MODID, "tornado"), 7)
                .name("tornado")
                .tracker(64, 1, true)
                .build());
    }

    private static class CreatureTypeEntry extends EntityEntry {
        @NotNull
        private final String creatureName;

        private CreatureTypeEntry(@NotNull String creatureName) {
            super(RiftCreatureRegistry.creatureUsesHitboxes(creatureName) ? RiftCreatureHitboxed.class : RiftCreature.class, creatureName);
            this.creatureName = creatureName;
        }

        @Override
        public RiftCreature newInstance(World world) {
            return RiftCreatureRegistry.createCreature(world, this.creatureName);
        }
    }
}

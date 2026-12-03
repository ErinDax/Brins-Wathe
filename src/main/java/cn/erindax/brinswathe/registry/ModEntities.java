package cn.erindax.brinswathe.registry;


import cn.erindax.brinswathe.BrinsWathe;
import cn.erindax.brinswathe.entity.IceBallEntity;
import cn.erindax.brinswathe.entity.MiniSpeakerEntity;
import cn.erindax.brinswathe.entity.TourStoneEntity;
import cn.erindax.brinswathe.entity.ZhuimuBoat;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

public final class ModEntities {
    public static final EntityType<ZhuimuBoat> ZHUIMU_BOAT = Registry.register(
        BuiltInRegistries.ENTITY_TYPE,
        ResourceLocation.fromNamespaceAndPath(BrinsWathe.MOD_ID, "zhuimu_boat"),
        EntityType.Builder.<ZhuimuBoat>of(ZhuimuBoat::new, MobCategory.MISC)
            .sized(1.375F, 0.5625F)
            .eyeHeight(0.5625F)
            .clientTrackingRange(10)
            .noSave()
            .noSummon()
            .build("zhuimu_boat")
    );

    public static final EntityType<IceBallEntity> ICE_BALL = Registry.register(
        BuiltInRegistries.ENTITY_TYPE,
        ResourceLocation.fromNamespaceAndPath(BrinsWathe.MOD_ID, "ice_ball"),
        EntityType.Builder.<IceBallEntity>of(IceBallEntity::new, MobCategory.MISC)
            .sized(0.25F, 0.25F)
            .clientTrackingRange(4)
            .updateInterval(10)
            .noSave()
            .noSummon()
            .build("ice_ball")
    );

    public static final EntityType<TourStoneEntity> TOUR_STONE = Registry.register(
        BuiltInRegistries.ENTITY_TYPE,
        ResourceLocation.fromNamespaceAndPath(BrinsWathe.MOD_ID, "tour_stone"),
        EntityType.Builder.<TourStoneEntity>of(TourStoneEntity::new, MobCategory.MISC)
            .sized(0.6F, 0.25F)
            .clientTrackingRange(8)
            .updateInterval(20)
            .noSave()
            .noSummon()
            .build("tour_stone")
    );
    public static final EntityType<MiniSpeakerEntity> MINI_SPEAKER = Registry.register(
        BuiltInRegistries.ENTITY_TYPE,
        ResourceLocation.fromNamespaceAndPath(BrinsWathe.MOD_ID, "mini_speaker"),
        EntityType.Builder.<MiniSpeakerEntity>of(MiniSpeakerEntity::new, MobCategory.MISC)
            .sized(0.5F, 0.5F)
            .clientTrackingRange(8)
            .updateInterval(20)
            .noSave()
            .noSummon()
            .build("mini_speaker")
    );
    private ModEntities() {
    }

    public static void init() {
    }
}

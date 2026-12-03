package cn.erindax.brinswathe.registry;


import cn.erindax.brinswathe.BrinsWathe;
import cn.erindax.brinswathe.item.BombItem;
import cn.erindax.brinswathe.item.BoneKnifeItem;
import cn.erindax.brinswathe.item.CameraMineItem;
import cn.erindax.brinswathe.item.IceBallItem;
import cn.erindax.brinswathe.item.IcedTeaItem;
import cn.erindax.brinswathe.item.MineItem;
import cn.erindax.brinswathe.item.MiniSpeakerItem;
import cn.erindax.brinswathe.item.WhipItem;
import cn.erindax.brinswathe.item.XueziItem;
import cn.erindax.brinswathe.item.ZhuimuBoatItem;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;

public final class ModItems {
    public static final Item BONE_KNIFE = Registry.register(
        BuiltInRegistries.ITEM,
        ResourceLocation.fromNamespaceAndPath(BrinsWathe.MOD_ID, "bone_knife"),
        new BoneKnifeItem(new Item.Properties().stacksTo(1))
    );

    public static final Item XUEZI = Registry.register(
        BuiltInRegistries.ITEM,
        ResourceLocation.fromNamespaceAndPath(BrinsWathe.MOD_ID, "xuezi"),
        new XueziItem(new Item.Properties().stacksTo(1))
    );

    public static final Item BOMB = Registry.register(
        BuiltInRegistries.ITEM,
        ResourceLocation.fromNamespaceAndPath(BrinsWathe.MOD_ID, "bomb"),
        new BombItem(new Item.Properties().stacksTo(1))
    );

    public static final Item MINE = Registry.register(
        BuiltInRegistries.ITEM,
        ResourceLocation.fromNamespaceAndPath(BrinsWathe.MOD_ID, "mine"),
        new MineItem(new Item.Properties().stacksTo(1))
    );

    public static final Item CAMERA_MINE = Registry.register(
        BuiltInRegistries.ITEM,
        ResourceLocation.fromNamespaceAndPath(BrinsWathe.MOD_ID, "camera_mine"),
        new CameraMineItem(new Item.Properties().stacksTo(1))
    );

    public static final Item WHIP = Registry.register(
        BuiltInRegistries.ITEM,
        ResourceLocation.fromNamespaceAndPath(BrinsWathe.MOD_ID, "whip"),
        new WhipItem(new Item.Properties().stacksTo(1))
    );

    public static final Item ICE_BALL = Registry.register(
        BuiltInRegistries.ITEM,
        ResourceLocation.fromNamespaceAndPath(BrinsWathe.MOD_ID, "ice_ball"),
        new IceBallItem(new Item.Properties().stacksTo(1))
    );

    public static final Item ICED_TEA = Registry.register(
        BuiltInRegistries.ITEM,
        ResourceLocation.fromNamespaceAndPath(BrinsWathe.MOD_ID, "iced_tea"),
        new IcedTeaItem(new Item.Properties().stacksTo(1))
    );

    public static final Item EXTRA_TRAP = Registry.register(
        BuiltInRegistries.ITEM,
        ResourceLocation.fromNamespaceAndPath(BrinsWathe.MOD_ID, "extra_trap"),
        new Item(new Item.Properties().stacksTo(1))
    );

    public static final Item ZHUIMU_BOAT = Registry.register(
        BuiltInRegistries.ITEM,
        ResourceLocation.fromNamespaceAndPath(BrinsWathe.MOD_ID, "zhuimu_boat"),
        new ZhuimuBoatItem(new Item.Properties().stacksTo(1))
    );

    public static final Item MINI_SPEAKER = Registry.register(
        BuiltInRegistries.ITEM,
        ResourceLocation.fromNamespaceAndPath(BrinsWathe.MOD_ID, "mini_speaker"),
        new MiniSpeakerItem(new Item.Properties().stacksTo(1))
    );
    public static final Item ZHUIMU_AXE = Registry.register(
        BuiltInRegistries.ITEM,
        ResourceLocation.fromNamespaceAndPath(BrinsWathe.MOD_ID, "zhuimu_axe"),
        new Item(new Item.Properties().stacksTo(1))
    );

    private ModItems() {
    }

    public static void init() {
    }
}

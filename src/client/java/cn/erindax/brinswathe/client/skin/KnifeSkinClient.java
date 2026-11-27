package cn.erindax.brinswathe.client.skin;


import cn.erindax.brinswathe.client.feature.PersonalSettingsClient;
import cn.erindax.brinswathe.skin.KnifeSkins;
import cn.erindax.brinswathe.BrinsWathe;
import cn.erindax.brinswathe.network.KnifeSkinListS2CPacket;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import dev.doctor4t.wathe.client.model.item.KnifeModelLoadingPlugin;
import dev.doctor4t.wathe.index.WatheSounds;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.PackRepository;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;

public final class KnifeSkinClient {
    private static final ModelResourceLocation FAKE_KNIFE_MODEL_ID = new ModelResourceLocation(
        ResourceLocation.fromNamespaceAndPath("noellesroles", "fake_knife"),
        "inventory"
    );
    private static final ModelResourceLocation REVOLVER_MODEL_ID = new ModelResourceLocation(
        ResourceLocation.fromNamespaceAndPath("wathe", "revolver"),
        "inventory"
    );

    private static final String PACK_ID = "file/" + KnifeSkins.PACK_NAME;
    private static volatile String loadedFingerprint;

    private KnifeSkinClient() {
    }

    public static void init() {
        try {
            Files.createDirectories(KnifeSkins.skinsDir());
            Files.createDirectories(KnifeSkins.gunSkinsDir());
            KnifeSkins.scanAndRegister();
            syncPack();
        } catch (IOException ignored) {
        }
        ResourceManagerHelper.get(PackType.CLIENT_RESOURCES).registerReloadListener(
            new SimpleSynchronousResourceReloadListener() {
                @Override
                public ResourceLocation getFabricId() {
                    return ResourceLocation.fromNamespaceAndPath(BrinsWathe.MOD_ID, "weapon_skin_pack");
                }

                @Override
                public void onResourceManagerReload(ResourceManager manager) {
                    boolean active = manager.listPacks().anyMatch(pack -> PACK_ID.equals(pack.packId()));
                    loadedFingerprint = active ? fingerprint() : null;
                }
            }
        );
        ModelLoadingPlugin.register(plugin -> {
            for (String name : KnifeSkins.extraModelSkinNames()) {
                plugin.addModels(modelId(name, false), modelId(name, true));
            }
            for (String name : KnifeSkins.extraGunModelSkinNames()) {
                plugin.addModels(gunModelId(name));
            }
            plugin.modifyModelAfterBake().register((baked, context) -> {
                if (baked == null) return baked;
                KnifeExtraBakes.remember(context.resourceId(), baked);
                GunExtraBakes.remember(context.resourceId(), baked);
                var top = context.topLevelId();
                if (top == null || baked instanceof KnifeItemModel) return baked;
                if (KnifeModelLoadingPlugin.KNIFE_MODEL_ID.equals(top) || FAKE_KNIFE_MODEL_ID.equals(top)) {
                    return new KnifeItemModel(baked);
                }
                if (REVOLVER_MODEL_ID.equals(top)) {
                    return new GunItemModel(baked);
                }
                return baked;
            });
        });
    }

    public static ResourceLocation modelId(String skinName, boolean inHand) {
        String path = inHand ? "item/knife_" + skinName + "_in_hand" : "item/knife_" + skinName;
        return ResourceLocation.fromNamespaceAndPath("wathe", path);
    }

    public static ResourceLocation gunModelId(String skinName) {
        return ResourceLocation.fromNamespaceAndPath("wathe", "item/revolver_" + skinName);
    }

    public static void applyRemoteSkins(List<KnifeSkinListS2CPacket.SkinEntry> skins) {
        try {
            Files.createDirectories(KnifeSkins.skinsDir());
            Files.createDirectories(KnifeSkins.gunSkinsDir());
            boolean localServer = Minecraft.getInstance().getSingleplayerServer() != null;
            KnifeSkins.clearDynamic();
            if (!localServer) {
                KnifeSkins.wipeFolderAssets(KnifeSkins.skinsDir(), "knife_");
                KnifeSkins.wipeFolderAssets(KnifeSkins.gunSkinsDir(), "gun_");
            }
            if (skins != null) {
                for (KnifeSkinListS2CPacket.SkinEntry entry : skins) {
                    boolean gun = "gun".equalsIgnoreCase(entry.type());
                    Path dir = gun ? KnifeSkins.gunSkinsDir() : KnifeSkins.skinsDir();
                    String prefix = gun ? "gun_" : "knife_";
                    Path texture = dir.resolve(prefix + entry.name() + ".png");
                    Path sound = dir.resolve(gun
                        ? "gun_" + entry.name() + "_shoot.ogg"
                        : "knife_" + entry.name() + "_prepare.ogg");
                    if (!localServer || !Files.isRegularFile(texture)) {
                        Files.write(texture, entry.texture());
                    }
                    if (entry.sound() != null && entry.sound().length > 0) {
                        if (!localServer || !Files.isRegularFile(sound)) {
                            Files.write(sound, entry.sound());
                        }
                    }
                    if (gun) {
                        KnifeSkins.registerDynamicGun(entry.name(), entry.tooltipName());
                    } else {
                        KnifeSkins.registerDynamic(entry.name(), entry.tooltipName());
                    }
                    if ((entry.sound() != null && entry.sound().length > 0) || Files.isRegularFile(sound)) {
                        KnifeSkins.registerDynamicSound(entry.type(), entry.name());
                    }
                }
            }
            syncPack();
            enablePackAndReload();
        } catch (IOException ignored) {
        }
    }

    public static void reload() {
        KnifeSkins.scanAndRegister();
        syncPack();
        enablePackAndReload();
    }

    public static void syncPack() {
        try {
            Path skinsDir = KnifeSkins.skinsDir();
            Path gunDir = KnifeSkins.gunSkinsDir();
            Path packDir = FabricLoader.getInstance().getGameDir()
                .resolve("resourcepacks")
                .resolve(KnifeSkins.PACK_NAME);
            Path texDir = packDir.resolve("assets/wathe/textures/item");
            Path modelDir = packDir.resolve("assets/wathe/models/item");
            Path soundDir = packDir.resolve("assets/brinswathe/sounds/item");
            Files.createDirectories(texDir);
            Files.createDirectories(modelDir);
            Files.createDirectories(soundDir);
            clearPrefix(texDir, "knife_");
            clearPrefix(texDir, "revolver_");
            clearPrefix(modelDir, "knife_");
            clearPrefix(modelDir, "revolver_");
            clearPrefix(soundDir, "knife_");
            clearPrefix(soundDir, "gun_");
            copyKnifeAssets(skinsDir, texDir, modelDir, soundDir);
            copyGunAssets(gunDir, texDir, modelDir, soundDir);
            writeSoundsJson(packDir, skinsDir, gunDir);
            Files.writeString(
                packDir.resolve("pack.mcmeta"),
                "{\"pack\":{\"pack_format\":34,\"description\":\"wathe dynamic weapon skins\"}}",
                StandardCharsets.UTF_8
            );
        } catch (IOException ignored) {
        }
    }

    public static void refreshHeldItems() {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null || client.gameRenderer == null) return;
        try {
            Object renderer = client.gameRenderer.itemInHandRenderer;
            var main = renderer.getClass().getDeclaredField("mainHandItem");
            var off = renderer.getClass().getDeclaredField("offHandItem");
            main.setAccessible(true);
            off.setAccessible(true);
            main.set(renderer, ItemStack.EMPTY);
            off.set(renderer, ItemStack.EMPTY);
        } catch (ReflectiveOperationException ignored) {
        }
    }

    public static void playWorldSound(String type, String skin, Entity entity, float volume, float pitch) {
        if (entity == null) return;
        playWorldSound(type, skin, entity.getX(), entity.getY(), entity.getZ(), volume, pitch);
    }

    public static void playWorldSound(String type, String skin, double x, double y, double z, float volume, float pitch) {
        if (skin == null || skin.isBlank()) return;
        Minecraft client = Minecraft.getInstance();
        if (client.getSoundManager() == null) return;
        ResourceLocation soundId = "knife".equalsIgnoreCase(type) && PersonalSettingsClient.muteKnifeSkinSound()
            ? WatheSounds.ITEM_KNIFE_PREPARE.getLocation()
            : KnifeSkins.soundLocation(type, skin);
        client.getSoundManager().play(new SimpleSoundInstance(
            soundId,
            SoundSource.PLAYERS,
            volume,
            pitch,
            RandomSource.create(),
            false,
            0,
            SoundInstance.Attenuation.LINEAR,
            x,
            y,
            z,
            false
        ));
    }

    private static void copyKnifeAssets(Path skinsDir, Path texDir, Path modelDir, Path soundDir) throws IOException {
        if (!Files.isDirectory(skinsDir)) return;
        try (var stream = Files.list(skinsDir)) {
            stream.filter(path -> {
                String fileName = path.getFileName().toString();
                return fileName.startsWith("knife_") && fileName.endsWith(".png");
            }).forEach(path -> {
                try {
                    String fileName = path.getFileName().toString();
                    String rawName = fileName.substring("knife_".length(), fileName.length() - 4);
                    String skinName = KnifeSkins.normalizeName(rawName);
                    if (!KnifeSkins.isKnownSkin(skinName)) return;
                    Files.copy(path, texDir.resolve("knife_" + skinName + ".png"), StandardCopyOption.REPLACE_EXISTING);
                    writeModel(modelDir, skinName);
                    Path sound = skinsDir.resolve("knife_" + skinName + "_prepare.ogg");
                    if (Files.isRegularFile(sound)) {
                        Files.copy(
                            sound,
                            soundDir.resolve("knife_prepare_" + skinName + ".ogg"),
                            StandardCopyOption.REPLACE_EXISTING
                        );
                    }
                } catch (IOException ignored) {
                }
            });
        }
    }

    private static void copyGunAssets(Path gunDir, Path texDir, Path modelDir, Path soundDir) throws IOException {
        if (!Files.isDirectory(gunDir)) return;
        try (var stream = Files.list(gunDir)) {
            stream.filter(path -> {
                String fileName = path.getFileName().toString();
                return fileName.startsWith("gun_") && fileName.endsWith(".png");
            }).forEach(path -> {
                try {
                    String fileName = path.getFileName().toString();
                    String rawName = fileName.substring("gun_".length(), fileName.length() - 4);
                    String skinName = KnifeSkins.normalizeName(rawName);
                    if (!KnifeSkins.isKnownGunSkin(skinName)) return;
                    Files.copy(path, texDir.resolve("revolver_" + skinName + ".png"), StandardCopyOption.REPLACE_EXISTING);
                    writeGunModel(modelDir, skinName);
                    Path sound = gunDir.resolve("gun_" + skinName + "_shoot.ogg");
                    if (Files.isRegularFile(sound)) {
                        Files.copy(
                            sound,
                            soundDir.resolve("gun_shoot_" + skinName + ".ogg"),
                            StandardCopyOption.REPLACE_EXISTING
                        );
                    }
                } catch (IOException ignored) {
                }
            });
        }
    }

    private static void writeSoundsJson(Path packDir, Path skinsDir, Path gunDir) throws IOException {
        JsonObject root = new JsonObject();
        addSoundEvents(root, skinsDir, "knife_", "_prepare.ogg", "item.knife.prepare.", "item/knife_prepare_");
        addSoundEvents(root, gunDir, "gun_", "_shoot.ogg", "item.gun.shoot.", "item/gun_shoot_");
        Files.writeString(
            packDir.resolve("assets/brinswathe/sounds.json"),
            root.toString(),
            StandardCharsets.UTF_8
        );
    }

    private static void addSoundEvents(
        JsonObject root,
        Path dir,
        String prefix,
        String suffix,
        String eventPrefix,
        String filePrefix
    ) throws IOException {
        if (!Files.isDirectory(dir)) return;
        try (var stream = Files.list(dir)) {
            stream.filter(path -> {
                String fileName = path.getFileName().toString();
                return fileName.startsWith(prefix) && fileName.endsWith(suffix);
            }).forEach(path -> {
                String fileName = path.getFileName().toString();
                String raw = fileName.substring(prefix.length(), fileName.length() - suffix.length());
                String skinName = KnifeSkins.normalizeName(raw);
                if (eventPrefix.contains("gun")
                    ? !KnifeSkins.isKnownGunSkin(skinName)
                    : !KnifeSkins.isKnownSkin(skinName)) {
                    return;
                }
                JsonObject event = new JsonObject();
                JsonArray sounds = new JsonArray();
                sounds.add(BrinsWathe.MOD_ID + ":" + filePrefix + skinName);
                event.add("sounds", sounds);
                root.add(eventPrefix + skinName, event);
            });
        }
    }

    private static void writeGunModel(Path modelDir, String skinName) throws IOException {
        String model = "{\n"
            + "  \"parent\": \"item/generated\",\n"
            + "  \"textures\": {\n"
            + "    \"layer0\": \"wathe:item/revolver_" + skinName + "\"\n"
            + "  },\n"
            + "  \"display\": {\n"
            + "    \"thirdperson_righthand\": {\"rotation\": [0, -90, 55], \"translation\": [0, 0.6, -0.6], \"scale\": [0.5, 0.5, 0.5]},\n"
            + "    \"thirdperson_lefthand\": {\"rotation\": [0, 90, -55], \"translation\": [0, 0.6, -0.6], \"scale\": [0.5, 0.5, 0.5]},\n"
            + "    \"firstperson_righthand\": {\"rotation\": [0, -90, 45], \"translation\": [1.13, 3.2, 1.13], \"scale\": [0.6, 0.6, 0.6]},\n"
            + "    \"firstperson_lefthand\": {\"rotation\": [0, 90, -45], \"translation\": [1.13, 3.2, 1.13], \"scale\": [0.6, 0.6, 0.6]}\n"
            + "  }\n"
            + "}\n";
        Files.writeString(modelDir.resolve("revolver_" + skinName + ".json"), model, StandardCharsets.UTF_8);
    }

    private static void writeModel(Path modelDir, String skinName) throws IOException {
        String model = "{\n  \"parent\": \"wathe:item/template_knife\",\n  \"textures\": {\n    \"layer0\": \"wathe:item/knife_"
            + skinName
            + "\"\n  }\n}\n";
        Files.writeString(modelDir.resolve("knife_" + skinName + ".json"), model, StandardCharsets.UTF_8);
        Files.writeString(modelDir.resolve("knife_" + skinName + "_in_hand.json"), model, StandardCharsets.UTF_8);
    }

    private static void clearPrefix(Path dir, String prefix) throws IOException {
        if (!Files.isDirectory(dir)) return;
        try (var stream = Files.list(dir)) {
            stream.filter(path -> path.getFileName().toString().startsWith(prefix))
                .forEach(path -> {
                    try {
                        Files.deleteIfExists(path);
                    } catch (IOException ignored) {
                    }
                });
        }
    }

    private static void enablePackAndReload() {
        Minecraft client = Minecraft.getInstance();
        PackRepository repository = client.getResourcePackRepository();
        repository.reload();
        List<String> selected = new ArrayList<>(repository.getSelectedIds());
        boolean added = !selected.contains(PACK_ID);
        if (added) {
            selected.add(PACK_ID);
            repository.setSelected(selected);
        }
        rememberPack(client);
        String current = fingerprint();
        if (!added && current != null && current.equals(loadedFingerprint)) return;
        client.reloadResourcePacks().whenComplete((ignored, error) ->
            client.execute(KnifeSkinClient::refreshHeldItems));
    }

    private static void rememberPack(Minecraft client) {
        if (client.options == null || client.options.resourcePacks.contains(PACK_ID)) return;
        client.options.resourcePacks.add(PACK_ID);
        client.options.save();
    }

    private static String fingerprint() {
        Path packDir = FabricLoader.getInstance().getGameDir()
            .resolve("resourcepacks")
            .resolve(KnifeSkins.PACK_NAME);
        if (!Files.isDirectory(packDir)) return null;
        try (var stream = Files.walk(packDir)) {
            List<Path> files = stream.filter(Files::isRegularFile).sorted().toList();
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            for (Path file : files) {
                digest.update(packDir.relativize(file).toString().replace('\\', '/').getBytes(StandardCharsets.UTF_8));
                digest.update((byte) 0);
                digest.update(Files.readAllBytes(file));
                digest.update((byte) 0);
            }
            return HexFormat.of().formatHex(digest.digest());
        } catch (IOException | NoSuchAlgorithmException exception) {
            return null;
        }
    }
}

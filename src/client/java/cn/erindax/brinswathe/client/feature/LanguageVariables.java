package cn.erindax.brinswathe.client.feature;

import cn.erindax.brinswathe.config.ModConfig;
import cn.erindax.brinswathe.config.ModConfig.ShopItem;
import cn.erindax.brinswathe.config.Tunable;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

public final class LanguageVariables {
    public static final String OVERRIDE_PREFIX = "brinswathe.override.";

    private LanguageVariables() {
    }

    public static String replace(String key, String translation) {
        if (translation == null || translation.indexOf('{') < 0) return translation;
        String cleanKey = key.startsWith(OVERRIDE_PREFIX) ? key.substring(OVERRIDE_PREFIX.length()) : key;
        String roleId = configRoleId(cleanKey, roleId(cleanKey));
        if (roleId == null) return tunables(null, translation);
        Integer initialBalance = ModConfig.initialBalance(roleId);
        return tunables(roleId, translation
            .replace("{skill_cost}", Integer.toString(ModConfig.skillCost(roleId)))
            .replace("{skill_cooldown_seconds}", Integer.toString(ModConfig.skillCooldownSeconds(roleId)))
            .replace("{skill_duration_seconds}", ModConfig.skillDurationText(roleId))
            .replace("{initial_balance}", Integer.toString(initialBalance == null ? 0 : initialBalance))
            .replace("{knife_price}", Integer.toString(ModConfig.shopPrice(roleId, ShopItem.KNIFE)))
            .replace("{revolver_price}", Integer.toString(ModConfig.shopPrice(roleId, ShopItem.REVOLVER)))
            .replace("{psycho_mode_price}", Integer.toString(ModConfig.shopPrice(roleId, ShopItem.PSYCHO_MODE)))
            .replace("{forced_sleep_task_cooldown_seconds}", Integer.toString(ModConfig.nightmareForcedSleepCooldownSeconds()))
            .replace("{bone_knife_price}", Integer.toString(ModConfig.boneKnifePrice()))
            .replace("{bone_knife_cooldown_seconds}", Integer.toString(ModConfig.boneKnifeCooldownSeconds()))
            .replace("{identity_hint_price}", Integer.toString(ModConfig.penitentIdentityHintPrice()))
            .replace("{antidote_price}", Integer.toString(ModConfig.penitentAntidotePrice()))
            .replace("{starting_shield_layers}", Integer.toString(ModConfig.penitentStartingShieldLayers()))
            .replace("{explosion_range}", Integer.toString(ModConfig.terroristExplosionRange()))
            .replace("{explosion_survival_kills}", Integer.toString(ModConfig.terroristExplosionSurvivalKills()))
            .replace("{trap_limit}", Integer.toString(ModConfig.trapperTrapLimit()))
            .replace("{xuezi_price}", Integer.toString(ModConfig.xueziPrice()))
            .replace("{xuezi_cooldown_seconds}", Integer.toString(ModConfig.xueziCooldownSeconds()))
            .replace("{xuezi_shield_layers}", Integer.toString(ModConfig.xueziShieldLayers()))
            .replace("{self_destruct_price}", Integer.toString(ModConfig.puppeteerSelfDestructPrice()))
            .replace("{self_destruct_range}", Integer.toString(ModConfig.puppeteerSelfDestructRange()))
            .replace("{self_destruct_size}", Integer.toString(ModConfig.puppeteerSelfDestructRange() * 2))
            .replace("{return_cooldown_seconds}", Integer.toString(ModConfig.puppeteerReturnCooldownSeconds()))
            .replace("{grenade_price}", Integer.toString(ModConfig.bomberGrenadePrice()))
            .replace("{bomb_price}", Integer.toString(ModConfig.bomberBombPrice()))
            .replace("{bomb_fuse_seconds}", Integer.toString(ModConfig.bomberBombFuseSeconds()))
            .replace("{bomb_warning_seconds}", Integer.toString(ModConfig.bomberBombWarningSeconds()))
            .replace("{bomb_explosion_size}", Integer.toString(ModConfig.bomberBombExplosionSize()))
            .replace(
                "{bomb_purchase_cooldown_seconds}",
                Integer.toString(ModConfig.bomberBombPurchaseCooldownSeconds())
            )
            .replace("{instinct_seconds}", Integer.toString(ModConfig.avengerInstinctSeconds()))
            .replace("{glow_seconds}", Integer.toString(ModConfig.sniperGlowSeconds()))
            .replace("{tasks_to_reset}", Integer.toString(ModConfig.sniperTasksToReset()))
            .replace("{kill_task_progress}", Integer.toString(ModConfig.sniperKillTaskProgress()))
            .replace("{mine_price}", Integer.toString(ModConfig.bomberMinePrice()))
            .replace("{extra_trap_price}", Integer.toString(ModConfig.trapperExtraTrapPrice()))
            .replace("{trap_catch_reward}", Integer.toString(ModConfig.trapperCatchReward()))
            .replace("{duel_timeout_seconds}", Integer.toString(ModConfig.cowboyDuelTimeoutSeconds()))
            .replace("{duel_countdown_seconds}", Integer.toString(ModConfig.cowboyDuelCountdownSeconds()))
            .replace("{struggle_presses}", Integer.toString(ModConfig.zhuimuStrugglePresses()))
            .replace(
                "{liangzi_base_immunity_percent}",
                Long.toString(Math.round(Tunable.LIANGZI_BASE_IMMUNITY_CHANCE.doubleValue() * 100.0D))
            )
            .replace(
                "{liangzi_max_immunity_percent}",
                Long.toString(Math.round(Tunable.LIANGZI_MAX_IMMUNITY_CHANCE.doubleValue() * 100.0D))
            )
            .replace(
                "{liangzi_stamina_extra_percent}",
                Long.toString(Math.round((Tunable.LIANGZI_STAMINA_DRAIN_MULTIPLIER.doubleValue() - 1.0D) * 100.0D))
            )
            .replace(
                "{copycat_second_cooldown_seconds}",
                Integer.toString(Tunable.COPYCAT_COOLDOWN_STEP_SECONDS.intValue() * 2)
            ));
    }

    private static String tunables(String roleId, String text) {
        int open = text.indexOf('{');
        if (open < 0) return text;
        StringBuilder result = new StringBuilder(text.length());
        int cursor = 0;
        while (open >= 0) {
            int close = text.indexOf('}', open + 1);
            if (close < 0) break;
            Tunable tunable = Tunable.find(roleId, text.substring(open + 1, close));
            if (tunable == null) {
                open = text.indexOf('{', open + 1);
                continue;
            }
            result.append(text, cursor, open).append(tunable.text());
            cursor = close + 1;
            open = text.indexOf('{', cursor);
        }
        if (cursor == 0) return text;
        return result.append(text, cursor, text.length()).toString();
    }

    public static List<String> aliases(String key) {
        LinkedHashSet<String> aliases = new LinkedHashSet<>();
        aliases.add(key);
        if (key.startsWith("announcement.goal.")) {
            aliases.add("announcement.goals." + key.substring("announcement.goal.".length()));
        } else if (key.startsWith("announcement.goals.")) {
            aliases.add("announcement.goal." + key.substring("announcement.goals.".length()));
        }

        for (String alias : new ArrayList<>(aliases)) {
            int colonIndex = alias.lastIndexOf("brin:");
            if (colonIndex >= 0) {
                aliases.add(alias.substring(0, colonIndex) + "brin." + alias.substring(colonIndex + 5));
            }
            int dotIndex = alias.lastIndexOf("brin.");
            if (dotIndex >= 0) {
                aliases.add(alias.substring(0, dotIndex) + "brin:" + alias.substring(dotIndex + 5));
            }
        }

        aliases.remove(key);
        for (String alias : new ArrayList<>(aliases)) {
            if (alias.contains("beastcatcher")) {
                aliases.add(alias.replace("beastcatcher", "beast_trapper"));
            }
            if (alias.contains("beast_trapper")) {
                aliases.add(alias.replace("beast_trapper", "beastcatcher"));
            }
        }
        if (key.contains("beastcatcher")) {
            aliases.add(key.replace("beastcatcher", "beast_trapper"));
        }
        if (key.contains("beast_trapper")) {
            aliases.add(key.replace("beast_trapper", "beastcatcher"));
        }
        aliases.remove(key);
        return List.copyOf(aliases);
    }

    private static String configRoleId(String key, String roleId) {
        if (roleId == null) return null;
        if ("beastcatcher".equals(roleId)) return "beast_trapper";
        if ("trapper".equals(roleId) && !key.contains("noellesroles")) return "beast_trapper";
        if ("the_insane_damned_paranoid_killer".equals(roleId)) return "insane_killer";
        return roleId;
    }

    private static String roleId(String key) {
        int colonIndex = key.lastIndexOf(':');
        if (colonIndex >= 0) return key.substring(colonIndex + 1);
        int dotIndex = key.lastIndexOf('.');
        if (dotIndex >= 0) return key.substring(dotIndex + 1);
        return null;
    }
}

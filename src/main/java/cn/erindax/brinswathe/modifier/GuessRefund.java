package cn.erindax.brinswathe.modifier;

import cn.erindax.brinswathe.compat.NoelleAccess;
import dev.doctor4t.wathe.game.GameConstants;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

public final class GuessRefund {
    private static final int GUESS_COOLDOWN_TICKS = GameConstants.getInTicks(2, 0);
    private static final Map<UUID, Pending> PENDING = new HashMap<>();

    private GuessRefund() {
    }

    public static void mark(ServerPlayer guesser) {
        PENDING.put(
            guesser.getUUID(),
            new Pending(NoelleAccess.noelleAbilityCooldown(guesser), guesser.server.getTickCount())
        );
    }

    public static int refunded(Player player, int cooldown) {
        if (PENDING.isEmpty() || !(player instanceof ServerPlayer serverPlayer)) return cooldown;
        Pending pending = PENDING.remove(player.getUUID());
        if (pending == null
            || pending.tick() != serverPlayer.server.getTickCount()
            || cooldown != GUESS_COOLDOWN_TICKS) {
            return cooldown;
        }
        return pending.cooldown();
    }

    private record Pending(int cooldown, int tick) {
    }
}

package cn.erindax.brinswathe.mixin.combat;

import cn.erindax.brinswathe.modifier.Funeral;
import cn.erindax.brinswathe.config.IcFlags;
import cn.erindax.brinswathe.registry.ModModifiers;
import cn.erindax.brinswathe.BrinsWathe;
import cn.erindax.brinswathe.registry.ModRoles;
import cn.erindax.brinswathe.component.FuneralComponent;
import cn.erindax.brinswathe.component.GhostAttendantComponent;
import cn.erindax.brinswathe.component.LiangziComponent;
import cn.erindax.brinswathe.component.MorticianComponent;
import cn.erindax.brinswathe.component.StaminaComponent;
import cn.erindax.brinswathe.component.ZhangshiComponent;
import cn.erindax.brinswathe.config.ModConfig;
import cn.erindax.brinswathe.config.Tunable;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.game.GameFunctions;
import dev.doctor4t.wathe.item.CocktailItem;
import java.lang.reflect.Field;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = Player.class, priority = 3000)
public abstract class PlayerMixin {
	@Unique
	private static Field brin$sprintingTicksField;
	@Unique
	private static boolean brin$sprintingTicksLookupFailed;

    @Inject(method = "tick", at = @At("HEAD"))
    private void brinOnPlayerTick(CallbackInfo ci) {
        Player self = (Player) (Object) this;
		StaminaComponent stamina = StaminaComponent.KEY.get(self);
		if (brin$usesGameStamina(self) && stamina != null) {
			brin$setWatheSprintTicks(self, stamina.currentStamina > 0
				? stamina.currentStamina + 1.0F
				: 0.0F);
		}
    }

	@Inject(method = "tick", at = @At("TAIL"))
	private void brinAfterPlayerTick(CallbackInfo ci) {
		Player self = (Player) (Object) this;
		StaminaComponent stamina = StaminaComponent.KEY.get(self);
		if (!brin$usesGameStamina(self) || stamina == null) return;

		if (!self.level().isClientSide) {
			stamina.tickGameStamina(self.isSprinting());
		}
		brin$setWatheSprintTicks(self, stamina.currentStamina);
	}

	@ModifyReturnValue(method = "getSpeed", at = @At("RETURN"), order = 10000)
	private float brinApplyConfiguredRunSpeed(float original) {
		Player self = (Player) (Object) this;
		float speed = original;

		if (self.isSprinting() && StaminaComponent.usesRunSpeedBonus(self)) {
			StaminaComponent stamina = StaminaComponent.KEY.get(self);
			if (stamina != null) speed *= 1.0F + stamina.runSpeed;
		}

		GameWorldComponent gameWorld = GameWorldComponent.KEY.get(self.level());
		ZhangshiComponent zhangshi = ZhangshiComponent.KEY.get(self);
		if (gameWorld != null
			&& gameWorld.isRole(self, ModRoles.ZHANGSHI)
			&& zhangshi != null
			&& zhangshi.isSpeedActive()) {
			speed *= ModConfig.zhangshiRunSpeed();
		}
		if (ModModifiers.hasModifier(self, ModModifiers.SPEED)) {
			MobEffectInstance potion = self.getEffect(MobEffects.MOVEMENT_SPEED);
			if (potion != null) {
				speed *= 1.0F + 0.2F * (potion.getAmplifier() + 1);
			}
		}
		if (GameFunctions.isPlayerAliveAndSurvival(self)) {
			MobEffectInstance slowness = self.getEffect(MobEffects.MOVEMENT_SLOWDOWN);
			if (slowness != null) {
				speed *= Math.max(0.0F, 1.0F - 0.15F * (slowness.getAmplifier() + 1));
			}
			if (Funeral.isCarrying(self)) {
				speed *= (float) (1.0D + FuneralComponent.slowdown());
			}
			MorticianComponent mortician = MorticianComponent.KEY.get(self);
			if (mortician != null && mortician.isDisguised()) {
				speed *= (float) Tunable.MORTICIAN_CRAWL_SPEED.doubleValue();
			}
		}
		if (IcFlags.size2speed) {
			double scale = self.getAttributeValue(Attributes.SCALE);
			speed *= (float) (scale < 1.0 ? Math.pow(scale, 0.6) : Math.pow(scale, 1.44));
		}
		return speed;
	}

	@ModifyReturnValue(method = "getDefaultDimensions", at = @At("RETURN"))
	private EntityDimensions brinScaleLiangziWidth(EntityDimensions original, Pose pose) {
		Player self = (Player) (Object) this;
		float widthScale = LiangziComponent.widthScale(self);
		return widthScale == 1.0F ? original : original.scale(widthScale, 1.0F);
	}

	@Inject(
		method = "eat(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/food/FoodProperties;)Lnet/minecraft/world/item/ItemStack;",
		at = @At("HEAD")
	)
	private void brinOnEatFood(
		Level level,
		ItemStack stack,
		FoodProperties foodProperties,
		CallbackInfoReturnable<ItemStack> cir
	) {
		if (level.isClientSide || stack.getItem() instanceof CocktailItem) return;
		LiangziComponent.onEatFood((Player) (Object) this);
	}

	@Inject(method = "isInvisibleTo", at = @At("HEAD"), cancellable = true)
	private void brinShowVisibleWraith(Player viewer, CallbackInfoReturnable<Boolean> cir) {
		if (GhostAttendantComponent.isVisibleWraith((Player) (Object) this)) {
			cir.setReturnValue(false);
		}
	}

	@Unique
	private static boolean brin$usesGameStamina(Player player) {
		return StaminaComponent.usesGameStamina(player);
	}

	@Unique
	private static void brin$setWatheSprintTicks(Player player, float value) {
		if (brin$sprintingTicksLookupFailed) return;
		try {
			if (brin$sprintingTicksField == null) {
				brin$sprintingTicksField = Player.class.getDeclaredField("sprintingTicks");
				brin$sprintingTicksField.setAccessible(true);
			}
			brin$sprintingTicksField.setFloat(player, value);
		} catch (ReflectiveOperationException exception) {
			brin$sprintingTicksLookupFailed = true;
			BrinsWathe.LOGGER.error("Failed to access Wathe sprint state: {}", exception.getMessage());
		}
	}
}

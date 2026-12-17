package osmiumpvp.macepreview;

import osmiumpvp.common.KeyCategory;
import osmiumpvp.damagepreview.DamageCalc;
import osmiumpvp.platform.Platform;

import java.util.ArrayList;
import java.util.List;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Mace Preview: while you hold a mace, the players below you turn the color that says whether a smash from your height
 * would kill them, before you jump. Only players you can see are colored: nobody behind blocks or invisible.
 * The color is drawn by the mixins as the game's own "hurt" overlay, in colors that {@link OverlayColors} adds.
 */
public class MacePreview {
	/** Falling less than this is a normal hit, not a smash. */
	private static final double MIN_FALL = 1.5;

	public enum Verdict {
		DIES, SURVIVES, TOTEM
	}

	public record Mark(LivingEntity target, Verdict verdict) {
	}

	private static List<Mark> marks = List.of();

	public void onInitializeClient() {
		KeyMapping toggle = Platform.key(new KeyMapping("key.osmiumpvp.macepreview.toggle", InputConstants.Type.KEYBOARD,
				InputConstants.UNKNOWN.getValue(), KeyCategory.get(), 1));
		Platform.onTick(mc -> {
			while (toggle.consumeClick()) {
				setEnabled(!enabled());
			}
			marks = find(mc);
			if (!marks.isEmpty()) {
				OverlayColors.update(mc);
			}
		});
	}

	public static boolean enabled() {
		return Settings.get().enabled;
	}

	public static void setEnabled(boolean on) {
		Settings.get().enabled = on;
		Settings.get().save();
	}

	/** Who is colored right now. */
	public static List<Mark> marks() {
		return marks;
	}

	/** The overlay to draw this entity with, or 0 to leave it as it is. */
	public static int overlay(LivingEntity entity) {
		for (Mark mark : marks) {
			if (mark.target() == entity) {
				return OverlayColors.coords(mark.verdict());
			}
		}
		return 0;
	}

	private static List<Mark> find(Minecraft mc) {
		LocalPlayer player = mc.player;
		if (!enabled() || player == null || mc.level == null || player.isSpectator() || !player.getMainHandItem().is(Items.MACE)
				|| player.hasEffect(MobEffects.SLOW_FALLING) || player.hasEffect(MobEffects.LEVITATION)) {
			return List.of();
		}
		List<Mark> out = new ArrayList<>();
		for (Entity e : mc.level.entitiesForRendering()) {
			if (e instanceof LivingEntity target && target != player && shows(player, target)) {
				double fall = fall(player, target);
				if (fall > MIN_FALL && canSee(player, target)) {
					out.add(new Mark(target, verdict(player, target, fall)));
				}
			}
		}
		return out;
	}

	private static boolean shows(LocalPlayer player, LivingEntity target) {
		if (!target.isAlive() || target.isInvisible() || target.isSpectator()) {
			return false;
		}
		if (target instanceof Player other) {
			return !other.isCreative() && player.canHarmPlayer(other);
		}
		return Settings.get().mobs && !(target instanceof ArmorStand);
	}

	/**
	 * How far you'll have fallen when you hit them if you drop from here. Counts the hit as landing the moment they're in
	 * reach, so hitting later only does more damage. Gliding counts from here too: closing the elytra starts the fall.
	 */
	static double fall(LocalPlayer player, LivingEntity target) {
		double soFar = player.isFallFlying() ? 0 : player.fallDistance;
		double reachBelowFeet = Math.max(0, player.entityInteractionRange() - player.getEyeHeight());
		return soFar + player.getY() - target.getBoundingBox().maxY - reachBelowFeet;
	}

	private static Verdict verdict(LocalPlayer player, LivingEntity target, double fall) {
		// Sprinting on the ground says nothing about the jump; sprinting in the air means no crit.
		boolean crit = (player.onGround() || !player.isSprinting()) && !player.hasEffect(MobEffects.BLINDNESS);
		double health = target.getHealth() + target.getAbsorptionAmount();
		if (target.isBlocking() || DamageCalc.smash(player, target, fall, crit) < health) {
			return Verdict.SURVIVES;
		}
		boolean totem = target.getMainHandItem().is(Items.TOTEM_OF_UNDYING) || target.getOffhandItem().is(Items.TOTEM_OF_UNDYING);
		return totem ? Verdict.TOTEM : Verdict.DIES;
	}

	private static boolean canSee(LocalPlayer player, LivingEntity target) {
		return clear(player, target.getEyePosition()) || clear(player, target.getBoundingBox().getCenter());
	}

	private static boolean clear(LocalPlayer player, Vec3 to) {
		return player.level().clip(new ClipContext(player.getEyePosition(), to, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, player))
				.getType() == HitResult.Type.MISS;
	}
}

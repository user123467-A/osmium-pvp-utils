package osmiumpvp.hitboxes;

import osmiumpvp.common.KeyCategory;
import osmiumpvp.platform.Platform;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Hitboxes: a plain box (white, or any color) around everything you can hit (no eye line or look arrow like F3+B), which turns
 * red (or another color) while an attack right now would hit it. Shows no more than the vanilla hitboxes do: walls hide the boxes,
 * invisible entities have none, and servers that turn reduced debug info on turn them off.
 */
public class Hitboxes {
	public static final int WHITE = 0xFFFFFFFF;
	public static final int RED = 0xFFFF2020;

	public void onInitializeClient() {
		KeyMapping toggle = Platform.key(new KeyMapping("key.osmiumpvp.hitboxes.toggle", InputConstants.Type.KEYBOARD,
				InputConstants.UNKNOWN.getValue(), KeyCategory.get(), 1));
		Platform.onTick(mc -> {
			while (toggle.consumeClick()) {
				setEnabled(!enabled());
			}
		});
		Platform.onWorldLines(Hitboxes::draw);
	}

	public static boolean enabled() {
		return Settings.get().enabled;
	}

	public static void setEnabled(boolean on) {
		Settings.get().enabled = on;
		Settings.get().save();
	}

	private static void draw(Platform.Lines lines, float partial) {
		Minecraft mc = Minecraft.getInstance();
		if (!enabled() || mc.player == null || mc.level == null || mc.player.isReducedDebugInfo()) {
			return;
		}
		Vec3 camera = mc.getCameraEntity() == null ? mc.player.position() : mc.getCameraEntity().position();
		float width = Settings.get().thickness.width;
		for (Entity e : mc.level.entitiesForRendering()) {
			if (!shows(mc, e) || !e.shouldRenderAtSqrDistance(e.distanceToSqr(camera))) {
				continue;
			}
			boolean hit = canHit(mc, e);
			if (e instanceof EnderDragon dragon) {
				// Hits land on its parts, not on the big box around it.
				for (Entity part : dragon.getSubEntities()) {
					box(lines, part, partial, hit, width);
				}
			} else {
				box(lines, e, partial, hit, width);
			}
		}
	}

	/** Whether this entity gets a box. */
	public static boolean shows(Minecraft mc, Entity e) {
		if (e == mc.player || e == mc.getCameraEntity() || e.isInvisible() || e.isSpectator()) {
			return false;
		}
		return switch (Settings.get().targets) {
			case HITTABLE -> e.isAttackable() && (e.isPickable() || e instanceof EnderDragon);
			case LIVING -> e instanceof LivingEntity;
			case PLAYERS -> e instanceof Player;
		};
	}

	/** Whether attacking right now would hit this entity: it's under the crosshair, in reach, with nothing in the way. */
	public static boolean canHit(Minecraft mc, Entity e) {
		LocalPlayer player = mc.player;
		if (player == null || player.isSpectator() || !e.isAlive() || !e.isAttackable() || !(mc.hitResult instanceof EntityHitResult hit)) {
			return false;
		}
		Entity aimed = hit.getEntity();
		if (aimed != e && !(e instanceof EnderDragon dragon && java.util.Arrays.asList(dragon.getSubEntities()).contains(aimed))) {
			return false;
		}
		//? if >=1.21.11 {
		// Spears can't hit what's too close.
		var range = player.getMainHandItem().get(net.minecraft.core.component.DataComponents.ATTACK_RANGE);
		return range == null || range.isInRange(player, hit.getLocation());
		//?} else {
		/*return true;
		*///?}
	}

	private static void box(Platform.Lines lines, Entity e, float partial, boolean hit, float width) {
		AABB box = e.getBoundingBox().move(e.getPosition(partial).subtract(e.position()));
		int color = hit ? Settings.get().hitColor : Settings.get().color;
		float w = hit ? width * 1.5f : width;
		Vec3[] c = new Vec3[8];
		for (int i = 0; i < 8; i++) {
			c[i] = new Vec3((i & 1) == 0 ? box.minX : box.maxX, (i & 2) == 0 ? box.minY : box.maxY, (i & 4) == 0 ? box.minZ : box.maxZ);
		}
		for (int i = 0; i < 8; i++) {
			for (int bit = 1; bit < 8; bit <<= 1) {
				if ((i & bit) == 0) {
					lines.line(c[i], c[i | bit], color, w);
				}
			}
		}
	}
}

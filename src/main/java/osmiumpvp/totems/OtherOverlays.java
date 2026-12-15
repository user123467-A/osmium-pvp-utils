package osmiumpvp.totems;

import osmiumpvp.platform.Platform;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.List;

import net.minecraft.world.entity.player.Player;

/**
 * Optional, reflection-only links to the Damage Preview and Tab Info features so the pop count
 * sits above their rows instead of on top of them. If that class isn't present it does nothing,
 * so this package still works on its own.
 */
final class OtherOverlays {
	private static boolean looked;
	private static MethodHandle dpTarget;
	private static MethodHandle dpResult;
	private static MethodHandle dpLines;

	private OtherOverlays() {
	}

	/**
	 * DamagePreview.lines(Result), or lines(Result, Settings) with Settings.get()
	 * filled in, whichever that version of the feature has.
	 */
	private static MethodHandle linesHandle(Class<?> dp, Class<?> result) throws ReflectiveOperationException {
		MethodHandles.Lookup lookup = MethodHandles.publicLookup();
		for (java.lang.reflect.Method m : dp.getMethods()) {
			if (!m.getName().equals("lines") || !java.lang.reflect.Modifier.isStatic(m.getModifiers())
					|| m.getParameterCount() == 0 || m.getParameterTypes()[0] != result) {
				continue;
			}
			MethodHandle h = lookup.unreflect(m);
			if (m.getParameterCount() == 1) {
				return h;
			}
			if (m.getParameterCount() == 2) {
				Class<?> settings = m.getParameterTypes()[1];
				MethodHandle get = lookup.findStatic(settings, "get", MethodType.methodType(settings));
				return MethodHandles.foldArguments(MethodHandles.permuteArguments(h, MethodType.methodType(h.type().returnType(), settings, result), 1, 0), get);
			}
		}
		throw new NoSuchMethodException("lines");
	}

	private static boolean lookedTab;
	private static MethodHandle tabTarget;
	private static MethodHandle tabLines;

	/** Damage Preview's plus Tab Info's rows over this player's head. */
	static int rowsAbove(Player player) {
		return damagePreviewRows(player) + tabInfoRows(player);
	}

	/** This mod's class, or Osmium Utils' when that one runs the feature: the other copy never has a target. */
	private static String running(String feature) {
		return Platform.runsHere(feature) ? "osmiumpvp." + feature : feature;
	}

	private static int tabInfoRows(Player player) {
		if (!lookedTab) {
			lookedTab = true;
			try {
				Class<?> tab = Class.forName(running("tabinfo.TabInfo"));
				MethodHandles.Lookup lookup = MethodHandles.publicLookup();
				tabTarget = lookup.findStatic(tab, "target", MethodType.methodType(Player.class));
				tabLines = lookup.findStatic(tab, "lines", MethodType.methodType(List.class));
			} catch (ReflectiveOperationException | LinkageError e) {
				tabTarget = null;
			}
		}
		if (tabTarget == null) {
			return 0;
		}
		try {
			return tabTarget.invoke() == player ? ((List<?>) tabLines.invoke()).size() : 0;
		} catch (Throwable e) {
			return 0;
		}
	}

	private static int damagePreviewRows(Player player) {
		if (!looked) {
			looked = true;
			try {
				Class<?> dp = Class.forName(running("damagepreview.DamagePreview"));
				Class<?> result = Class.forName(dp.getPackageName() + ".DamageCalc$Result");
				MethodHandles.Lookup lookup = MethodHandles.publicLookup();
				dpTarget = lookup.findStatic(dp, "target", MethodType.methodType(net.minecraft.world.entity.LivingEntity.class));
				dpResult = lookup.findStatic(dp, "result", MethodType.methodType(result));
				dpLines = linesHandle(dp, result);
			} catch (ReflectiveOperationException | LinkageError e) {
				dpTarget = null;
			}
		}
		if (dpTarget == null) {
			return 0;
		}
		try {
			if (dpTarget.invoke() != player) {
				return 0;
			}
			Object result = dpResult.invoke();
			return result == null ? 0 : ((List<?>) dpLines.invoke(result)).size();
		} catch (Throwable e) {
			return 0;
		}
	}
}

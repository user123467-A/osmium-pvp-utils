package osmiumpvp.menu.mixin;

//? if neoforge {
/*import java.util.ArrayList;
import java.util.List;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import osmiumpvp.platform.Platform;

/^*
 * NeoForge only: Osmium Utils reads its menu entrypoints from a fixed list in its own Platform class, so this
 * adds this mod's "myutils_menu" classes to what it returns (Fabric does this through fabric.mod.json).
 * Does nothing without Osmium Utils (@Pseudo: the target class isn't there).
 ^/
@Pseudo
@Mixin(targets = "platform.Platform", remap = false)
public class OsmiumUtilsEntrypointsMixin {
	@Inject(method = "entrypoints", at = @At("RETURN"), cancellable = true, remap = false)
	private static void osmiumpvp$addMenus(String name, Class<?> type, CallbackInfoReturnable<List<Object>> cir) {
		List<Object> extra = Platform.entrypoints(name, Object.class);
		if (!extra.isEmpty()) {
			List<Object> out = new ArrayList<>(cir.getReturnValue());
			out.addAll(extra);
			cir.setReturnValue(out);
		}
	}
}
*///?}

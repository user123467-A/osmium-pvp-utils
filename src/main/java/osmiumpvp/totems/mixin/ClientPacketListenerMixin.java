package osmiumpvp.totems.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.llamalad7.mixinextras.sugar.Local;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import net.minecraft.world.entity.Entity;

import osmiumpvp.totems.Totems;

/** Passes entity events (totem pops, deaths) to the totem counter. */
@Mixin(ClientPacketListener.class)
public class ClientPacketListenerMixin {
	@Inject(method = "handleEntityEvent", at = @At("HEAD"))
	private void osmiumpvp$entityEvent(CallbackInfo ci, @Local(argsOnly = true) ClientboundEntityEventPacket packet) {
		Minecraft mc = Minecraft.getInstance();
		// The packet arrives on the network thread first and is handed to the game thread; count it there only.
		if (!mc.isSameThread() || mc.level == null) {
			return;
		}
		Entity entity = packet.getEntity(mc.level);
		if (entity != null) {
			Totems.onEntityEvent(entity, packet.getEventId());
		}
	}
}

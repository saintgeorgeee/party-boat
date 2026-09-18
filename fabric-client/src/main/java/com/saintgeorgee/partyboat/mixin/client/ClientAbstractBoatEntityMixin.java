package com.saintgeorgee.partyboat.mixin.client;

import com.saintgeorgee.partyboat.PartyBoatInputState;
import com.saintgeorgee.partyboat.client.PartyBoatClientState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.vehicle.AbstractBoatEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractBoatEntity.class)
public abstract class ClientAbstractBoatEntityMixin {
	@Inject(method = "updatePaddles", at = @At("HEAD"))
	private void partyboat$applySharedInputBeforeClientMovement(CallbackInfo ci) {
		MinecraftClient client = MinecraftClient.getInstance();
		if (client.player == null) {
			return;
		}
		AbstractBoatEntity boat = (AbstractBoatEntity) (Object) this;
		if (client.player.getVehicle() != boat || boat.getControllingPassenger() != client.player) {
			return;
		}
		PartyBoatInputState vanillaInput = new PartyBoatInputState(
				client.options.forwardKey.isPressed(),
				client.options.backKey.isPressed(),
				client.options.leftKey.isPressed(),
				client.options.rightKey.isPressed());
		PartyBoatInputState sharedInput = PartyBoatClientState.inputForBoat(boat.getId(), vanillaInput);
		boat.setInputs(sharedInput.left(), sharedInput.right(), sharedInput.forward(), sharedInput.back());
	}
}

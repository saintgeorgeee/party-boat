package com.saintgeorgee.partyboat.mixin.client;

import com.saintgeorgee.partyboat.PartyBoatCombinedInputPayload;
import com.saintgeorgee.partyboat.PartyBoatProtocol;
import com.saintgeorgee.partyboat.client.PartyBoatClientState;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.client.MinecraftClient;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.listener.ClientCommonPacketListener;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.network.packet.s2c.common.CustomPayloadS2CPacket;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(CustomPayloadS2CPacket.class)
public abstract class PluginPayloadS2CPacketMixin {
	@ModifyArg(
			method = "<clinit>",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/network/packet/CustomPayload;createCodec(Lnet/minecraft/network/packet/CustomPayload$CodecFactory;Ljava/util/List;)Lnet/minecraft/network/codec/PacketCodec;"),
			index = 0)
	private static CustomPayload.CodecFactory<RegistryByteBuf> partyboat$decodePaperPayload(
			CustomPayload.CodecFactory<RegistryByteBuf> original) {
		return (Identifier id) -> PartyBoatProtocol.COMBINED_INPUT.equals(id)
				? PartyBoatCombinedInputPayload.CODEC
				: original.create(id);
	}

	@Shadow
	public abstract CustomPayload payload();

	@Inject(method = "apply", at = @At("HEAD"), cancellable = true)
	private void partyboat$handlePaperPayload(ClientCommonPacketListener listener, CallbackInfo ci) {
		if (payload() instanceof PartyBoatCombinedInputPayload combinedInput) {
			MinecraftClient client = MinecraftClient.getInstance();
			client.execute(() -> {
				if (client.getNetworkHandler() == listener) {
					PartyBoatClientState.receiveCombinedInput(combinedInput.boatEntityId(), combinedInput.input(), combinedInput.hostSteers());
				}
			});
			ci.cancel();
		}
	}
}

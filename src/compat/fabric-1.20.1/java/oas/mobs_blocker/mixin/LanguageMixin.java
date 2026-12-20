package oas.mobs_blocker.mixin;

import net.minecraft.network.protocol.game.ServerboundClientInformationPacket;
import net.minecraft.server.level.ServerPlayer;
import oas.mobs_blocker.fabric.LanguageHolder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 1.20.1 receives the language of the player and throws it away. */
@Mixin(ServerPlayer.class)
abstract class LanguageMixin implements LanguageHolder {
    @Unique
    private String mobsblocker$language = "en_us";

    @Inject(method = "updateOptions", at = @At("HEAD"))
    private void mobsblocker$keep(ServerboundClientInformationPacket packet, CallbackInfo info) {
        mobsblocker$language = packet.language();
    }

    @Override
    public String mobsblocker$language() {
        return mobsblocker$language;
    }
}

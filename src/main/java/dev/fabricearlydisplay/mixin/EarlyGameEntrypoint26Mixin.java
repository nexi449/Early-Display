package dev.fabricearlydisplay.mixin;

import dev.fabricearlydisplay.internal.LoaderStartupBridge;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

import java.io.File;

@Pseudo
@Mixin(targets = "net.minecraft.client.Minecraft", remap = false)
abstract class EarlyGameEntrypoint26Mixin {
    @WrapOperation(
            method = "<init>",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/fabricmc/loader/impl/game/minecraft/Hooks;startClient(Ljava/io/File;Ljava/lang/Object;)V",
                    remap = false
            ),
            remap = false,
            require = 1
    )
    private void fabricEarlyDisplay$loadMods(File runDir, Object gameInstance, Operation<Void> original) {
        LoaderStartupBridge.startClient(runDir, gameInstance);
    }
}

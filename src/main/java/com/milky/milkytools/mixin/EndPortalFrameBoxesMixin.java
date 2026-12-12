package com.milky.milkytools.mixin;

import com.milky.milkytools.features.EndPortalFrameBoxes;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.debug.DebugRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 在世界渲染阶段（DebugRenderer.emitGizmos）把末地传送门框架的方框交给 Gizmo 系统绘制，
 * 与试炼/紫水晶/黑曜石描框使用同一渲染通道。
 */
@Mixin(DebugRenderer.class)
public class EndPortalFrameBoxesMixin {

    @Inject(method = "emitGizmos", at = @At("TAIL"))
    private void milkytools$drawEndPortalFrameBoxes(Frustum frustum, double camX, double camY, double camZ,
                                                    float partialTick, CallbackInfo ci) {
        EndPortalFrameBoxes.onRenderGizmos();
    }
}

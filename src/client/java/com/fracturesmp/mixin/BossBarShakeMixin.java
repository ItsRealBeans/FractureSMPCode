package com.fracturesmp.mixin;

import java.util.Random;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.BossHealthOverlay;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.world.BossEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BossHealthOverlay.class)
public abstract class BossBarShakeMixin {

    // How far the bar can move, in GUI pixels. 1 = slight. 2 = strong.
    @Unique
    private static final int SHAKE = 1;

    // Flame art: number of frames, size, and where it sits relative to the bar.
    @Unique
    private static final int FRAMES = 21;
    @Unique
    private static final int FLAME_WIDTH = 214;
    @Unique
    private static final int FLAME_HEIGHT = 37;
    @Unique
    private static final int FLAME_LEFT = 16;
    @Unique
    private static final int FLAME_TOP = 24;
    // Milliseconds per flame frame. Lower = faster.
    @Unique
    private static final long FRAME_MILLIS = 55L;

    @Unique
    private static final Identifier[] FLAME_BACK = new Identifier[FRAMES];
    @Unique
    private static final Identifier[] FLAME_FRONT = new Identifier[FRAMES];

    static {
        for (int i = 0; i < FRAMES; i++) {
            FLAME_BACK[i] = Identifier.fromNamespaceAndPath("fracturesmp", "boss_bar/flame_back_" + i);
            FLAME_FRONT[i] = Identifier.fromNamespaceAndPath("fracturesmp", "boss_bar/flame_front_" + i);
        }
    }

    // Stops the shake from triggering itself when it redraws the bar.
    @Unique
    private boolean fracture$shaking = false;

    @Shadow
    protected abstract void extractBar(GuiGraphicsExtractor graphics, int x, int y, BossEvent event);

    // Only the Fracture tier's bar uses the notched-20 style, so only it shakes and burns.
    @Inject(method = "extractBar(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IILnet/minecraft/world/BossEvent;)V",
            at = @At("HEAD"), cancellable = true)
    private void fracture$shake(GuiGraphicsExtractor graphics, int x, int y, BossEvent event, CallbackInfo ci) {
        if (fracture$shaking || event.getOverlay() != BossEvent.BossBarOverlay.NOTCHED_20) {
            return;
        }
        long now = System.currentTimeMillis();

        // A new random jitter about every 45 milliseconds.
        Random random = new Random(now / 45L);
        int dx = random.nextInt(2 * SHAKE + 1) - SHAKE;
        int dy = random.nextInt(2 * SHAKE + 1) - SHAKE;

        int frame = (int) ((now / FRAME_MILLIS) % FRAMES);
        int flameX = x + dx - FLAME_LEFT;
        int flameY = y + dy - FLAME_TOP;

        fracture$shaking = true;
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, FLAME_BACK[frame],
                flameX, flameY, FLAME_WIDTH, FLAME_HEIGHT);
        extractBar(graphics, x + dx, y + dy, event);
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, FLAME_FRONT[frame],
                flameX, flameY, FLAME_WIDTH, FLAME_HEIGHT);
        fracture$shaking = false;
        ci.cancel();
    }
}
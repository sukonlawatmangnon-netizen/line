package com.forgottengreat.client;

import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;

/** Looping, non-positional boss theme that fades in / out. */
public class BossMusic extends AbstractTickableSoundInstance {
    public final int phase;
    private boolean fading;
    private final float max;

    public BossMusic(SoundEvent ev, int phase, float max) {
        super(ev, SoundSource.MUSIC, SoundInstance.createUnseededRandom());
        this.phase = phase;
        this.max = max;
        this.looping = true;
        this.delay = 0;
        this.volume = 0.01F;
        this.relative = true;
        this.attenuation = Attenuation.NONE;
    }

    public void fadeOut() { fading = true; }

    @Override
    public void tick() {
        if (fading) {
            volume -= 0.025F;
            if (volume <= 0F) stop();
        } else if (volume < max) {
            volume = Math.min(max, volume + 0.02F);
        }
    }
}

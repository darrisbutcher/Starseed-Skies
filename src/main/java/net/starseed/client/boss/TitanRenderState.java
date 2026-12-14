package net.starseed.client.boss;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

public class TitanRenderState extends LivingEntityRenderState {
    public int move;
    /** Ticks into the move, with the part of a tick. */
    public float moveTime;
    public boolean angry;
}

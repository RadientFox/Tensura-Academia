package com.radient.tensuraacadamia.regestry;

import net.minecraft.world.level.GameRules;

public final class MHAGameRules {
    public static final GameRules.Key<GameRules.BooleanValue> EXPLOSION_BREAKS_BLOCKS = GameRules.register(
            "explosionQuirkBreaksBlocks", GameRules.Category.MISC, GameRules.BooleanValue.create(false));

    private MHAGameRules() {
    }

    public static void init() {
    }
}

package me.aic1x.gladiators.Core;

import java.util.EnumSet;
import java.util.Set;

public enum GameState {
    IDLE,
    STARTING,
    KIT_SELECT,
    FIGHTING,
    SUDDEN_DEATH,
    ENDED;

    private EnumSet<GameState> allowedNext;

    static {
        IDLE.allowedNext = EnumSet.of(STARTING);
        STARTING.allowedNext = EnumSet.of(KIT_SELECT);
        KIT_SELECT.allowedNext = EnumSet.of(FIGHTING);
        FIGHTING.allowedNext = EnumSet.of(SUDDEN_DEATH, ENDED);
        SUDDEN_DEATH.allowedNext = EnumSet.of(ENDED);
        ENDED.allowedNext = EnumSet.of(IDLE);
    }

    public boolean canTransitionTo(GameState next){
        return allowedNext.contains(next);
    }
}

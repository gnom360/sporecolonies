package com.sporecolonies.ai;

import com.sporecolonies.entity.HumanNpcEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;

/** Скиталец подходит к игроку и просится к нему на базу (снизу экрана). */
public class AskToJoinPlayerGoal extends Goal {
    private final HumanNpcEntity npc;
    private Player player;

    public AskToJoinPlayerGoal(HumanNpcEntity npc) {
        this.npc = npc;
    }

    @Override
    public boolean canUse() {
        if (npc.isRecruited() || npc.hasAskedToJoin()) return false;
        Player nearest = npc.level().getNearestPlayer(npc, 12.0D);
        if (nearest == null || nearest.isSpectator()) return false;
        this.player = nearest;
        return true;
    }

    @Override
    public void start() {
        npc.setAskedToJoin(true);
        npc.getNavigation().moveTo(player, 1.0D);
        npc.sayBottom(player, "sporecolonies.dialogue.ask_join", npc.getDisplayName().getString());
    }
}

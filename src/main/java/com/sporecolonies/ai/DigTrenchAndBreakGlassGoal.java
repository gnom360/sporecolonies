package com.sporecolonies.ai;

import com.sporecolonies.entity.HumanNpcEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Копает окоп (2 блока глубиной) и выбивает стёкла вокруг позиции. */
public class DigTrenchAndBreakGlassGoal extends Goal {
    private final HumanNpcEntity npc;
    private int cooldown = 80;
    private boolean done = false;

    public DigTrenchAndBreakGlassGoal(HumanNpcEntity npc) {
        this.npc = npc;
    }

    @Override
    public boolean canUse() {
        if (done || npc.getTarget() != null) return false;
        if (cooldown-- > 0) return false;
        cooldown = 200;
        return true;
    }

    @Override
    public void start() {
        Level level = npc.level();
        BlockPos base = npc.blockPosition();

        // Выбиваем окна (стекло и стеклянные панели) в радиусе 4 блоков
        for (BlockPos pos : BlockPos.betweenClosed(base.offset(-4, -1, -4), base.offset(4, 3, 4))) {
            BlockState state = level.getBlockState(pos);
            if (state.is(Blocks.GLASS) || state.is(Blocks.GLASS_PANE)) {
                level.destroyBlock(pos, false);
            }
        }

        // Копаем небольшую траншею перед позицией
        for (int dx = -2; dx <= 2; dx++) {
            BlockPos trenchTop = base.offset(dx, -1, 3);
            if (!level.getBlockState(trenchTop).isAir() && level.getBlockState(trenchTop).getDestroySpeed(level, trenchTop) >= 0) {
                level.destroyBlock(trenchTop, false);
                level.destroyBlock(trenchTop.below(), false);
            }
        }

        npc.sayNearbyBottom(16.0D, "sporecolonies.dialogue.trench_done");
        done = true;
    }
}

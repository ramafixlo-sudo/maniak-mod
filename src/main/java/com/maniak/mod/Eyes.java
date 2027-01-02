package com.maniak.mod;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/** A morphed player looks at the world from the head of the morph, not from a man's height. */
@Mod.EventBusSubscriber(modid = ManiakMod.ID)
public class Eyes {
    private static final String RAISED = "maniakEyes";

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void tick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        EntityPlayer p = e.player;
        float eye = p.isSpectator() || p.isPlayerSleeping() || p.isRiding() || p.height < 0.65F
                ? 0 : Morphs.eye(p);
        if (eye > 0) {
            // under a low ceiling the head ducks instead of ending up inside the block
            while (eye > 1.62F && p.world.getBlockState(new BlockPos(p.posX, p.posY + eye + 0.1, p.posZ)).isNormalCube()) {
                eye -= 0.1F;
            }
            p.eyeHeight = eye;
            p.getEntityData().setBoolean(RAISED, true);
        } else if (p.getEntityData().getBoolean(RAISED)) {
            p.getEntityData().setBoolean(RAISED, false);
            p.eyeHeight = p.getDefaultEyeHeight();
        }
    }
}

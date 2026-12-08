package dev.nyan.spearmace;

import net.minecraft.client.input.Input;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.util.math.Vec3d;

/** Converte a direção desejada (mundo) em entrada analógica usando o yaw atual. Este bot pula; nunca agacha. */
public final class SmMovement {
    private float curF, curS;

    public void release() { curF = curS = 0; }

    /** END_CLIENT_TICK: sprint constante. */
    public void tick(SmState s) {
        ClientPlayerEntity p = s.self;
        if (s.move.sprint && curF > 0.5f && !p.isUsingItem() && !p.isSneaking() && !p.horizontalCollision
                && p.getHungerManager().getFoodLevel() > 6) p.setSprinting(true);
    }

    /** Fim de Input.tick (KeyboardInputMixin). */
    public void apply(Input in, ClientPlayerEntity p, SmState s) {
        Vec3d d = s.move.dir;
        double yaw = Math.toRadians(p.getYaw());
        float sin = (float) Math.sin(yaw), cos = (float) Math.cos(yaw);
        float tf = (float) (-d.x * sin + d.z * cos);
        float ts = (float) (d.x * cos + d.z * sin);
        curF += (tf - curF) * 0.6f;
        curS += (ts - curS) * 0.6f;
        in.movementForward = curF;
        in.movementSideways = curS;
        in.pressingForward = curF > 0.1f;
        in.pressingBack = curF < -0.1f;
        in.pressingLeft = curS > 0.1f;
        in.pressingRight = curS < -0.1f;
        in.jumping = s.move.jump;
        in.sneaking = false;
    }
}

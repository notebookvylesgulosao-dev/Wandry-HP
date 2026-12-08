package dev.nyan.bot;

import dev.nyan.module.BotSettingsModule;
import net.minecraft.client.input.Input;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.util.math.Vec3d;

/**
 * Converte a direção desejada (mundo) em entrada de movimento analógica, usando o yaw ATUAL no momento do
 * KeyboardInput.tick (assim câmera e movimento ficam sincronizados mesmo com a câmera ainda girando).
 * Nunca pula nem agacha.
 */
public final class MovementController {
    private float curF, curS;

    public void release() { curF = curS = 0; }

    /** END_CLIENT_TICK: sprint. */
    public void tick(SimulationState s) {
        ClientPlayerEntity p = s.self;
        if (s.move.sprint && curF > 0.6f && !p.isUsingItem() && !p.isSneaking() && !p.horizontalCollision
                && p.getHungerManager().getFoodLevel() > 6) p.setSprinting(true);
    }

    /** Chamado pelo KeyboardInputMixin ao fim de Input.tick, a cada tick do jogador. */
    public void apply(Input in, ClientPlayerEntity p, SimulationState s) {
        Vec3d d = s.move.dir;
        double yaw = Math.toRadians(p.getYaw());
        float sin = (float) Math.sin(yaw), cos = (float) Math.cos(yaw);
        float tf = (float) (-d.x * sin + d.z * cos);   // componente "frente"
        float ts = (float) (d.x * cos + d.z * sin);    // componente "esquerda" (+)
        double ramp = BotSettingsModule.i("move_ramp_ms") * SkillTier.current().ramp;
        float k = ramp <= 0 ? 1f : (float) Math.min(1.0, 50.0 / ramp);
        curF += (tf - curF) * k;
        curS += (ts - curS) * k;
        in.movementForward = curF;
        in.movementSideways = curS;
        in.pressingForward = curF > 0.1f;
        in.pressingBack = curF < -0.1f;
        in.pressingLeft = curS > 0.1f;
        in.pressingRight = curS < -0.1f;
        in.jumping = false;   // regra do bot: não pular
        in.sneaking = false;
    }
}

package com.lanzr.hexranthought.casting;

import at.petrak.hexcasting.api.casting.eval.env.PackagedItemCastEnv;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.Vec3;

public final class EchoArtifactCastEnv extends PackagedItemCastEnv {
    private final Vec3 eyePosition;
    private final Vec3 lookDirection;

    public EchoArtifactCastEnv(ServerPlayer player, InteractionHand hand, Vec3 eyePosition, Vec3 lookDirection) {
        super(player, hand);
        this.eyePosition = eyePosition;
        this.lookDirection = lookDirection;
    }

    public Vec3 eyePosition() {
        return eyePosition;
    }

    public Vec3 lookDirection() {
        return lookDirection;
    }
}

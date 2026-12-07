package com.lanzr.hexranthought.casting;

import at.petrak.hexcasting.api.casting.castables.ConstMediaAction;
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment;
import at.petrak.hexcasting.api.casting.eval.OperationResult;
import at.petrak.hexcasting.api.casting.eval.vm.CastingImage;
import at.petrak.hexcasting.api.casting.eval.vm.SpellContinuation;
import at.petrak.hexcasting.api.casting.iota.Iota;
import at.petrak.hexcasting.api.casting.iota.Vec3Iota;
import at.petrak.hexcasting.api.casting.mishaps.MishapDisallowedSpell;

import java.util.List;

public record EchoPoseAction(Source source) implements ConstMediaAction {
    public enum Source { EYE_POSITION, LOOK_DIRECTION }

    @Override public int getArgc() { return 0; }

    @Override public long getMediaCost() { return 0; }

    @Override public List<Iota> execute(List<? extends Iota> args, CastingEnvironment env) {
        if (!(env instanceof EchoArtifactCastEnv echo)) {
            throw new MishapDisallowedSpell("echo_artifact_required", null);
        }
        return List.of(new Vec3Iota(switch (source) {
            case EYE_POSITION -> echo.eyePosition();
            case LOOK_DIRECTION -> echo.lookDirection();
        }));
    }

    @Override public CostMediaActionResult executeWithOpCount(List<? extends Iota> args, CastingEnvironment env) {
        return ConstMediaAction.DefaultImpls.executeWithOpCount(this, args, env);
    }

    @Override public OperationResult operate(CastingEnvironment env, CastingImage image, SpellContinuation continuation) {
        return ConstMediaAction.DefaultImpls.operate(this, env, image, continuation);
    }
}

package com.necro.sos.encounters.common.util;

import com.cobblemon.mod.common.api.battles.model.PokemonBattle;
import com.necro.asymmetric.battles.common.util.AsymmetricUtils;
import org.jetbrains.annotations.NotNull;

public class SOSEncountersUtils {
    public static boolean isSOSBattle(@NotNull PokemonBattle battle) {
        return battle.getFormat().getBattleType().getActorsPerSide() > 1 && battle.isPvW() && !AsymmetricUtils.formatStartsWith(battle, "raid_");
    }
}

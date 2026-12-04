package com.necro.sos.encounters.common.config;

import com.cobblemon.mod.common.api.pokemon.PokemonProperties;
import com.cobblemon.mod.common.api.pokemon.feature.FlagSpeciesFeature;
import com.cobblemon.mod.common.api.properties.CustomPokemonProperty;
import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import com.cobblemon.mod.common.pokemon.properties.AspectPropertyType;
import com.necro.asymmetric.battles.common.util.PropertyExtractors;
import com.necro.sos.encounters.common.SOSEncounters;
import net.minecraft.resources.ResourceLocation;

import java.util.*;

public class ConfigCache {
    private static final NavigableMap<Integer, Double> CALL_RATES = new TreeMap<>();
    private static final NavigableMap<Integer, Integer> IV_CHAIN_THRESHOLDS = new TreeMap<>();
    private static final NavigableMap<Integer, Integer> SHINY_CHAIN_THRESHOLDS = new TreeMap<>();
    private static final NavigableMap<Integer, Double> HA_CHAIN_THRESHOLDS = new TreeMap<>();

    private static final Map<String, List<PokemonProperties>> POKEMON_BLACKLIST = new HashMap<>();
    private static final Set<CustomPokemonProperty> ASPECT_BLACKLIST = new HashSet<>();
    private static final Set<ResourceLocation> DIMENSION_BLACKLIST = new HashSet<>();

    public static void init() {
        if (!CALL_RATES.containsKey(0)) CALL_RATES.put(0, 0.0);
        if (!IV_CHAIN_THRESHOLDS.containsKey(0)) IV_CHAIN_THRESHOLDS.put(0, 0);
        if (!SHINY_CHAIN_THRESHOLDS.containsKey(0)) SHINY_CHAIN_THRESHOLDS.put(0, 1);
        if (!HA_CHAIN_THRESHOLDS.containsKey(0)) HA_CHAIN_THRESHOLDS.put(0, 0.0);

        CALL_RATES.putAll(SOSEncounters.CONFIG.SPAWNING.call_rates);
        IV_CHAIN_THRESHOLDS.putAll(SOSEncounters.CONFIG.CHAINING.iv_thresholds);
        SHINY_CHAIN_THRESHOLDS.putAll(SOSEncounters.CONFIG.CHAINING.shiny_thresholds);
        HA_CHAIN_THRESHOLDS.putAll(SOSEncounters.CONFIG.CHAINING.ha_thresholds);

        Arrays.stream(SOSEncounters.CONFIG.SPAWNING.pokemon_blacklist)
            .map(properties -> {
                PokemonProperties props = PokemonProperties.Companion.parse(properties, " ", "=");
                if (props.getSpecies() == null) {
                    SOSEncounters.LOGGER.warn("Invalid species in Pokémon blacklist: {}", properties);
                    return null;
                }
                return props;
            })
            .forEach(properties -> {
                if (properties == null) return;
                List<PokemonProperties> map = POKEMON_BLACKLIST.computeIfAbsent(properties.getSpecies().toLowerCase(Locale.ROOT), species -> new ArrayList<>());
                map.add(properties);
            });
        ASPECT_BLACKLIST.addAll(Arrays.stream(SOSEncounters.CONFIG.SPAWNING.aspects_blacklist)
            .map(AspectPropertyType.INSTANCE::fromString)
            .toList()
        );
        DIMENSION_BLACKLIST.addAll(Arrays.stream(SOSEncounters.CONFIG.SPAWNING.dimension_blacklist)
            .map(ResourceLocation::parse)
            .toList()
        );
    }

    public static void onServerStarted() {
        Arrays.stream(SOSEncounters.CONFIG.SPAWNING.spawn_overrides).forEach(SOSSettingsAdapter::registerSpawnDetails);
    }

    public static boolean canSOS(PokemonEntity pokemonEntity) {
        if (isLabelBlacklisted(pokemonEntity)) return false;
        else if (isPropertyBlacklisted(pokemonEntity)) return false;
        else if (isDimensionBlacklisted(pokemonEntity)) return false;
        else if (isAspectBlacklisted(pokemonEntity)) return false;
        FlagSpeciesFeature feature = pokemonEntity.getPokemon().getFeature("can_sos");
        return feature == null || feature.getEnabled();
    }

    public static double callRate(int catchRate) {
        return CALL_RATES.floorEntry(catchRate).getValue();
    }

    public static int minIvs(int chain) {
        return IV_CHAIN_THRESHOLDS.floorEntry(chain).getValue();
    }

    public static int shinyRolls(int chain) {
        return SHINY_CHAIN_THRESHOLDS.floorEntry(chain).getValue();
    }

    public static double haRate(int chain) {
        return HA_CHAIN_THRESHOLDS.floorEntry(chain).getValue();
    }

    private static boolean isLabelBlacklisted(PokemonEntity pokemonEntity) {
        return Arrays.stream(SOSEncounters.CONFIG.SPAWNING.label_blacklist).anyMatch(label -> pokemonEntity.getPokemon().hasLabels(label));
    }

    private static boolean isPropertyBlacklisted(PokemonEntity pokemonEntity) {
        List<PokemonProperties> blacklist = POKEMON_BLACKLIST.get(pokemonEntity.getPokemon().getSpecies().getResourceIdentifier().getPath());
        if (blacklist == null) return false;
        PokemonProperties check = pokemonEntity.getPokemon().createPokemonProperties(PropertyExtractors.LONG_EXTRACTOR);
        check.setAspects(pokemonEntity.getAspects());
        return blacklist.stream().anyMatch(properties -> properties.isSubSetOf(check) && check.getAspects().containsAll(properties.getAspects()));
    }

    private static boolean isAspectBlacklisted(PokemonEntity pokemonEntity) {
        return ASPECT_BLACKLIST.stream().anyMatch(aspect -> aspect.matches(pokemonEntity));
    }

    private static boolean isDimensionBlacklisted(PokemonEntity pokemonEntity) {
        return DIMENSION_BLACKLIST.contains(pokemonEntity.level().dimension().location());
    }
}

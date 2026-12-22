package com.gearsmith;

import java.util.Locale;
import java.util.Set;

/** Conservative main-game scope. No temporary equipment recommendation or aliasing. */
final class GearSmithRestrictedGear
{
    private GearSmithRestrictedGear() {}
    // Beta-only bow states plus unresolved mode-specific entries: remain quarantined
    // until the exact main-game ID and acquisition rules can be confirmed.
    private static final Set<Integer> QUARANTINE = Set.of(26237,26239,33038,33041,33172,4041,4042);

    // User policy: Third Age is intentionally outside progression recommendations.
    private static final Set<Integer> THIRD_AGE = Set.of(10330,10332,10334,10336,10338,10340,10342,10344,10346,10348,10350,10352,12422,12424,12426,12437,20011,20014,23185,23242,23336,23339,23342,23345,28226);

    static boolean excludedByPolicy(int id, String name)
    {
        if (THIRD_AGE.contains(id)) return true;
        String n = name == null ? "" : name.toLowerCase(Locale.ROOT);
        return n.matches(".*\\b(?:3rd|third)[\\s_-]+age\\b.*");
    }

    static boolean blocked(int id, String name)
    {
        if (QUARANTINE.contains(id) || excludedByPolicy(id,name)) return true;
        String n = name == null ? "" : name.toLowerCase(Locale.ROOT).trim();
        return n.matches(".*(?:\\((?:lms|beta|deadman|league|leagues|mangled)\\)|\\b(?:deadman mode|last man standing)\\b).*");
    }

    static boolean unsupportedWorld(String type)
    {
        return Set.of("DEADMAN","SEASONAL","TOURNAMENT_WORLD","BETA_WORLD","PVP_ARENA","QUEST_SPEEDRUNNING","NOSAVE_MODE").contains(type);
    }
}

package com.gearsmith;

import java.util.Set;
import java.util.List;

/** Equipment whose defining effects cannot be represented by raw stat gain. */
final class GearSmithSpecialistGear
{
    private static final Set<Integer> IDS = Set.of(21015,25975,12601,13202,20997,
            22542,22545,27657,27660,22547,22550,27652,27655,22552,22555,27662,27665,27676,27679);
    private static final Set<Integer> HASTAE = Set.of(11367,11369,11371,11373,11375,11377,22731,11889,22978);
    private GearSmithSpecialistGear() {}
    static boolean protectedRing(int id) { return id == 25975 || id == 12601 || id == 13202; }
    static boolean advisory(int id) { return IDS.contains(id); }
    static boolean barbarianSmithingRequired(int id) { return HASTAE.contains(id); }

    static String readiness(int id, GearSmithPlayerProfile profile)
    {
        switch (id)
        {
            case 21015: return "Dinh's bulwark — Chambers of Xeric. Two-handed; requires 75 Attack and 75 Defence. Block/pummel and defence-based effects are not scored.";
            case 20997: return "Twisted bow — Chambers of Xeric. Requires 85 Ranged; uses arrows. Target Magic scaling is not scored; arrow swaps are not compared.";
            case 22542: case 22545: return "Viggora's chainmace — revenant drop; 60 Attack. Revenant ether and Wilderness target bonus are not scored. Check charges in-game.";
            case 27657: case 27660: return "Ursine chainmace — combine Viggora's chainmace with claws of Callisto; 70 Attack. Revenant ether upkeep and Wilderness bonus not scored.";
            case 22547: case 22550: return "Craw's bow — revenant drop; 60 Ranged. Uses revenant ether, not external arrows; charges not checked.";
            case 27652: case 27655: return "Webweaver bow — combine Craw's bow with fangs of Venenatis; 70 Ranged. Uses revenant ether, not external arrows; charges not checked.";
            case 22552: case 22555: return "Thammaron's sceptre — revenant drop; 60 Magic. Revenant ether and Wilderness effect not scored.";
            case 27662: case 27665: case 27676: case 27679: return "Accursed sceptre — combine Thammaron's sceptre with skull of Vet'ion; 70 Magic. Charged effects and mode-specific spell costs not scored.";
            default: return "";
        }
    }

    static String ownedNotes(GearSmithOwnership own, GearSmithPlayerProfile p, int weapon)
    {
        if (!p.isMembersWorld()) return "";
        StringBuilder out = new StringBuilder();
        for (int id : List.of(21015,20997,22542,27657,22547,27652,22552,27662,25975,13202,12601))
        {
            if (id == weapon || own.source(id,1) == null) continue;
            String note;
            if (id == 25975) note = "Lightbearer — Tombs of Amascut; special attack regeneration is not scored.";
            else if (id == 12601 || id == 13202) note = "Ring of the gods — Vet'ion/Calvar'ion; prayer utility is not fully scored.";
            else note = readiness(id,p);
            out.append("Owned specialist: ").append(note).append("\n");
        }
        return out.toString();
    }
}

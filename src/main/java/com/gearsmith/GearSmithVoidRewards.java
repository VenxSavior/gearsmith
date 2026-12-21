package com.gearsmith;

import java.util.ArrayList;
import java.util.List;
import net.runelite.api.Skill;

/** Whole-set progression, not a partial-set stat or GP recommendation. */
final class GearSmithVoidRewards
{
    private GearSmithVoidRewards() {}

    static String describe(GearSmithPlayerProfile profile, GearSmithOwnership ownership,
                           GearSmithCombatStyle style)
    {
        if (!profile.isMembersWorld()) return "";
        int helm = style.isMelee() ? 11665 : style == GearSmithCombatStyle.MAGIC ? 11663 : 11664;
        String name = style.isMelee() ? "Melee" : style == GearSmithCombatStyle.MAGIC ? "Magic" : "Ranged";
        boolean eliteTop = ownership.source(13072, 1) != null;
        boolean eliteRobe = ownership.source(13073, 1) != null;
        boolean head = ownership.source(helm, 1) != null;
        boolean top = eliteTop || ownership.source(8839, 1) != null;
        boolean robe = eliteRobe || ownership.source(8840, 1) != null;
        boolean gloves = ownership.source(8842, 1) != null;
        int verified = (head ? 1 : 0) + (top ? 1 : 0) + (robe ? 1 : 0) + (gloves ? 1 : 0);
        List<String> missing = new ArrayList<>();
        for (Skill skill : new Skill[]{Skill.ATTACK, Skill.STRENGTH, Skill.DEFENCE,
                Skill.HITPOINTS, Skill.RANGED, Skill.MAGIC, Skill.PRAYER})
        {
            int required = skill == Skill.PRAYER ? 22 : 42;
            int current = profile.getLevel(skill);
            if (current < required)
                missing.add(required + " " + skill + " (current: " + (current < 0 ? "unknown" : current) + ")");
        }
        if (verified == 4 && eliteTop && eliteRobe && missing.isEmpty())
            return "VOID KNIGHT SET (" + name + ")\nElite set pieces verified. Set effects are not ranked.\n\n";

        StringBuilder result = new StringBuilder("VOID KNIGHT SET (").append(name).append(")\n");
        result.append("Pest Control goal; not a GP purchase or individual slot upgrade.\n")
              .append("Verified pieces: ").append(verified).append("/4. ");
        if (verified < 4)
        {
            int points = (head ? 0 : 200) + (top ? 0 : 250) + (robe ? 0 : 250) + (gloves ? 0 : 150);
            result.append("Unverified: ");
            List<String> pieces = new ArrayList<>();
            if (!head) pieces.add(name + " helm");
            if (!top) pieces.add("top");
            if (!robe) pieces.add("robe");
            if (!gloves) pieces.add("gloves");
            result.append(String.join(", ", pieces)).append(".\n")
                  .append("Up to ").append(points).append(" purchase points for unverified pieces (850 for a fresh set).\n");
        }
        else result.append("Base set pieces verified.\n");
        if (!missing.isEmpty()) result.append("Equip requirements: ").append(String.join(", ", missing)).append(".\n");
        else result.append("Tracked equip levels met.\n");
        int elitePoints = (eliteTop ? 0 : 200) + (eliteRobe ? 0 : 200);
        if (elitePoints > 0)
        {
            boolean hard = profile.getDiaries().isRewardClaimed(GearSmithDiaryProgress.Region.WESTERN,
                    GearSmithDiaryProgress.Tier.HARD);
            result.append("Elite upgrade: ").append(elitePoints)
                  .append(" additional points for unverified elite pieces; ")
                  .append(hard ? "Hard Western Provinces diary reward claimed."
                          : "Hard Western Provinces diary reward not verified.").append("\n");
        }
        result.append("Current point balance and storage outside checked containers are unknown. Set bonuses are not ranked.\n\n");
        return result.toString();
    }
}

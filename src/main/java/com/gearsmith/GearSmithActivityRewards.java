package com.gearsmith;

import java.util.Map;
import java.util.List;
import net.runelite.api.Skill;
import net.runelite.api.Quest;
import net.runelite.api.QuestState;

/** Earnable rewards are never treated as zero-GP available unless observed. */
final class GearSmithActivityRewards
{
    static final class Goal
    {
        final int order;
        final String route;
        Goal(int order, String route)
        {
            this.order = order;
            this.route = route;
        }
    }

    static final Map<Integer, Goal> GOALS = Map.ofEntries(
        Map.entry(6570, new Goal(10, "Earn or reclaim through the Fight Caves (TzTok-Jad).")),
        Map.entry(21295, new Goal(20, "Inferno (TzKal-Zuk); entry unlock requires surrendering a Fire cape.")),
        Map.entry(10551, new Goal(10, "Barbarian Assault: 375 honour points in each role and a Penance Queen kill.")),
        Map.entry(12954, new Goal(10, "Warriors' Guild basement cyclopes; show rune defender to Lorelai to unlock basement access.")),
        Map.entry(22322, new Goal(20, "Combine a Dragon defender with an Avernic defender hilt. Hilt cost not included.")),
        Map.entry(22109, new Goal(10, "Ava: Vorkath's head, 75 mithril arrows, and accumulator or 4,999 GP. Animal Magnetism also required.")),
        Map.entry(28947, new Goal(20, "Fortis Colosseum (Sol Heredit); uncharged quiver.")),
        Map.entry(28951, new Goal(30, "Charge a Colosseum quiver with sunfire splinters; charging cost not included.")),
        Map.entry(28955, new Goal(40, "Bless a Colosseum quiver at a Shrine of Ralos with 150,000 sunfire splinters; cost not included.")),
        Map.entry(21791, new Goal(10, "Mage Arena II after unlocking the three god spells outside the arena.")),
        Map.entry(21793, new Goal(10, "Mage Arena II after unlocking the three god spells outside the arena.")),
        Map.entry(21795, new Goal(10, "Mage Arena II after unlocking the three god spells outside the arena.")),
        Map.entry(8844, new Goal(10, "Warriors' Guild upper-floor cyclopes; earn guild tokens and begin defender progression.")),
        Map.entry(8845, new Goal(10, "Warriors' Guild cyclopes; first earn a bronze defender and show it to Kamfreena.")),
        Map.entry(8846, new Goal(10, "Warriors' Guild cyclopes; first earn an iron defender and show it to Kamfreena.")),
        Map.entry(8847, new Goal(10, "Warriors' Guild cyclopes; first earn a steel defender and show it to Kamfreena.")),
        Map.entry(8848, new Goal(10, "Warriors' Guild cyclopes; first earn a black defender and show it to Kamfreena.")),
        Map.entry(8849, new Goal(10, "Warriors' Guild cyclopes; first earn a mithril defender and show it to Kamfreena.")),
        Map.entry(8850, new Goal(10, "Warriors' Guild cyclopes; first earn an adamant defender and show it to Kamfreena.")),
        Map.entry(2412, new Goal(5, "Mage Arena I: defeat Kolodion and claim the corresponding god cape from its statue.")),
        Map.entry(2413, new Goal(5, "Mage Arena I: defeat Kolodion and claim the corresponding god cape from its statue.")),
        Map.entry(2414, new Goal(5, "Mage Arena I: defeat Kolodion and claim the corresponding god cape from its statue.")),
        Map.entry(9096, new Goal(15, "Obtain during Lunar Diplomacy; after completion buy a replacement from the Oneiromancer. Replacement cost not included.")),
        Map.entry(9097, new Goal(15, "Obtain during Lunar Diplomacy; after completion buy a replacement from the Oneiromancer. Replacement cost not included.")),
        Map.entry(9098, new Goal(15, "Obtain during Lunar Diplomacy; after completion buy a replacement from the Oneiromancer. Replacement cost not included.")),
        Map.entry(9099, new Goal(15, "Obtain during Lunar Diplomacy; after completion buy a replacement from the Oneiromancer. Replacement cost not included.")),
        Map.entry(9100, new Goal(15, "Obtain during Lunar Diplomacy; after completion buy a replacement from the Oneiromancer. Replacement cost not included.")),
        Map.entry(9101, new Goal(15, "Obtain during Lunar Diplomacy; after completion buy a replacement from the Oneiromancer. Replacement cost not included.")),
        Map.entry(9102, new Goal(15, "Obtain during Lunar Diplomacy; after completion buy a replacement from the Oneiromancer. Replacement cost not included.")),
        Map.entry(9104, new Goal(15, "Obtain during Lunar Diplomacy; after completion buy a replacement from the Oneiromancer. Replacement cost not included."))
    );

    static boolean isGuildDefender(int itemId)
    {
        return (itemId >= 8844 && itemId <= 8850) || itemId == 12954;
    }

    // Acquisition access is not an equip requirement. Apply only to unseen
    // goals, not to a usable reward verified in inventory or open bank.
    static void addAcquisitionBlockers(int itemId, GearSmithPlayerProfile profile,
                                       List<String> missing)
    {
        if (isGuildDefender(itemId))
        {
            int attack = profile.getLevel(Skill.ATTACK);
            int strength = profile.getLevel(Skill.STRENGTH);
            if (attack < 99 && strength < 99 &&
                    (attack < 0 || strength < 0 || attack + strength < 130))
            {
                missing.add("Warriors' Guild access: 130 combined Attack + Strength or 99 in either"
                        + (attack < 0 || strength < 0 ? " (levels not checked)"
                        : " (current: " + attack + " + " + strength + " = " + (attack + strength) + ")"));
            }
        }
        else if ((itemId >= 9096 && itemId <= 9102) || itemId == 9104)
        {
            QuestState state = profile.getQuestState(Quest.LUNAR_DIPLOMACY);
            if (state == null)
                missing.add("Lunar Diplomacy progress not checked");
            else if (state == QuestState.NOT_STARTED)
                missing.add("Start Lunar Diplomacy and progress to equipment acquisition");
        }
    }

    private GearSmithActivityRewards() {}
}

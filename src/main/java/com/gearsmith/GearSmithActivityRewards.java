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
        Map.entry(1052, new Goal(10, "Legends Guild shop: 675 GP after Legends' Quest; acquisition not assumed.")),
        Map.entry(6106, new Goal(10, "Curse of the Empty Lord: obtain ghostly gear using a ring of visibility and ghostspeak amulet; acquisition not verified.")),
        Map.entry(6107, new Goal(10, "Curse of the Empty Lord: obtain ghostly gear using a ring of visibility and ghostspeak amulet; acquisition not verified.")),
        Map.entry(6108, new Goal(10, "Curse of the Empty Lord: obtain ghostly gear using a ring of visibility and ghostspeak amulet; acquisition not verified.")),
        Map.entry(6109, new Goal(10, "Curse of the Empty Lord: obtain ghostly gear using a ring of visibility and ghostspeak amulet; acquisition not verified.")),
        Map.entry(6110, new Goal(10, "Curse of the Empty Lord: obtain ghostly gear using a ring of visibility and ghostspeak amulet; acquisition not verified.")),
        Map.entry(6111, new Goal(10, "Curse of the Empty Lord: obtain ghostly gear using a ring of visibility and ghostspeak amulet; acquisition not verified.")),
        Map.entry(35, new Goal(10, "Merlin's Crystal: obtain from Lady of the Lake; reclaim cost not estimated.")),
        Map.entry(23987, new Goal(20, "Crystal halberd: complete Hard Western Provinces diary; obtain/charge a crystal weapon seed at a suitable vendor or singing bowl. Costs and charges not checked.")),
        Map.entry(10887, new Goal(15, "The Great Brain Robbery: defeat Barrelchest and pay Smith to repair the anchor. Reclaim costs not included.")),
        Map.entry(10581, new Goal(10, "Contact!: obtain the keris from Giant Scarab; reclaim from Osman/Selim if necessary.")),
        Map.entry(27021, new Goal(10, "Giants' Foundry: exchange 5,000 Foundry Reputation after Sleeping Giants.")),
        Map.entry(21752, new Goal(15, "Obtain a granite ring and imbue it through Nightmare Zone, Soul Wars or an imbue scroll. Base ring and point costs not included.")),
        Map.entry(3840, new Goal(15, "After Horror from the Deep, obtain the damaged Saradomin book and fill it with all four Saradomin pages. Book and pages not priced.")),
        Map.entry(12608, new Goal(15, "After Horror from the Deep, obtain the damaged Bandos book and fill it with all four Bandos pages. Book and pages not priced.")),
        Map.entry(11896, new Goal(10, "Castle Wars: exchange 40 tickets with Lanthus for the magic robe top.")),
        Map.entry(11897, new Goal(10, "Castle Wars: exchange 30 tickets with Lanthus for the magic robe legs.")),
        Map.entry(11898, new Goal(10, "Castle Wars: exchange 20 tickets with Lanthus for the magic hat.")),
        Map.entry(11899, new Goal(10, "Castle Wars: exchange 40 tickets with Lanthus for the ranged top.")),
        Map.entry(11900, new Goal(10, "Castle Wars: exchange 30 tickets with Lanthus for the ranged legs.")),
        Map.entry(11773, new Goal(15, "Obtain the Berserker ring and imbue it via Nightmare Zone, Soul Wars or an imbue scroll. Base ring and imbuing costs not included.")),
        Map.entry(11772, new Goal(15, "Obtain the Warrior ring and imbue it via Nightmare Zone, Soul Wars or an imbue scroll. Base ring and imbuing costs not included.")),
        Map.entry(11771, new Goal(15, "Obtain the Archers ring and imbue it via Nightmare Zone, Soul Wars or an imbue scroll. Base ring and imbuing costs not included.")),
        Map.entry(11770, new Goal(15, "Obtain the Seers ring and imbue it via Nightmare Zone, Soul Wars or an imbue scroll. Base ring and imbuing costs not included.")),
        Map.entry(12691, new Goal(15, "Obtain the Tyrannical ring and imbue it via Nightmare Zone, Soul Wars or an imbue scroll. Base ring and imbuing costs not included.")),
        Map.entry(12692, new Goal(15, "Obtain the Treasonous ring and imbue it via Nightmare Zone, Soul Wars or an imbue scroll. Base ring and imbuing costs not included.")),
        Map.entry(13202, new Goal(15, "Obtain a Ring of the gods and a holy wrench, then imbue using Nightmare Zone, Soul Wars or an imbue scroll. Component and point costs not included.")),
        Map.entry(19710, new Goal(15, "Obtain the Ring of suffering and imbue it via Nightmare Zone, Soul Wars or an imbue scroll. Base ring and imbuing costs not included.")),
        Map.entry(22981, new Goal(15, "Use hydra leather on the machinery in the Lithkren Vault after Dragon Slayer II. Leather cost not included.")),
        Map.entry(27624, new Goal(15, "Bring an ancient staff and the ancient icon from Phantom Muspah to Eblis. Staff cost not included.")),
        Map.entry(28260, new Goal(20, "Attach blood quartz from Vardorvis to an ancient sceptre. Boss access and component costs not included.")),
        Map.entry(28262, new Goal(20, "Attach ice quartz from Duke Sucellus to an ancient sceptre. Boss access and component costs not included.")),
        Map.entry(28264, new Goal(20, "Attach smoke quartz from the Leviathan to an ancient sceptre. Boss access and component costs not included.")),
        Map.entry(28266, new Goal(20, "Attach shadow quartz from the Whisperer to an ancient sceptre. Boss access and component costs not included.")),
        Map.entry(27251, new Goal(20, "Fortify Elidinis' ward with an arcane sigil and 10,000 soul runes. Requires 90 Prayer and 90 Smithing to create; component costs not included.")),
        Map.entry(12612, new Goal(15, "After Horror from the Deep, buy the damaged Ancient book and fill it with all four Ancient pages. Book and pages not priced.")),
        Map.entry(12788, new Goal(15, "Use a magic shortbow scroll on a magic shortbow. Scroll and base bow costs not included.")),
        Map.entry(12610, new Goal(15, "After Horror from the Deep, obtain the damaged Armadyl book and fill it with all four Armadyl pages. Book and pages not priced.")),
        Map.entry(3842, new Goal(15, "After Horror from the Deep, obtain the damaged Zamorak book and fill it with all four Zamorak pages. Book and pages not priced.")),
        Map.entry(3844, new Goal(15, "After Horror from the Deep, obtain the damaged Guthix book and fill it with all four Guthix pages. Book and pages not priced.")),
        Map.entry(25641, new Goal(10, "Camdozaal: collect barronite head, handle, guard and 1,500 shards, then bring them to Ramarno after Below Ice Mountain.")),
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
        if (itemId == 27021 && !profile.isQuestComplete(Quest.SLEEPING_GIANTS))
        {
            missing.add("Sleeping Giants for Giants' Foundry access");
        }
        else if (itemId == 27251)
        {
            for (Skill skill : new Skill[]{Skill.PRAYER, Skill.SMITHING})
            {
                int level = profile.getLevel(skill);
                if (level < 90)
                    missing.add("Fortifying route: 90 " + skill + (level < 0 ?
                            " (not checked)" : " (current: " + level + ")"));
            }
        }
        else if (isGuildDefender(itemId))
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

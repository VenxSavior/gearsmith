package com.gearsmith;

import java.util.Map;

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
        Map.entry(12954, new Goal(10, "Warriors' Guild basement Cyclopes; guild entry and prior defender unlocks required.")),
        Map.entry(22322, new Goal(20, "Combine a Dragon defender with an Avernic defender hilt. Hilt cost not included.")),
        Map.entry(22109, new Goal(10, "Ava: Vorkath's head, 75 mithril arrows, and accumulator or 4,999 GP. Animal Magnetism also required.")),
        Map.entry(28947, new Goal(20, "Fortis Colosseum (Sol Heredit); uncharged quiver.")),
        Map.entry(28951, new Goal(30, "Charge a Colosseum quiver with sunfire splinters; charging cost not included.")),
        Map.entry(28955, new Goal(40, "Bless a Colosseum quiver at a Shrine of Ralos with 150,000 sunfire splinters; cost not included.")),
        Map.entry(21791, new Goal(10, "Mage Arena II after unlocking the three god spells outside the arena.")),
        Map.entry(21793, new Goal(10, "Mage Arena II after unlocking the three god spells outside the arena.")),
        Map.entry(21795, new Goal(10, "Mage Arena II after unlocking the three god spells outside the arena."))
    );

    private GearSmithActivityRewards() {}
}

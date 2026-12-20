package com.gearsmith;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import net.runelite.api.Client;
import net.runelite.api.Item;
import net.runelite.api.Skill;
import net.runelite.api.Quest;
import net.runelite.api.QuestState;
import net.runelite.api.WorldType;

import net.runelite.client.game.ItemManager;
import net.runelite.client.game.ItemStats;
import net.runelite.client.game.ItemEquipmentStats;

public class GearSmithUpgradeEngine
{
    private final Client client;
    private final ItemManager itemManager;

    public GearSmithUpgradeEngine(
            Client client, ItemManager itemManager)
    {
        this.client = client;
        this.itemManager = itemManager;
    }

    public String recommendWeapons(Item currentWeapon)
    {
        if (currentWeapon == null || currentWeapon.getId() <= 0)
        {
            return "Equip a scimitar to test upgrades.\n";
        }

        int currentId = currentWeapon.getId();

        String currentName = itemManager
                .getItemComposition(currentId)
                .getName();

        if (!currentName.toLowerCase(Locale.ROOT)
                .contains("scimitar"))
        {
            return "Only scimitar upgrades are supported yet.\n";
        }

        ItemStats currentStats =
                itemManager.getItemStats(currentId);

        if (currentStats == null ||
                currentStats.getEquipment() == null)
        {
            return "Current weapon stats unavailable.\n";
        }

        ItemEquipmentStats current =
                currentStats.getEquipment();

        int attackLevel =
                client.getRealSkillLevel(Skill.ATTACK);

        int[][] candidates =
                {
                        {1331, 30}, // Adamant scimitar
                        {1333, 40}, // Rune scimitar
                        {4587, 60}  // Dragon scimitar
                };

        List<Upgrade> upgrades = new ArrayList<>();

        for (int[] candidate : candidates)
        {
            int itemId = candidate[0];
            int requiredAttack = candidate[1];

            if (itemId == currentId)
            {
                continue;
            }

            ItemStats stats =
                    itemManager.getItemStats(itemId);

            if (stats == null || stats.getEquipment() == null)
            {
                continue;
            }

            ItemEquipmentStats bonuses = stats.getEquipment();

            int slashGain =
                    bonuses.getAslash() - current.getAslash();

            int strengthGain =
                    bonuses.getStr() - current.getStr();

            int improvement = slashGain + strengthGain;

            if (slashGain < 0 || strengthGain < 0 ||
                    improvement <= 0 ||
                    bonuses.getAspeed() != current.getAspeed())
            {
                continue;
            }

            String name = itemManager
                    .getItemComposition(itemId)
                    .getName();

            long price = itemManager.getItemPrice(itemId);

            List<String> missing = new ArrayList<>();

            if (attackLevel < requiredAttack)
            {
                missing.add(requiredAttack + " Attack");
            }

            if (itemId == 4587)
            {
                if (!client.getWorldType()
                        .contains(WorldType.MEMBERS))
                {
                    missing.add("Members world");
                }
                else if (Quest.MONKEY_MADNESS_I.getState(client)
                        != QuestState.FINISHED)
                {
                    missing.add("Monkey Madness I");
                }
            }

            boolean locked = !missing.isEmpty();

            double valueScore = price > 0
                    ? (double) price / improvement
                    : Double.POSITIVE_INFINITY;

            String description =
                    name + "\n" +
                            "Price: " +
                            (price > 0
                                    ? String.format(Locale.US, "%,d GP", price)
                                    : "Unavailable") + "\n" +
                            "Slash: +" + slashGain + "\n" +
                            "Strength: +" + strengthGain + "\n" +
                            "Status: " +
                            (locked
                                    ? "Requires " + String.join(", ", missing)
                                    : "Eligible") + "\n\n";

            upgrades.add(
                    new Upgrade(description, locked, valueScore)
            );
        }

        upgrades.sort(
                Comparator.comparing((Upgrade u) -> u.locked)
                        .thenComparingDouble(u -> u.valueScore)
        );

        StringBuilder result = new StringBuilder();

        result.append("WEAPON UPGRADES\n");
        result.append("Attack level: ")
                .append(attackLevel)
                .append("\n\n");

        if (upgrades.isEmpty())
        {
            result.append(
                    "No known upgrades in the test catalog.\n\n"
            );
        }

        for (Upgrade upgrade : upgrades)
        {
            result.append(upgrade.description);
        }

        return result.toString();
    }

    private static class Upgrade
    {
        final String description;
        final boolean locked;
        final double valueScore;

        Upgrade(
                String description,
                boolean locked,
                double valueScore)
        {
            this.description = description;
            this.locked = locked;
            this.valueScore = valueScore;
        }
    }
}
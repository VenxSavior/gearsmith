package com.gearsmith;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.runelite.api.EquipmentInventorySlot;
import net.runelite.api.Skill;
import net.runelite.api.Quest;

public final class GearSmithEquipmentCatalog
{
    private static final String RESOURCE_PATH =
            "/com/gearsmith/equipment.csv";

    public static final List<Entry> ITEMS = loadCatalog();

    private GearSmithEquipmentCatalog()
    {
    }

    public static final class Entry
    {
        public final int itemId;
        public final EquipmentInventorySlot slot;
        public final Skill requiredSkill;
        public final int requiredLevel;
        public final boolean members;
        public final Quest requiredQuest;
        public final int tier;

        public Entry(
                int itemId,
                EquipmentInventorySlot slot,
                Skill requiredSkill,
                int requiredLevel,
                boolean members,
                Quest requiredQuest,
                int tier)
        {
            this.itemId = itemId;
            this.slot = slot;
            this.requiredSkill = requiredSkill;
            this.requiredLevel = requiredLevel;
            this.members = members;
            this.requiredQuest = requiredQuest;
            this.tier = tier;
        }
    }

    private static List<Entry> loadCatalog()
    {
        List<Entry> entries = new ArrayList<>();
        Set<Integer> itemIds = new HashSet<>();

        InputStream stream =
                GearSmithEquipmentCatalog.class
                        .getResourceAsStream(RESOURCE_PATH);

        if (stream == null)
        {
            throw new IllegalStateException(
                    "GearSmith equipment catalog not found: "
                            + RESOURCE_PATH
            );
        }

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(
                        stream,
                        StandardCharsets.UTF_8
                )))
        {
            String line;
            int lineNumber = 0;

            while ((line = reader.readLine()) != null)
            {
                lineNumber++;
                line = line.trim();

                if (line.isEmpty() || line.startsWith("#"))
                {
                    continue;
                }

                try
                {
                    Entry entry = parseEntry(line);

                    if (!itemIds.add(entry.itemId))
                    {
                        throw new IllegalArgumentException(
                                "Duplicate item ID: " + entry.itemId
                        );
                    }

                    entries.add(entry);
                }
                catch (IllegalArgumentException exception)
                {
                    throw new IllegalStateException(
                            "Invalid equipment entry at line "
                                    + lineNumber + ": " + line,
                            exception
                    );
                }
            }
        }
        catch (IOException exception)
        {
            throw new IllegalStateException(
                    "Failed to load GearSmith equipment catalog.",
                    exception
            );
        }

        if (entries.isEmpty())
        {
            throw new IllegalStateException(
                    "GearSmith equipment catalog is empty."
            );
        }

        return List.copyOf(entries);
    }

    private static Entry parseEntry(String line)
    {
        String[] columns = line.split(",", -1);

        if (columns.length != 7)
        {
            throw new IllegalArgumentException(
                    "Expected exactly seven columns."
            );
        }

        for (int i = 0; i < columns.length; i++)
        {
            columns[i] = columns[i].trim();
        }

        int itemId = Integer.parseInt(columns[0]);

        EquipmentInventorySlot slot =
                EquipmentInventorySlot.valueOf(columns[1]);

        Skill requiredSkill = columns[2].isEmpty()
                ? null
                : Skill.valueOf(columns[2]);

        int requiredLevel =
                Integer.parseInt(columns[3]);

        if (itemId <= 0)
        {
            throw new IllegalArgumentException(
                    "Item ID must be positive."
            );
        }

        if (requiredSkill == null && requiredLevel != 0)
        {
            throw new IllegalArgumentException(
                    "A level requirement must include a skill."
            );
        }

        if (requiredSkill != null &&
                (requiredLevel < 1 || requiredLevel > 99))
        {
            throw new IllegalArgumentException(
                    "Invalid skill level requirement."
            );
        }

        if (!columns[4].equalsIgnoreCase("true") &&
                !columns[4].equalsIgnoreCase("false"))
        {
            throw new IllegalArgumentException(
                    "Members must be true or false."
            );
        }

        boolean members =
                Boolean.parseBoolean(columns[4]);

        Quest requiredQuest = columns[5].isEmpty()
                ? null
                : Quest.valueOf(columns[5]);

        int tier = Integer.parseInt(columns[6]);

        if (tier <= 0)
        {
            throw new IllegalArgumentException(
                    "Progression tier must be positive."
            );
        }

        return new Entry(
                itemId,
                slot,
                requiredSkill,
                requiredLevel,
                members,
                requiredQuest,
                tier
        );
    }
}

package com.gearsmith;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.EnumSet;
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
        public final GearSmithDiaryProgress.Region diaryRegion;
        public final GearSmithDiaryProgress.Tier diaryTier;
        public final Long fixedCost;
        public final String acquisitionSource;
        public final Set<GearSmithCombatStyle> styles;
        public final String weaponFamily;
        public final Skill secondarySkill;
        public final int secondaryLevel;

        public boolean supports(GearSmithCombatStyle style)
        {
            return styles.contains(style);
        }

        public boolean isDiaryReward()
        {
            return diaryRegion != null && diaryTier != null;
        }

        public Entry(
                int itemId,
                EquipmentInventorySlot slot,
                Skill requiredSkill,
                int requiredLevel,
                boolean members,
                Quest requiredQuest,
                int tier,
                GearSmithDiaryProgress.Region diaryRegion,
                GearSmithDiaryProgress.Tier diaryTier,
                Long fixedCost,
                String acquisitionSource,
                Set<GearSmithCombatStyle> styles,
                String weaponFamily,
                Skill secondarySkill,
                int secondaryLevel)
        {
            this.itemId = itemId;
            this.slot = slot;
            this.requiredSkill = requiredSkill;
            this.requiredLevel = requiredLevel;
            this.members = members;
            this.requiredQuest = requiredQuest;
            this.tier = tier;
            this.diaryRegion = diaryRegion;
            this.diaryTier = diaryTier;
            this.fixedCost = fixedCost;
            this.acquisitionSource = acquisitionSource;
            this.styles = Set.copyOf(styles);
            this.weaponFamily = weaponFamily;
            this.secondarySkill = secondarySkill;
            this.secondaryLevel = secondaryLevel;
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

    static Entry parseEntry(String line)
    {
        String[] columns = line.split(",", -1);

        if (columns.length != 15)
        {
            throw new IllegalArgumentException(
                    "Expected exactly fifteen columns."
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

        if (columns[7].isEmpty() != columns[8].isEmpty())
        {
            throw new IllegalArgumentException(
                    "Diary region and tier must both be specified."
            );
        }

        GearSmithDiaryProgress.Region diaryRegion = columns[7].isEmpty()
                ? null : GearSmithDiaryProgress.Region.valueOf(columns[7]);
        GearSmithDiaryProgress.Tier diaryTier = columns[8].isEmpty()
                ? null : GearSmithDiaryProgress.Tier.valueOf(columns[8]);

        if (diaryRegion != null && !members)
        {
            throw new IllegalArgumentException("Diary rewards must be members items.");
        }

        Long fixedCost = columns[9].isEmpty()
                ? null : Long.valueOf(columns[9]);

        if (fixedCost != null && (fixedCost < 0 || columns[10].isEmpty()))
        {
            throw new IllegalArgumentException(
                    "Fixed acquisition cost must be non-negative and have a source."
            );
        }

        if (diaryRegion != null && (fixedCost == null || fixedCost != 0))
        {
            throw new IllegalArgumentException("Diary reward must have zero acquisition cost.");
        }

        if (fixedCost != null && fixedCost == 0 &&
                diaryRegion == null && requiredQuest == null)
        {
            throw new IllegalArgumentException("Free reward needs an unlock requirement.");
        }

        if (fixedCost == null && !columns[10].isEmpty())
        {
            throw new IllegalArgumentException("Source without fixed acquisition cost.");
        }

        Set<GearSmithCombatStyle> styles = EnumSet.noneOf(GearSmithCombatStyle.class);
        for (String token : columns[11].split("\\|", -1))
        {
            if (token.equals("MELEE"))
            {
                styles.add(GearSmithCombatStyle.STAB);
                styles.add(GearSmithCombatStyle.SLASH);
                styles.add(GearSmithCombatStyle.CRUSH);
            }
            else if (token.equals("ALL"))
            {
                styles.addAll(EnumSet.allOf(GearSmithCombatStyle.class));
            }
            else
            {
                styles.add(GearSmithCombatStyle.valueOf(token));
            }
        }

        String weaponFamily = columns[12];
        if ((slot == EquipmentInventorySlot.WEAPON) != !weaponFamily.isEmpty())
        {
            throw new IllegalArgumentException("Weapon family required only for weapons.");
        }

        if (!weaponFamily.isEmpty() && !weaponFamily.matches("[A-Z][A-Z_0-9]*"))
            throw new IllegalArgumentException("Invalid weapon family.");

        Skill secondarySkill = columns[13].isEmpty()
                ? null : Skill.valueOf(columns[13]);
        int secondaryLevel = columns[14].isEmpty()
                ? 0 : Integer.parseInt(columns[14]);

        if ((secondarySkill == null && secondaryLevel != 0) ||
                (secondarySkill != null &&
                        (secondaryLevel < 1 || secondaryLevel > 99 ||
                         secondarySkill == requiredSkill)))
        {
            throw new IllegalArgumentException("Invalid second skill requirement.");
        }

        return new Entry(
                itemId,
                slot,
                requiredSkill,
                requiredLevel,
                members,
                requiredQuest,
                tier,
                diaryRegion,
                diaryTier,
                fixedCost,
                columns[10],
                styles,
                weaponFamily,
                secondarySkill,
                secondaryLevel
        );
    }
}

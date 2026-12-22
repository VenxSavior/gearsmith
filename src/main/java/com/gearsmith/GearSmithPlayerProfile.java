package com.gearsmith;

import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import net.runelite.api.Client;
import net.runelite.api.Player;
import net.runelite.api.Skill;
import net.runelite.api.Quest;
import net.runelite.api.QuestState;
import net.runelite.api.WorldType;

public final class GearSmithPlayerProfile
{
    private final String username;
    private final String accountType;
    private final boolean membersWorld;
    private final int totalLevel;

    private final Map<Skill, Integer> levels;
    private final Map<Quest, QuestState> questStates;
    private final GearSmithDiaryProgress diaries;

    // Free-to-play quests relevant to equipment
    private static final List<Quest> FREE_QUESTS = List.of(
            Quest.DRAGON_SLAYER_I,
            Quest.BELOW_ICE_MOUNTAIN
    );

    // Members quests relevant to equipment progression
    private static final List<Quest> MEMBERS_QUESTS = List.of(
            Quest.MONKEY_MADNESS_I,
            Quest.MONKEY_MADNESS_II,
            Quest.DRAGON_SLAYER_II,
            Quest.RECIPE_FOR_DISASTER,
            Quest.THE_FREMENNIK_TRIALS,
            Quest.THE_FREMENNIK_ISLES,
            Quest.DESERT_TREASURE_I,
            Quest.DEATH_PLATEAU,
            Quest.TREE_GNOME_VILLAGE,
            Quest.LEGENDS_QUEST,
            Quest.HEROES_QUEST,
            Quest.THE_FREMENNIK_EXILES,
            Quest.ANIMAL_MAGNETISM,
            Quest.LOST_CITY,
            Quest.DESERT_TREASURE_II__THE_FALLEN_EMPIRE,
            Quest.ROVING_ELVES,
            Quest.SONG_OF_THE_ELVES,
            Quest.UNDERGROUND_PASS,
            Quest.LUNAR_DIPLOMACY,
            Quest.HORROR_FROM_THE_DEEP,
            Quest.SECRETS_OF_THE_NORTH,
            Quest.A_KINGDOM_DIVIDED,
            Quest.WHAT_LIES_BELOW,
            Quest.CABIN_FEVER,
            Quest.PRIEST_IN_PERIL,
            Quest.REGICIDE,
            Quest.SLEEPING_GIANTS,
            Quest.RECRUITMENT_DRIVE,
            Quest.THE_SLUG_MENACE,
            Quest.WANTED,
            Quest.BARBARIAN_TRAINING,
            Quest.CONTACT,
            Quest.ANOTHER_SLICE_OF_HAM,
            Quest.THE_GREAT_BRAIN_ROBBERY,
            Quest.BENEATH_CURSED_SANDS,
            Quest.WHILE_GUTHIX_SLEEPS,
            Quest.THE_LOST_TRIBE,
            Quest.MERLINS_CRYSTAL
    );

    private static final List<Quest> RFD_RESCUES = List.of(
            Quest.RECIPE_FOR_DISASTER__MOUNTAIN_DWARF,
            Quest.RECIPE_FOR_DISASTER__WARTFACE__BENTNOZE,
            Quest.RECIPE_FOR_DISASTER__PIRATE_PETE,
            Quest.RECIPE_FOR_DISASTER__LUMBRIDGE_GUIDE,
            Quest.RECIPE_FOR_DISASTER__EVIL_DAVE,
            Quest.RECIPE_FOR_DISASTER__SKRACH_UGLOGWEE,
            Quest.RECIPE_FOR_DISASTER__SIR_AMIK_VARZE,
            Quest.RECIPE_FOR_DISASTER__KING_AWOWOGEI
    );

    private final boolean restrictedWorld;

    boolean isRestrictedWorld() { return restrictedWorld; }

    private GearSmithPlayerProfile(
            String username,
            String accountType,
            boolean membersWorld,
            boolean restrictedWorld,
            int totalLevel,
            Map<Skill, Integer> levels,
            Map<Quest, QuestState> questStates,
            GearSmithDiaryProgress diaries)
    {
        this.username = username;
        this.accountType = accountType;
        this.membersWorld = membersWorld;
        this.restrictedWorld = restrictedWorld;
        this.totalLevel = totalLevel;

        this.levels = Map.copyOf(levels);
        this.questStates = Map.copyOf(questStates);
        this.diaries = diaries;
    }

    // Capture information from the logged-in account
    public static GearSmithPlayerProfile capture(Client client)
    {
        Player player = client.getLocalPlayer();

        String username =
                player != null && player.getName() != null
                        ? player.getName()
                        : "Unknown";

        String accountType =
                client.getAccountType() != null
                        ? client.getAccountType().name()
                        : "Unknown";

        boolean membersWorld =
                client.getWorldType().contains(WorldType.MEMBERS);

        Map<Skill, Integer> levels =
                new EnumMap<>(Skill.class);

        for (Skill skill : Skill.values())
        {
            if (skill.name().equals("OVERALL"))
            {
                continue;
            }

            int level = client.getRealSkillLevel(skill);
            if (level > 0) levels.put(skill, level);
        }

        Map<Quest, QuestState> questStates =
                new EnumMap<>(Quest.class);

        // Capture free-to-play quests
        for (Quest quest : FREE_QUESTS)
        {
            questStates.put(
                    quest,
                    quest.getState(client)
            );
        }

        // Capture members quests when available
        if (membersWorld)
        {
            questStates.put(Quest.RECIPE_FOR_DISASTER__ANOTHER_COOKS_QUEST, Quest.RECIPE_FOR_DISASTER__ANOTHER_COOKS_QUEST.getState(client));
            for (Quest quest : RFD_RESCUES)
            {
                questStates.put(quest, quest.getState(client));
            }
            for (Quest quest : MEMBERS_QUESTS)
            {
                questStates.put(
                        quest,
                        quest.getState(client)
                );
            }
        }

        for (GearSmithEquipmentCatalog.Entry entry : GearSmithEquipmentCatalog.ITEMS)
        {
            if (entry.requiredQuest != null && (membersWorld || !entry.members))
                questStates.computeIfAbsent(entry.requiredQuest, q -> q.getState(client));
        }

        questStates.values().removeIf(java.util.Objects::isNull);

        return new GearSmithPlayerProfile(
                username,
                accountType,
                membersWorld,
                client.getWorldType().stream().anyMatch(t -> GearSmithRestrictedGear.unsupportedWorld(t.name())),
                client.getTotalLevel(),
                levels,
                questStates,
                GearSmithDiaryProgress.capture(client, membersWorld)
        );
    }

    /** Cheap snapshot comparison: boosts and XP do not change eligibility. */
    boolean sameProgress(GearSmithPlayerProfile other)
    {
        return other != null && username.equals(other.username) &&
                accountType.equals(other.accountType) && membersWorld == other.membersWorld && restrictedWorld == other.restrictedWorld &&
                totalLevel == other.totalLevel && levels.equals(other.levels) &&
                questStates.equals(other.questStates) && diaries.sameProgress(other.diaries);
    }

    public String getUsername()
    {
        return username;
    }

    public String getAccountType()
    {
        return accountType;
    }

    public boolean isMembersWorld()
    {
        return membersWorld;
    }

    public int getLevel(Skill skill)
    {
        return levels.getOrDefault(skill, -1);
    }

    public QuestState getQuestState(Quest quest)
    {
        return questStates.get(quest);
    }

    public boolean isQuestComplete(Quest quest)
    {
        return getQuestState(quest) == QuestState.FINISHED;
    }

    public boolean isRfdIntroComplete()
    {
        return isQuestComplete(Quest.RECIPE_FOR_DISASTER)
                || isQuestComplete(Quest.RECIPE_FOR_DISASTER__ANOTHER_COOKS_QUEST);
    }

    public int getRfdRescues()
    {
        if (isQuestComplete(Quest.RECIPE_FOR_DISASTER)) return 8;
        return (int) RFD_RESCUES.stream().filter(this::isQuestComplete).count();
    }

    public GearSmithDiaryProgress getDiaries()
    {
        return diaries;
    }

    // Generate text for the Player tab
    public String toDisplayText()
    {
        StringBuilder result = new StringBuilder();

        result.append("PLAYER PROFILE\n\n");

        result.append("Username: ")
                .append(username)
                .append("\n");

        result.append("Account type: ")
                .append(accountType.replace("_", " "))
                .append("\n");

        result.append("World: ")
                .append(membersWorld ? "Members" : "Free-to-play")
                .append("\n");

        result.append("Total level: ")
                .append(totalLevel)
                .append("\n\n");

        result.append(diaries.toDisplayText()).append("\n");

        result.append("SKILL LEVELS\n\n");

        for (Skill skill : Skill.values())
        {
            int level = getLevel(skill);

            if (level < 0)
            {
                continue;
            }

            result.append(
                            skill.name().toLowerCase(Locale.ROOT)
                    )
                    .append(": ")
                    .append(level)
                    .append("\n");
        }

        result.append("\nEQUIPMENT-RELATED QUESTS\n\n");

        for (Quest quest : FREE_QUESTS)
        {
            appendQuest(result, quest);
        }

        for (Quest quest : MEMBERS_QUESTS)
        {
            appendQuest(result, quest);
        }

        questStates.keySet().stream().filter(q -> !FREE_QUESTS.contains(q) && !MEMBERS_QUESTS.contains(q)
                && !RFD_RESCUES.contains(q) && q != Quest.RECIPE_FOR_DISASTER__ANOTHER_COOKS_QUEST)
                .sorted().forEach(q -> appendQuest(result,q));

        result.append("\nRECIPE FOR DISASTER PROGRESS\n");
        if (membersWorld)
        {
            result.append("Chest unlocked: ").append(isRfdIntroComplete() ? "Yes" : "Not verified").append("\n");
            result.append("Guests rescued: ").append(getRfdRescues()).append("/8\n");
        }
        else result.append("Not checked on free-to-play worlds\n");

        long completed = questStates.values()
                .stream()
                .filter(state -> state == QuestState.FINISHED)
                .count();

        result.append("\nTracked quests completed: ")
                .append(completed)
                .append("/")
                .append(questStates.size())
                .append("\n");

        return result.toString();
    }

    private void appendQuest(
            StringBuilder result,
            Quest quest)
    {
        QuestState state = getQuestState(quest);

        result.append(quest.getName())
                .append(": ");

        if (state == null)
        {
            result.append("Not checked");
        }
        else if (state == QuestState.FINISHED)
        {
            result.append("Completed");
        }
        else if (state == QuestState.IN_PROGRESS)
        {
            result.append("In progress");
        }
        else
        {
            result.append("Not started");
        }

        result.append("\n\n");
    }
}

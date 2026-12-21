package com.gearsmith;

import java.util.EnumMap;
import java.util.Map;

import net.runelite.api.Client;
import net.runelite.api.gameval.VarbitID;

/**
 * A snapshot of diary reward flags, not a task-by-task completion tracker.
 * This data is captured on the client thread with the player profile.
 */
public final class GearSmithDiaryProgress
{
    public enum Tier
    {
        EASY("Easy"), MEDIUM("Medium"), HARD("Hard"), ELITE("Elite");

        private final String label;

        Tier(String label)
        {
            this.label = label;
        }
    }

    public enum RewardState
    {
        CLAIMED("Claimed"),
        NOT_CLAIMED("Not claimed"),
        UNKNOWN("Not checked");

        private final String label;

        RewardState(String label)
        {
            this.label = label;
        }
    }

    public enum Region
    {
        ARDOUGNE("Ardougne",
                VarbitID.ARDOUGNE_EASY_REWARD,
                VarbitID.ARDOUGNE_MEDIUM_REWARD,
                VarbitID.ARDOUGNE_HARD_REWARD,
                VarbitID.ARDOUGNE_ELITE_REWARD),

        DESERT("Desert",
                VarbitID.DESERT_EASY_REWARD,
                VarbitID.DESERT_MEDIUM_REWARD,
                VarbitID.DESERT_HARD_REWARD,
                VarbitID.DESERT_ELITE_REWARD),

        FALADOR("Falador",
                VarbitID.FALADOR_EASY_REWARD,
                VarbitID.FALADOR_MEDIUM_REWARD,
                VarbitID.FALADOR_HARD_REWARD,
                VarbitID.FALADOR_ELITE_REWARD),

        FREMENNIK("Fremennik",
                VarbitID.FREMENNIK_EASY_REWARD,
                VarbitID.FREMENNIK_MEDIUM_REWARD,
                VarbitID.FREMENNIK_HARD_REWARD,
                VarbitID.FREMENNIK_ELITE_REWARD),

        KANDARIN("Kandarin",
                VarbitID.KANDARIN_EASY_REWARD,
                VarbitID.KANDARIN_MEDIUM_REWARD,
                VarbitID.KANDARIN_HARD_REWARD,
                VarbitID.KANDARIN_ELITE_REWARD),

        KARAMJA("Karamja",
                VarbitID.ATJUN_EASY_REWARD,
                VarbitID.ATJUN_MED_REWARD,
                VarbitID.ATJUN_HARD_REWARD,
                VarbitID.KARAMJA_ELITE_REWARD),

        KOUREND("Kourend & Kebos",
                VarbitID.KOUREND_EASY_REWARD,
                VarbitID.KOUREND_MEDIUM_REWARD,
                VarbitID.KOUREND_HARD_REWARD,
                VarbitID.KOUREND_ELITE_REWARD),

        LUMBRIDGE("Lumbridge & Draynor",
                VarbitID.LUMBRIDGE_EASY_REWARD,
                VarbitID.LUMBRIDGE_MEDIUM_REWARD,
                VarbitID.LUMBRIDGE_HARD_REWARD,
                VarbitID.LUMBRIDGE_ELITE_REWARD),

        MORYTANIA("Morytania",
                VarbitID.MORYTANIA_EASY_REWARD,
                VarbitID.MORYTANIA_MEDIUM_REWARD,
                VarbitID.MORYTANIA_HARD_REWARD,
                VarbitID.MORYTANIA_ELITE_REWARD),

        VARROCK("Varrock",
                VarbitID.VARROCK_EASY_REWARD,
                VarbitID.VARROCK_MEDIUM_REWARD,
                VarbitID.VARROCK_HARD_REWARD,
                VarbitID.VARROCK_ELITE_REWARD),

        WESTERN("Western Provinces",
                VarbitID.WESTERN_EASY_REWARD,
                VarbitID.WESTERN_MEDIUM_REWARD,
                VarbitID.WESTERN_HARD_REWARD,
                VarbitID.WESTERN_ELITE_REWARD),

        WILDERNESS("Wilderness",
                VarbitID.WILDERNESS_EASY_REWARD,
                VarbitID.WILDERNESS_MEDIUM_REWARD,
                VarbitID.WILDERNESS_HARD_REWARD,
                VarbitID.WILDERNESS_ELITE_REWARD);

        private final String label;
        private final int[] rewardVarbits;

        Region(String label, int easy, int medium, int hard, int elite)
        {
            this.label = label;
            this.rewardVarbits = new int[]{easy, medium, hard, elite};
        }

        int rewardVarbit(Tier tier)
        {
            return rewardVarbits[tier.ordinal()];
        }
    }

    private final Map<Region, Map<Tier, RewardState>> states;

    private GearSmithDiaryProgress(Map<Region, Map<Tier, RewardState>> states)
    {
        this.states = Map.copyOf(states);
    }

    public static GearSmithDiaryProgress capture(Client client, boolean membersWorld)
    {
        Map<Region, Map<Tier, RewardState>> snapshot =
                new EnumMap<>(Region.class);

        for (Region region : Region.values())
        {
            Map<Tier, RewardState> tiers = new EnumMap<>(Tier.class);

            for (Tier tier : Tier.values())
            {
                RewardState state = RewardState.UNKNOWN;

                if (membersWorld)
                {
                    int value = client.getVarbitValue(region.rewardVarbit(tier));

                    if (value == 1)
                    {
                        state = RewardState.CLAIMED;
                    }
                    else if (value == 0)
                    {
                        state = RewardState.NOT_CLAIMED;
                    }
                }

                tiers.put(tier, state);
            }

            snapshot.put(region, Map.copyOf(tiers));
        }

        return new GearSmithDiaryProgress(snapshot);
    }

    boolean sameProgress(GearSmithDiaryProgress other)
    {
        return other != null && states.equals(other.states);
    }

    public RewardState getState(Region region, Tier tier)
    {
        return states.get(region).get(tier);
    }

    public boolean isRewardClaimed(Region region, Tier tier)
    {
        return getState(region, tier) == RewardState.CLAIMED;
    }

    public int getClaimedCount()
    {
        int count = 0;
        for (Region region : Region.values())
        {
            for (Tier tier : Tier.values())
            {
                if (isRewardClaimed(region, tier))
                {
                    count++;
                }
            }
        }
        return count;
    }

    public int getCheckedCount()
    {
        int count = 0;
        for (Region region : Region.values())
        {
            for (Tier tier : Tier.values())
            {
                if (getState(region, tier) != RewardState.UNKNOWN)
                {
                    count++;
                }
            }
        }
        return count;
    }

    public String toDisplayText()
    {
        StringBuilder result = new StringBuilder("ACHIEVEMENT DIARIES\n\n");
        int total = Region.values().length * Tier.values().length;

        result.append("Reward tiers claimed: ").append(getClaimedCount())
                .append(" / ").append(getCheckedCount()).append(" checked\n");

        if (getCheckedCount() < total)
        {
            result.append(total - getCheckedCount())
                    .append(" reward tiers not checked\n");
        }

        result.append("Tracks claimed rewards, not individual tasks.\n\n");

        if (getCheckedCount() == 0)
        {
            result.append("Diary rewards not checked. If on a free-to-play world, ")
                    .append("switch to a members world and Analyze again.\n");
            return result.toString();
        }

        for (Region region : Region.values())
        {
            result.append(region.label).append("\n");
            for (Tier tier : Tier.values())
            {
                result.append(tier.label).append(": ")
                        .append(getState(region, tier).label).append("\n");
            }
            result.append("\n");
        }
        return result.toString();
    }
}

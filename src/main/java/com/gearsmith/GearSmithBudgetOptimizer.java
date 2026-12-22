package com.gearsmith;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Multiple-choice knapsack: one option or no change in each group.
 * Costs are exact long GP amounts. Scores use fixed-point units.
 * Keep only non-dominated (cost, score) states after each group.
 */
final class GearSmithBudgetOptimizer
{
    static final long SCORE_SCALE = 1200L;

    static final class Option<T>
    {
        final T item;
        final long cost;
        final long score;

        Option(T item, long cost, long score)
        {
            if (cost < 0 || score <= 0 || item == null)
            {
                throw new IllegalArgumentException("Invalid upgrade option");
            }
            this.item = item;
            this.cost = cost;
            this.score = score;
        }
    }

    static final class Plan<T>
    {
        final long cost;
        final long score;
        final List<T> items;

        Plan(long cost, long score, List<T> items)
        {
            this.cost = cost;
            this.score = score;
            this.items = List.copyOf(items);
        }
    }

    private static final class State<T>
    {
        final long cost;
        final long score;
        final State<T> previous;
        final T selected;

        State(long cost, long score, State<T> previous, T selected)
        {
            this.cost = cost;
            this.score = score;
            this.previous = previous;
            this.selected = selected;
        }
    }

    private GearSmithBudgetOptimizer() {}

    static long scoreUnits(double gain)
    {
        if (!Double.isFinite(gain) || gain <= 0)
        {
            return 0;
        }
        return Math.round(gain * SCORE_SCALE);
    }

    static <T> List<Option<T>> prune(List<Option<T>> group,long budget)
    {
        TreeMap<Long,Option<T>> bestByPrice=new TreeMap<>();
        for (Option<T> choice:group)
        {
            if(choice.cost>budget) continue;
            Option<T> old=bestByPrice.get(choice.cost);
            if(old==null || choice.score>old.score) bestByPrice.put(choice.cost,choice);
        }
        List<Option<T>> result=new ArrayList<>();
        long maxScore=0;
        for(Option<T> option:bestByPrice.values())
        {
            if(option.score>maxScore) { result.add(option); maxScore=option.score; }
        }
        return result;
    }

    private static long upperAdd(long a,long b)
    {
        return a>Long.MAX_VALUE-b ? Long.MAX_VALUE : a+b;
    }

    static <T> Plan<T> optimize(List<List<Option<T>>> groups, long budget)
    {
        if (budget < 0)
        {
            throw new IllegalArgumentException("Budget must be non-negative");
        }

        List<List<Option<T>>> reduced = new ArrayList<>();
        for (List<Option<T>> group : groups) reduced.add(prune(group,budget));
        // If every slot's best choice fits together, no knapsack frontier is needed.
        long directCost=0, directScore=0;
        List<T> directItems=new ArrayList<>();
        boolean fits=true;
        for (List<Option<T>> group : reduced)
        {
            if (group.isEmpty()) continue;
            Option<T> best=group.get(group.size()-1); // strictly increasing scores
            if (best.cost > budget-directCost) { fits=false; break; }
            directCost+=best.cost;
            directScore=Math.addExact(directScore,best.score);
            directItems.add(best.item);
        }
        if (fits) return new Plan<>(directCost,directScore,directItems);

        // A feasible greedy plan is a lower bound, not the final answer.
        // Suffix maxima ignore budget and therefore can only overestimate
        // attainable score. Prune only states that cannot match the bound.
        long lowerScore=0, lowerCost=0;
        for (List<Option<T>> group : reduced)
        {
            for (int j=group.size()-1;j>=0;j--)
            {
                Option<T> option=group.get(j);
                if (option.cost<=budget-lowerCost)
                {
                    lowerCost+=option.cost;
                    lowerScore=Math.addExact(lowerScore,option.score);
                    break;
                }
            }
        }
        long[] suffix=new long[reduced.size()+1];
        for (int i=reduced.size()-1;i>=0;i--)
        {
            List<Option<T>> group=reduced.get(i);
            long best=group.isEmpty()?0:group.get(group.size()-1).score;
            suffix[i]=upperAdd(suffix[i+1],best);
        }

        TreeMap<Long, State<T>> frontier = new TreeMap<>();
        frontier.put(0L, new State<>(0L, 0L, null, null));

        for (int groupIndex=0;groupIndex<reduced.size();groupIndex++)
        {
            List<Option<T>> group=reduced.get(groupIndex);
            // Each state initially represents keeping the current item.
            TreeMap<Long, State<T>> next = new TreeMap<>(frontier);
            for (State<T> state : frontier.values())
            {
                // Do not use 'next' here: that would pick multiple options
                // from this same slot.
                for (Option<T> option : group)
                {
                    if (option.cost > budget - state.cost)
                    {
                        continue;
                    }
                    long cost = state.cost + option.cost;
                    long score = Math.addExact(state.score, option.score);
                    State<T> incumbent = next.get(cost);
                    // Deterministic input ordering resolves exact ties.
                    if (incumbent == null || score > incumbent.score)
                    {
                        next.put(cost, new State<>(cost, score, state, option.item));
                    }
                }
            }

            // A cheaper or equal cost state with at least the same score
            // can always replace a dominated one in future slots.
            for (State<T> state : next.values())
            {
                if (state.score>lowerScore || (state.score==lowerScore && state.cost<lowerCost))
                {
                    lowerScore=state.score;
                    lowerCost=state.cost;
                }
            }
            frontier = new TreeMap<>();
            long bestScore = -1;
            for (Map.Entry<Long, State<T>> entry : next.entrySet())
            {
                State<T> state=entry.getValue();
                long bound=upperAdd(state.score,suffix[groupIndex+1]);
                if (bound<lowerScore || (bound==lowerScore && state.cost>lowerCost)) continue;
                if (state.score > bestScore)
                {
                    bestScore = entry.getValue().score;
                    frontier.put(entry.getKey(), entry.getValue());
                }
            }
        }

        // Frontier costs and scores are strictly increasing. The last
        // state has maximal score, at the lowest cost attaining it.
        State<T> best = frontier.lastEntry().getValue();
        List<T> items = new ArrayList<>();
        for (State<T> step = best; step != null; step = step.previous)
        {
            if (step.selected != null)
            {
                items.add(step.selected);
            }
        }
        Collections.reverse(items);
        return new Plan<>(best.cost, best.score, items);
    }
}

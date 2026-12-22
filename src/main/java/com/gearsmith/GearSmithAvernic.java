package com.gearsmith;

import java.util.List;
import java.util.ArrayList;
import java.util.Locale;
import net.runelite.api.Skill;

/** Boots are a component graph, not interchangeable cosmetic variants. */
final class GearSmithAvernic
{
    static final int BASE = 31088, TEAR = 31111;
    private static final int[] IDS = {BASE,31091,31092,31094,31093,31095,31096,31097};
    private static final int[] COMPONENTS = {13239,13237,13235};
    private GearSmithAvernic() {}

    static int mask(int id)
    {
        for (int i=0;i<IDS.length;i++) if (IDS[i]==id) return i;
        return -1;
    }

    static boolean isTreads(int id) { return mask(id) >= 0; }

    static boolean compatibleUpgrade(int worn, int target)
    {
        int a=mask(worn), b=mask(target);
        return a<0 || b<0 || (a & b)==a;
    }

    static final class Recipe
    {
        final long cost; // -1: unknown price, 0: all materials observed
        final String details;
        Recipe(long cost, String details) { this.cost=cost; this.details=details; }
    }

    /** Exact component counts only; no GE price for untradeable assembled variants. */
    static Recipe recipe(int target, GearSmithOwnership own, GearSmithVariants variants)
    {
        int dest=mask(target);
        if (dest<=0) return null;
        Recipe best=null;
        Recipe fallback=null;
        for (int start=0;start<IDS.length;start++)
        {
            if (start==dest || (start & dest)!=start) continue;
            int startId=IDS[start];
            boolean owned=own.exactQuantity(startId)>0;
            if (start!=0 && !owned) continue;
            long baseCost=owned ? 0 : componentCost(startId, 1, own, variants);
            int additional=dest & ~start;
            int tears=4000*Integer.bitCount(additional);
            List<String> parts=new ArrayList<>();
            parts.add(variants.name(startId)+(owned ? " (owned)" : " (buy or obtain)"));
            long total=baseCost;
            for (int bit=0;bit<3;bit++)
            {
                if ((additional & (1<<bit))!=0)
                {
                    int id=COMPONENTS[bit];
                    parts.add(variants.name(id)+(own.exactQuantity(id)>0 ? " (owned)" : " (buy or obtain)"));
                    total=sum(total,componentCost(id,1,own,variants));
                }
            }
            long need=Math.max(0, tears-own.exactQuantity(TEAR));
            parts.add(String.format(Locale.US,"%,d demon tears (%,d still needed)",tears,need));
            total=sum(total,componentCost(TEAR,tears,own,variants));
            Recipe route=new Recipe(total,"Assemble from "+String.join(" + ",parts)+
                    ". Requires 80 Magic and 60 Runecraft; materials are consumed. No dismantling or sale proceeds assumed.");
            if (fallback==null || owned) fallback=route;
            if (total>=0 && (best==null || total<best.cost)) best=route;
        }
        return best!=null ? best : fallback;
    }

    private static long componentCost(int id,long amount,GearSmithOwnership own,GearSmithVariants variants)
    {
        long missing=Math.max(0,amount-own.exactQuantity(id));
        if (missing==0) return 0;
        if (!variants.geTradeable(id)) return -1;
        long price=variants.price(id);
        return price>0 ? missing*price : -1;
    }

    private static long sum(long a,long b) { return a<0 || b<0 ? -1 : a+b; }
}

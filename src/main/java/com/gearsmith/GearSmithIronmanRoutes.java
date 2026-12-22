package com.gearsmith;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Locale;
import net.runelite.api.Skill;
import net.runelite.api.Quest;

/** Informational, curated self-acquisition paths. No GE purchase or trade assumed. */
final class GearSmithIronmanRoutes
{
    private static final Map<Integer, String> ROUTES = createRoutes();

    static boolean isIronman(GearSmithPlayerProfile profile)
    {
        return profile.getAccountType().toUpperCase(Locale.ROOT).contains("IRON");
    }

    private static Map<Integer, String> createRoutes()
    {
        Map<Integer, String> routes = new HashMap<>();
        add(routes, "Smith from appropriate metal bars at an anvil; production level varies by item.",
                1321,1323,1325,1329,1331,1277,1279,1281,1285,1287,1289,
                1422,1420,1424,1428,1430,1432,1205,1203,1207,1209,1211,1213,
                1155,1153,1157,1159,1161,1163,1139,1137,1141,1143,1145,1147,
                1103,1101,1105,1109,1111,1113,1117,1115,1119,1121,1123,1127,
                1075,1067,1069,1071,1073,1079,1189,1191,1193,1197,1199,1201);
        add(routes, "Purchase from Daga on Ape Atoll after Monkey Madness I; base price 100,000 GP. Bring the appropriate monkey greegree.",4587);
        add(routes, "Abyssal demons (85 Slayer); drop not guaranteed.",4151);
        add(routes, "Spiritual mages (83 Slayer); God Wars Dungeon access also needed.",11840);
        add(routes, "Buy from Jukat in Zanaris after Lost City; verify shop access.",1215);
        add(routes, "Buy from the Heroes' Guild weapon shop after Heroes' Quest.",1434);
        add(routes, "Obtain from the Barrows chest; piece is random and repair costs can apply.",
                4708,4712,4714,4716,4720,4722,4724,4728,4730,4732,4736,4738,4745,4749,4751,4753,4757,4759);
        add(routes, "General Graardor or his bodyguards in God Wars Dungeon; drop not guaranteed.",11832,11834,11836);
        add(routes, "Craft a suitable gem amulet or ring, then enchant it with the corresponding spell.",
                1725,1727,1729,1731,1704,6585,19553,19547,19544,19550);
        add(routes, "Complete Imp Catcher or exchange the four beads with Wizard Mizgog for a replacement.",1478);
        add(routes, "Craft from leather or buy from an appropriate equipment shop.",1129,1095,1063,1061);
        add(routes, "Fletch from two oak logs (27 Fletching), or obtain the spawn at the Ranging Guild.",22251);
        add(routes, "Craft using an oak shield, hard leather and bronze nails (41 Crafting).",22269);
        add(routes, "Craft from the appropriate dragon leather; check Crafting level and materials.",
                1135,1099,1065,2499,2493,2487,2501,2495,2489,2503,2497,2491);
        add(routes, "Treasure Trails reward; item is not guaranteed.",2581,2577,
                10390,10386,10388,10384,19933,10374,10370,10372,10368,19936,
                10382,10378,10380,10376,19927,12512,12508,12510,12506,19930,
                12504,12500,12502,12498,19924,12496,12492,12494,12490);
        add(routes, "Fletch using the appropriate logs and bowstring; check Fletching requirements.",841,843,849,853,857,861,859);
        add(routes, "Fletch using appropriate arrowheads, shafts and feathers; check Fletching and material requirements.",
                882,884,886,888,890,892,21326);
        add(routes, "Assemble a crossbow from suitable limbs, stock and string; check Fletching and material requirements.",
                9174,9177,9179,9181,9183,9185,21902);
        add(routes, "Rune crossbow drop from Crazy archaeologist or assemble one with suitable components.",9185);
        add(routes, "Obtain elemental staff from Zaff's staff shop in Varrock.",1381,1383,1385,1387);
        add(routes, "Attach the matching charged elemental orb to a battlestaff with Crafting.",1397,1395,1399,1393);
        add(routes, "Thormac can upgrade the corresponding battlestaff after Scorpion Catcher.",1405,1403,1407,1401);
        add(routes, "Craft Xerician fabric dropped by lizardmen; check Crafting level and materials.",13385,13387,13389);
        add(routes, "Blue Mystic robes: Wizards' Guild shop (66 Magic access) or appropriate Slayer drops.",4089,4091,4093,4095,4097);
        add(routes, "Obtain the corresponding Mystic piece from Slayer drops or other documented sources; specific monster not tracked.",
                4099,4101,4103,4105,4107,4109,4111,4113,4115,4117);
        add(routes, "Obtain from the Forgotten Four bosses unlocked through Desert Treasure II.",26241,26243,26245);
        add(routes, "Obtain from Chambers of Xeric; reward not guaranteed.",21018,21021,21024,21000,21012);
        add(routes, "Obtain from Tombs of Amascut; reward not guaranteed.",25985,27226,27229,27232);
        add(routes, "Smith from the appropriate metal bars at an anvil; production level varies by item.",
                1291,1293,1295,1299,1301,1303,1375,1363,1365,1369,1371,1373,
                1337,1335,1339,1343,1345,1347);
        add(routes, "Buy from Jukat in Zanaris after Lost City; verify shop access.",1305);
        add(routes, "Buy from the Heroes' Guild weapon shop after Heroes' Quest.",1377);
        add(routes, "Obtain from lizardman shamans; drop not guaranteed.",13576);
        add(routes, "Obtain from Tombs of Amascut; reward not guaranteed.",26219);
        add(routes, "Obtain from Theatre of Blood; reward not guaranteed.",22326,22327,22328);
        add(routes, "Obtain from The Nightmare or Phosani's Nightmare; drop not guaranteed.",24419,24420,24421);
        add(routes, "Obtain from Yama; drop not guaranteed. Crafting alternative not priced.",30750,30753,30756);
        add(routes, "Obtain from the Lunar Chest in Neypotzli; Perilous Moons access needed. Repair costs not included.",
                29028,29022,29025,29019,29013,29016,29010,29004,29007);
        add(routes, "Obtain as a medium Treasure Trails reward; item not guaranteed.",23389);
        add(routes, "Elite Treasure Trails reward; item not guaranteed.",12596,23249,19994);
        add(routes, "Purchase from Skulgrimen in Rellekka after The Fremennik Trials; alternatively a Barbarian Assault high gamble.",3749);
        add(routes, "Craft from Hueycoatl hide; Crafting level 76–78 varies by piece. Boss access and drops not guaranteed.",30073,30076,30079,30082);
        add(routes, "Obtain from Nex; drop not guaranteed.",26235);
        add(routes, "Treasure Trails reward; item not guaranteed.",10280,10282,10284);
        add(routes, "Obtain from Dagannoth Supreme; drop not guaranteed.",6724);
        add(routes, "Fletch from dragon arrowtips and headless arrows; check Fletching and materials.",11212);
        add(routes, "Obtain from the corresponding monster or boss drops; not made like single-element battlestaves.",
                3053,6562,11787,11998,20730,20736);
        add(routes, "Take the matching battlestaff and fee to Thormac after Scorpion Catcher.",
                3054,6563,11789,12000,20733,20739);
        add(routes, "Earn Mage Training Arena points; higher wands require the previous wand.",6908,6910,6912,6914);
        add(routes, "Combine a master wand with a Kodai insignia from Chambers of Xeric.",21006);
        add(routes, "Obtain as a rare drop from the Hueycoatl.",30070);
        add(routes, "Obtain from the Nightmare or Phosani's Nightmare.",24422);
        add(routes, "Obtain from K'ril Tsutsaroth in God Wars Dungeon.",11791);
        add(routes, "Combine staff of the dead with Saradomin's light from Commander Zilyana.",22296);
        add(routes, "Bring staff of the dead and a Guthixian icon to Juna.",24144);
        add(routes, "Buy from a Slayer master.",4170);
        add(routes, "Obtain from Barrows chest; repair costs may apply.",4710);
        add(routes, "Obtain from Eblis after Desert Treasure I or appropriate monster drops.",4675);
        add(routes, "Buy from Betty in Port Sarim or obtain from dark wizards.",1017);
        add(routes, "Obtain as a dark wizard drop.",581);
        add(routes, "Obtain from monks of Zamorak.",1033,1035);
        add(routes, "Combine a tormented bracelet, Mokhaiotl cloth and 10,000 demon tears; requires 83 Crafting and 70 Smithing (boostable).",31106);
        add(routes, "Obtain arcane sigil from Corporeal Beast and combine with blessed spirit shield; creation requirements not verified.",12825);
        add(routes, "Kurask drop; 70 Slayer needed to farm.",20727);
        add(routes, "Turoth (55 Slayer) or kurask (70 Slayer) drop.",11902);
        add(routes, "Abyssal Sire or abyssal demons (85 Slayer); Sire requires a task.",13265);
        add(routes, "Grotesque Guardians (75 Slayer, gargoyle task and access to rooftop).",21739,21742);
        add(routes, "Combine Bandos boots with a blackened tourmaline core from Grotesque Guardians (75 Slayer and gargoyle task).",21733);
        add(routes, "Buy from a Slayer master.",23037);
        add(routes, "Combine boots of stone with a drake's claw (84 Slayer to farm).",22951);
        add(routes, "Combine holy sandals with a drake's tooth (84 Slayer to farm).",22954);
        add(routes, "Araxytes or Araxxor (92 Slayer); Priest in Peril for Morytania access.",29806);
        add(routes, "Araxxor (92 Slayer and task): obtain an araxyte fang, etch it and combine with an amulet of torture (86 Crafting; boosts not checked).",29801);
        add(routes, "Smoke devils or Thermonuclear smoke devil (93 Slayer; task/access needed).",12002);
        add(routes, "Combine the three ring pieces from Hydras (95 Slayer); component ownership not checked.",22975);
        add(routes, "Combine a Zamorakian hasta with Hydra's claw from Alchemical Hydra (95 Slayer and task). Dragonbane not scored.",22978);
        add(routes, "Corporeal Beast drop.",12829);
        add(routes, "Combine a spirit shield and holy elixir from Corporeal Beast; 85 Prayer or an NPC service.",12831);
        add(routes, "Obtain spectral or elysian sigil from Corporeal Beast and attach to blessed spirit shield; 90 Prayer and 85 Smithing or NPC service.",12821,12817);
        add(routes, "Cerberus (91 Slayer and task): combine dragon boots with primordial crystal.",13239);
        add(routes, "Cerberus (91 Slayer and task): combine ranger boots with pegasian crystal.",13237);
        add(routes, "Cerberus (91 Slayer and task): combine infinity boots with eternal crystal.",13235);
        add(routes, "Kree'arra or bodyguards in God Wars Dungeon; drop not guaranteed.",11826,11828,11830);
        add(routes, "Nex drops; combine damaged Torva pieces with Bandosian components.",26382,26384,26386);
        add(routes, "Tombs of Amascut: combine Masori pieces with Armadylean components.",27235,27238,27241);
        add(routes, "Theatre of Blood reward; drop not guaranteed.",22324);
        add(routes, "The Nightmare or Phosani's Nightmare reward; drop not guaranteed.",24417);
        add(routes, "Smith with three bars of the appropriate metal; check Smithing level (black 2h is a drop or shop item).",1307,1309,1311,1313,1315,1317,1319);
        add(routes, "Rare boss drop, e.g. Kalphite Queen or Chaos Elemental.",7158);
        add(routes, "Smith a godsword blade from three shards and attach a matching hilt from Kree'arra, Graardor, Zilyana, K'ril or Nex; boss access and materials not checked.",11802,11804,11806,11808,26233);
        add(routes, "Abyssal Sire (85 Slayer and task): assemble three bludgeon components from unsired rewards.",13263);
        add(routes, "Araxxor (92 Slayer and task): assemble three noxious halberd components; 72 Smithing.",29796);
        add(routes, "Commander Zilyana or bodyguards; drop not guaranteed.",11838);
        add(routes, "Chambers of Xeric rare reward.",21003,13652);
        add(routes, "Buy from Tyras Camp after Regicide or obtain from appropriate drops.",3204);
        add(routes, "Barrows chest; repair and set effects not priced.",4718,4726,4747,4755);
        add(routes, "Smith at Otto's barbarian anvil after relevant training; bars and logs required.",1237,1239,1241,1243,1245,1247,11367,11369,11371,11373,11375,11377);
        add(routes, "Monster drops or appropriate Treasure Trails reward.",4580);
        add(routes, "Rare monster drop; check source and access.",1249);
        add(routes, "K'ril Tsutsaroth; convert spear at Otto after Barbarian Smithing for hasta.",11824,11889);
        add(routes, "Brimstone chest from Konar tasks; repair broken hasta with Otto.",22731);
        add(routes, "Smith after Death Plateau or obtain from suitable monster drops.",3095,3096,3097,3099,3100,3101);
        add(routes, "Monster drops or Treasure Trails; check source.",3098);
        add(routes, "Combine two burning claw drops from Tormented Demons after While Guthix Sleeps.",29577);
        add(routes, "Sir Vyvin after Wanted! and Master White Knight rank.",6587);
        add(routes, "Smith from matching metal bars or buy from an appropriate shop.",1087,1081,1083,1085,1091,1093,1173,1175,1177,1181,1183,1185);
        add(routes, "Obtain from appropriate monster drop or equipment shop.",1089,1179);
        add(routes, "Obor; giant key required for entry.",20756);
        add(routes, "Buy at Zaff's staff shop in Varrock.",1379,1389);
        add(routes, "Combine Bryophyta's essence (mossy-key boss) with a battlestaff; 62 Crafting.",22368);
        add(routes, "Buy from a mining shop or obtain from suitable monster drops.",1265,1267,1269,1273,1271,1275);
        add(routes, "Beginner or easy Treasure Trails reward.",12297);
        add(routes, "Obtain from Wilderness bosses or Kalphite Queen; drop not guaranteed.",11920);
        add(routes, "Vet'ion or Calvar'ion; rare drop.",12601,13202);
        add(routes, "Combine Voidwaker blade from Vet'ion/Calvar'ion, hilt from Callisto/Artio and gem from Venenatis/Spindel; assembly fee not included.",27690);
        add(routes, "Combine ward shards from Wilderness bosses at the Wilderness forge.",11924,11926);
        add(routes, "Callisto/Artio or Venenatis/Spindel respectively; rare drop.",12603,12605);
        add(routes, "Gargoyles (75 Slayer); rare drop.",4153);
        add(routes, "TzHaar monsters or Tokkul shop; stock and currency not verified.",6523,6525,6527,6528);
        add(routes, "Sir Tiffy Cashien after Recruitment Drive.",5574,5575,5576);
        add(routes, "Sir Tiffy Cashien after The Slug Menace.",9672,9674,9676,9678);
        add(routes, "Waterbirth Island materials and Dagannoth hides; Fremennik Trials unlock.",6128,6129,6130,6137,6139,6141);
        add(routes, "Theatre of Blood rare reward.",22324,22323,22325);
        add(routes, "Theatre of Blood Avernic defender hilt plus dragon defender.",22322);
        add(routes, "Buy early halberds from appropriate shops; Tyras Camp access or alternative sources for higher metals.",3190,3192,3194,3196,3198,3200,3202);
        add(routes, "Buy from Sir Vyvin after Wanted! and the item-specific White Knight rank (rank not verified).",6589,6591,6599,6601,6605,6607,6609,6611,6613,6615,6617,6619,6621,6623,6625,6627,6629,6631,6633);
        add(routes, "Spined dagannoth drops; no equip skill or quest requirement.",6143,6149);
        add(routes, "Giant rock crab or other appropriate crab drops.",6145,6151);
        add(routes, "Wallasalki drops; no equip skill or quest requirement.",6147,6153);
        add(routes, "Craft with cured yak hides; Fremennik Isles access required for Neitiznot tanning.",10822,10824);
        add(routes, "Make on Neitiznot stump during or after Fremennik Isles; check materials and Woodcutting.",10826);
        add(routes, "Obtain during Another Slice of H.A.M. or reclaim from Tegdak after the quest.",11061);
        add(routes, "Doom of Mokhaiotl drop; upgraded treads consume Cerberus boots and demon tears.",31088,31091,31092,31093,31094,31095,31096,31097);
        add(routes, "Royal Titans unique drop.",30634);
        add(routes, "Hunters' crossbow and kebbit spikes; check Hunter shop/Fletching access.",10156,10158,10159);
        add(routes, "Hunter Guild crafting; obtain antlers and fletch bolts.",28869,28872,28878);
        add(routes, "Craft from leather or buy from an equipment shop.",1059);
        add(routes, "Find a wooden shield spawn or buy from a suitable shop.",1171);
        add(routes, "Medium Treasure Trails reward; not guaranteed.",2579,12598,19997);
        add(routes, "Skulgrimen in Rellekka after Fremennik Trials; or eligible monster drops.",3753,3755);
        add(routes, "After Dragon Slayer II, assemble dragon square shield, dragon metal slice and shard; 75 Smithing.",21895);
        add(routes, "Armoured zombie broken axe drop; repair at an anvil with 70 Smithing. Defender of Varrock access.",28810);
        add(routes, "Deranged archaeologist drop on Fossil Island.",30895);
        add(routes, "Fletch from two matching logs; verify Fletching skill and materials.",22254,22257,22260,22263,22266);
        add(routes, "Turoth drops; Slayer requirements apply to obtaining, not equipping.",34401);
        add(routes, "Edgeville monastery upstairs (31 Prayer access); trading unavailable for ironmen.",542,544);
        add(routes, "Craft a silver symbol then bless it; verify blessing NPC/quest access.",1718,1724);
        add(routes, "Treasure Trails reward; not guaranteed.",20220,20223,20226,20229,20232,20235);
        add(routes, "Vorkath rare drop; Dragon Slayer II access.",22111);
        add(routes, "Fortis Colosseum possible reward; combat and wave completion required.",28933,28936,28939);
        return Map.copyOf(routes);
    }

    private static void add(Map<Integer, String> routes, String text, int... ids)
    {
        for (int id : ids) routes.put(id, text);
    }

    static GearSmithActivityRewards.Goal goal(GearSmithEquipmentCatalog.Entry e,
            GearSmithPlayerProfile profile, long knownShopPrice,
            GearSmithActivityRewards.Goal activity, List<String> missing)
    {
        if (activity != null) return activity;
        if (e.fixedCost != null)
        {
            return new GearSmithActivityRewards.Goal(15,
                    "Obtain from " + e.acquisitionSource + ". "
                    + (knownShopPrice == 0 ? "Recorded reward/reclaim cost: 0 GP."
                    : "Recorded shop/replacement estimate: " + String.format(Locale.US, "%,d GP", knownShopPrice) + ".")
                    + " Stock and claim access are not verified.");
        }

        String route = ROUTES.get(e.itemId);
        if (!profile.isMembersWorld() && (e.itemId == 841 || e.itemId == 843 || e.itemId == 849 || e.itemId == 853))
            route = "Buy from an archery shop such as Lowe's in Varrock; shop stock not checked.";
        if (!profile.isMembersWorld() && e.itemId >= 882 && e.itemId <= 890 && e.itemId % 2 == 0)
            route = "Buy standard arrows from an archery shop; verify stock and quantity.";
        switch (e.itemId)
        {
            case 10822: case 10824: case 10826:
                if (!profile.isQuestComplete(Quest.THE_FREMENNIK_ISLES))
                    missing.add("Fremennik Isles access for the documented crafting route (completion is conservative)");
                if (e.itemId == 10826) checkRouteSkill(missing,profile,Skill.WOODCUTTING,56,"Neitiznot shield crafting route");
                break;
            case 29577:
                if (!profile.isQuestComplete(Quest.WHILE_GUTHIX_SLEEPS))
                    missing.add("While Guthix Sleeps for Tormented Demons");
                break;
            case 1333:
                route = profile.isMembersWorld()
                        ? "Drop from Zamorak warriors or fire giants; alternatively smith at 90 Smithing."
                        : "Smith at 90 Smithing (89 with a dwarven stout).";
                if (!profile.isMembersWorld())
                {
                    checkRouteSkill(missing, profile, Skill.SMITHING, 89, "smithing route (89 with boost; 90 normally)");
                }
                break;
            case 1289:
                route = "Buy from Scavvo's Rune Store in Champions' Guild (32 quest points; base price 20,800 GP), or smith.";
                break;
            case 861:
                if (profile.isMembersWorld()) route = "Fletch a magic shortbow or obtain one from a hard clue reward.";
                break;
            case 13263:
                checkRouteSkill(missing, profile, Skill.SLAYER, 85, "Abyssal Sire drop route");
                break;
            case 29796:
                checkRouteSkill(missing, profile, Skill.SLAYER, 92, "Araxxor drop route");
                if (!profile.isQuestComplete(Quest.PRIEST_IN_PERIL))
                    missing.add("Priest in Peril for Morytania drop route");
                break;
            case 20727:
                checkRouteSkill(missing, profile, Skill.SLAYER, 70, "Kurask drop route");
                break;
            case 11902:
                checkRouteSkill(missing, profile, Skill.SLAYER, 55, "Turoth drop route");
                break;
            case 13265:
                checkRouteSkill(missing, profile, Skill.SLAYER, 85, "abyssal demon drop route");
                break;
            case 21739:
            case 21742:
                checkRouteSkill(missing, profile, Skill.SLAYER, 75, "Grotesque Guardians route");
                break;
            case 29806:
            case 29801:
                checkRouteSkill(missing, profile, Skill.SLAYER, 92, "Araxyte / Araxxor drop route");
                if (!profile.isQuestComplete(Quest.PRIEST_IN_PERIL))
                    missing.add("Priest in Peril for Morytania drop route");
                // Rancour is an assembly route; a boost or existing component
                // may satisfy creation. Keep Crafting informational.
                break;
            case 12002:
                checkRouteSkill(missing, profile, Skill.SLAYER, 93, "Smoke devil drop route");
                break;
            case 4151:
                checkRouteSkill(missing, profile, Skill.SLAYER, 85, "abyssal demon route; boosts not checked");
                break;
            case 11840:
                checkRouteSkill(missing, profile, Skill.SLAYER, 83, "spiritual mage route; boosts not checked");
                break;
            case 24271:
                route = "Combine a helm of Neitiznot with a basilisk jaw after The Fremennik Exiles; jaw is a basilisk knight drop.";
                break;
            case 10499:
                route = "Ava: 75 steel arrows and an attractor or 999 GP; obtain after Animal Magnetism.";
                break;
            case 8880:
                route = "Buy from Nardok's Bone Weapons in Dorgesh-Kaan mines; quest and shop access not verified.";
                break;
            case 8882:
                route = "Buy bone bolts from Nardok; verify shop access and quantity.";
                break;
        }
        if (route == null)
        {
            return new GearSmithActivityRewards.Goal(1000,
                    "Specific self-acquisition route is not catalogued yet; check the item on the OSRS Wiki.");
        }
        return new GearSmithActivityRewards.Goal(30, route);
    }

    private static void checkRouteSkill(List<String> missing, GearSmithPlayerProfile profile,
                                        Skill skill, int level, String route)
    {
        int actual = profile.getLevel(skill);
        if (actual < level)
        {
            missing.add(skill.name() + " " + level + " for " + route
                    + (actual < 0 ? " (level unavailable)" : " (current: " + actual + ")"));
        }
    }

    private GearSmithIronmanRoutes() {}
}

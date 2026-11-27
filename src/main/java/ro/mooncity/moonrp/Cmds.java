package ro.mooncity.moonrp;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;
import ro.mooncity.moonrp.data.House;
import ro.mooncity.moonrp.data.MoonData;
import ro.mooncity.moonrp.data.Region;
import ro.mooncity.moonrp.data.Syndicate;
import ro.mooncity.moonrp.data.Territory;

@Mod.EventBusSubscriber(modid = MoonRP.MODID)
public class Cmds {
    private static final int MAX_HOUSES_PER_PLAYER = 3;
    private static final long MAX_AMOUNT = 1_000_000_000L;
    /** invitatii la sindicat: jucator invitat -> numele sindicatului */
    private static final Map<UUID, String> INVITES = new HashMap<>();

    public static final String NPC_TAG = "moonrp_npc";

    @SubscribeEvent
    public static void register(RegisterCommandsEvent e) {
        CommandDispatcher<CommandSourceStack> d = e.getDispatcher();
        registerMoney(d);
        registerSelection(d);
        registerHouse(d);
        registerSyndicate(d);
        registerTerritory(d);
        registerMisc(d);
    }

    // ------------------------------------------------------------ helpers

    private static void ok(CommandSourceStack s, String t) {
        s.sendSuccess(() -> Component.literal(t), false);
    }

    private static int fail(CommandSourceStack s, String t) {
        s.sendFailure(Component.literal(t));
        return 0;
    }

    private static String nameOf(ServerPlayer p) {
        return p.getGameProfile().getName();
    }

    private static Syndicate syndicateOf(MoonData d, UUID id) {
        for (Syndicate s : d.syndicates.values()) if (s.members.containsKey(id)) return s;
        return null;
    }

    private static House houseAt(MoonData d, ServerPlayer p) {
        for (House h : d.houses.values()) if (h.region.contains(Selection.dimOf(p), p.blockPosition())) return h;
        return null;
    }

    // ------------------------------------------------------------ bani

    private static void registerMoney(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("bani")
                .executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    ok(c.getSource(), "Sold: " + Money.fmt(Money.get(p)) + "$");
                    return 1;
                })
                .then(Commands.literal("plateste")
                        .then(Commands.argument("jucator", EntityArgument.player())
                                .then(Commands.argument("suma", LongArgumentType.longArg(1, MAX_AMOUNT))
                                        .executes(Cmds::pay))))
                .then(Commands.literal("admin").requires(s -> s.hasPermission(2))
                        .then(Commands.literal("da")
                                .then(Commands.argument("jucator", EntityArgument.player())
                                        .then(Commands.argument("suma", LongArgumentType.longArg(1, MAX_AMOUNT))
                                                .executes(c -> {
                                                    ServerPlayer t = EntityArgument.getPlayer(c, "jucator");
                                                    long v = LongArgumentType.getLong(c, "suma");
                                                    Money.add(t, v);
                                                    ok(c.getSource(), "I-ai dat " + Money.fmt(v) + "$ lui " + nameOf(t) + ".");
                                                    return 1;
                                                }))))
                        .then(Commands.literal("seteaza")
                                .then(Commands.argument("jucator", EntityArgument.player())
                                        .then(Commands.argument("suma", LongArgumentType.longArg(0, MAX_AMOUNT))
                                                .executes(c -> {
                                                    ServerPlayer t = EntityArgument.getPlayer(c, "jucator");
                                                    long v = LongArgumentType.getLong(c, "suma");
                                                    Money.set(t, v);
                                                    ok(c.getSource(), "Soldul lui " + nameOf(t) + " este acum " + Money.fmt(v) + "$.");
                                                    return 1;
                                                }))))));
    }

    private static int pay(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer from = c.getSource().getPlayerOrException();
        ServerPlayer to = EntityArgument.getPlayer(c, "jucator");
        long amt = LongArgumentType.getLong(c, "suma");
        if (from == to) return fail(c.getSource(), "Nu iti poti plati tie.");
        if (!Money.take(from, amt)) return fail(c.getSource(), "Nu ai destui bani.");
        Money.add(to, amt);
        ok(c.getSource(), "Ai platit " + Money.fmt(amt) + "$ lui " + nameOf(to) + ".");
        to.sendSystemMessage(Component.literal(nameOf(from) + " ti-a platit " + Money.fmt(amt) + "$."));
        return 1;
    }

    // ------------------------------------------------------------ selectie

    private static void registerSelection(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("selectie").requires(s -> s.hasPermission(2))
                .then(Commands.literal("pos1").executes(c -> setPos(c, 1)))
                .then(Commands.literal("pos2").executes(c -> setPos(c, 2))));
    }

    private static int setPos(CommandContext<CommandSourceStack> c, int n) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        Selection.set(p, n);
        ok(c.getSource(), "Punctul " + n + " setat la " + p.blockPosition().getX() + ", " + p.blockPosition().getZ() + ".");
        return 1;
    }

    // ------------------------------------------------------------ case

    private static void registerHouse(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("casa")
                .then(Commands.literal("creeaza").requires(s -> s.hasPermission(2))
                        .then(Commands.argument("nume", StringArgumentType.word())
                                .then(Commands.argument("pret", LongArgumentType.longArg(1, MAX_AMOUNT))
                                        .executes(c -> {
                                            ServerPlayer p = c.getSource().getPlayerOrException();
                                            String name = StringArgumentType.getString(c, "nume");
                                            long price = LongArgumentType.getLong(c, "pret");
                                            Region r = Selection.get(p);
                                            if (r == null) return fail(c.getSource(), "Seteaza 2 puncte cu /selectie pos1 si /selectie pos2.");
                                            MoonData md = MoonData.get(p.server);
                                            if (md.houses.containsKey(name.toLowerCase())) return fail(c.getSource(), "Exista deja o casa cu acest nume.");
                                            for (House h : md.houses.values()) {
                                                if (h.region.overlaps(r)) return fail(c.getSource(), "Zona se suprapune cu casa " + h.name + ".");
                                            }
                                            md.houses.put(name.toLowerCase(), new House(name, price, r));
                                            md.setDirty();
                                            ok(c.getSource(), "Casa " + name + " creata, pret " + Money.fmt(price) + "$.");
                                            return 1;
                                        }))))
                .then(Commands.literal("sterge").requires(s -> s.hasPermission(2))
                        .then(Commands.argument("nume", StringArgumentType.word())
                                .executes(c -> {
                                    MoonData md = MoonData.get(c.getSource().getServer());
                                    String name = StringArgumentType.getString(c, "nume").toLowerCase();
                                    if (md.houses.remove(name) == null) return fail(c.getSource(), "Casa nu exista.");
                                    md.setDirty();
                                    ok(c.getSource(), "Casa a fost stearsa.");
                                    return 1;
                                })))
                .then(Commands.literal("lista").executes(c -> {
                    MoonData md = MoonData.get(c.getSource().getServer());
                    if (md.houses.isEmpty()) {
                        ok(c.getSource(), "Nu exista case.");
                        return 1;
                    }
                    for (House h : md.houses.values()) {
                        ok(c.getSource(), h.name + " - " + (h.owner == null ? "de vanzare, " + Money.fmt(h.price) + "$" : "proprietar " + h.ownerName));
                    }
                    return 1;
                }))
                .then(Commands.literal("info").executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    MoonData md = MoonData.get(p.server);
                    House h = houseAt(md, p);
                    if (h == null) return fail(c.getSource(), "Nu esti intr-o casa.");
                    ok(c.getSource(), h.name + " | pret " + Money.fmt(h.price) + "$ | " + (h.owner == null ? "de vanzare" : "proprietar " + h.ownerName));
                    return 1;
                }))
                .then(Commands.literal("cumpara").executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    MoonData md = MoonData.get(p.server);
                    House h = houseAt(md, p);
                    if (h == null) return fail(c.getSource(), "Trebuie sa stai in casa pe care vrei s-o cumperi.");
                    if (h.owner != null) return fail(c.getSource(), "Casa are deja proprietar.");
                    int owned = 0;
                    for (House x : md.houses.values()) if (p.getUUID().equals(x.owner)) owned++;
                    if (owned >= MAX_HOUSES_PER_PLAYER) return fail(c.getSource(), "Poti avea maxim " + MAX_HOUSES_PER_PLAYER + " case.");
                    if (!Money.take(p, h.price)) return fail(c.getSource(), "Nu ai destui bani (" + Money.fmt(h.price) + "$).");
                    h.owner = p.getUUID();
                    h.ownerName = nameOf(p);
                    h.trusted.clear();
                    md.setDirty();
                    ok(c.getSource(), "Ai cumparat casa " + h.name + " cu " + Money.fmt(h.price) + "$.");
                    return 1;
                }))
                .then(Commands.literal("vinde").executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    MoonData md = MoonData.get(p.server);
                    House h = houseAt(md, p);
                    if (h == null || !p.getUUID().equals(h.owner)) return fail(c.getSource(), "Trebuie sa stai in casa ta.");
                    long refund = h.price / 2;
                    Money.add(p, refund);
                    h.owner = null;
                    h.ownerName = "";
                    h.trusted.clear();
                    md.setDirty();
                    ok(c.getSource(), "Ai vandut casa inapoi si ai primit " + Money.fmt(refund) + "$.");
                    return 1;
                }))
                .then(Commands.literal("adauga")
                        .then(Commands.argument("jucator", EntityArgument.player())
                                .executes(c -> trust(c, true))))
                .then(Commands.literal("scoate")
                        .then(Commands.argument("jucator", EntityArgument.player())
                                .executes(c -> trust(c, false)))));
    }

    private static int trust(CommandContext<CommandSourceStack> c, boolean add) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        ServerPlayer t = EntityArgument.getPlayer(c, "jucator");
        MoonData md = MoonData.get(p.server);
        House h = houseAt(md, p);
        if (h == null || !p.getUUID().equals(h.owner)) return fail(c.getSource(), "Trebuie sa stai in casa ta.");
        if (add) h.trusted.add(t.getUUID());
        else h.trusted.remove(t.getUUID());
        md.setDirty();
        ok(c.getSource(), nameOf(t) + (add ? " poate acum sa intre si sa construiasca in casa." : " nu mai are acces in casa."));
        return 1;
    }

    // ------------------------------------------------------------ sindicate

    private static void registerSyndicate(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("sindicat")
                .then(Commands.literal("creeaza")
                        .then(Commands.argument("nume", StringArgumentType.word())
                                .executes(c -> {
                                    ServerPlayer p = c.getSource().getPlayerOrException();
                                    String name = StringArgumentType.getString(c, "nume");
                                    MoonData md = MoonData.get(p.server);
                                    if (!name.matches("[A-Za-z0-9_]{3,16}")) return fail(c.getSource(), "Numele: 3-16 litere, cifre sau _.");
                                    if (md.syndicates.containsKey(name.toLowerCase())) return fail(c.getSource(), "Exista deja un sindicat cu acest nume.");
                                    if (syndicateOf(md, p.getUUID()) != null) return fail(c.getSource(), "Esti deja intr-un sindicat.");
                                    Syndicate s = new Syndicate(name, p.getUUID());
                                    s.members.put(p.getUUID(), nameOf(p));
                                    md.syndicates.put(name.toLowerCase(), s);
                                    md.setDirty();
                                    p.server.getPlayerList().broadcastSystemMessage(
                                            Component.literal("Sindicatul " + name + " a fost creat de " + nameOf(p) + "."), false);
                                    return 1;
                                })))
                .then(Commands.literal("invita")
                        .then(Commands.argument("jucator", EntityArgument.player())
                                .executes(c -> {
                                    ServerPlayer p = c.getSource().getPlayerOrException();
                                    ServerPlayer t = EntityArgument.getPlayer(c, "jucator");
                                    MoonData md = MoonData.get(p.server);
                                    Syndicate s = syndicateOf(md, p.getUUID());
                                    if (s == null || !s.leader.equals(p.getUUID())) return fail(c.getSource(), "Doar liderul poate invita.");
                                    if (syndicateOf(md, t.getUUID()) != null) return fail(c.getSource(), nameOf(t) + " este deja intr-un sindicat.");
                                    INVITES.put(t.getUUID(), s.name);
                                    t.sendSystemMessage(Component.literal("Ai fost invitat in sindicatul " + s.name + ". Scrie /sindicat accepta."));
                                    ok(c.getSource(), "Invitatie trimisa lui " + nameOf(t) + ".");
                                    return 1;
                                })))
                .then(Commands.literal("accepta").executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    MoonData md = MoonData.get(p.server);
                    String inv = INVITES.remove(p.getUUID());
                    if (inv == null) return fail(c.getSource(), "Nu ai nicio invitatie.");
                    Syndicate s = md.syndicates.get(inv.toLowerCase());
                    if (s == null) return fail(c.getSource(), "Sindicatul nu mai exista.");
                    if (syndicateOf(md, p.getUUID()) != null) return fail(c.getSource(), "Esti deja intr-un sindicat.");
                    s.members.put(p.getUUID(), nameOf(p));
                    md.setDirty();
                    ok(c.getSource(), "Ai intrat in sindicatul " + s.name + ".");
                    return 1;
                }))
                .then(Commands.literal("paraseste").executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    MoonData md = MoonData.get(p.server);
                    Syndicate s = syndicateOf(md, p.getUUID());
                    if (s == null) return fail(c.getSource(), "Nu esti intr-un sindicat.");
                    if (s.leader.equals(p.getUUID())) return fail(c.getSource(), "Liderul nu poate pleca. Foloseste /sindicat desfiinteaza.");
                    s.members.remove(p.getUUID());
                    md.setDirty();
                    ok(c.getSource(), "Ai parasit sindicatul " + s.name + ".");
                    return 1;
                }))
                .then(Commands.literal("dai-afara")
                        .then(Commands.argument("nume", StringArgumentType.word())
                                .executes(c -> {
                                    ServerPlayer p = c.getSource().getPlayerOrException();
                                    String who = StringArgumentType.getString(c, "nume");
                                    MoonData md = MoonData.get(p.server);
                                    Syndicate s = syndicateOf(md, p.getUUID());
                                    if (s == null || !s.leader.equals(p.getUUID())) return fail(c.getSource(), "Doar liderul poate da afara.");
                                    UUID target = null;
                                    for (Map.Entry<UUID, String> e : s.members.entrySet()) if (e.getValue().equalsIgnoreCase(who)) target = e.getKey();
                                    if (target == null) return fail(c.getSource(), "Nu exista un membru cu acest nume.");
                                    if (target.equals(s.leader)) return fail(c.getSource(), "Nu te poti da afara pe tine.");
                                    s.members.remove(target);
                                    md.setDirty();
                                    ok(c.getSource(), who + " a fost dat afara din sindicat.");
                                    return 1;
                                })))
                .then(Commands.literal("desfiinteaza").executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    MoonData md = MoonData.get(p.server);
                    Syndicate s = syndicateOf(md, p.getUUID());
                    if (s == null || !s.leader.equals(p.getUUID())) return fail(c.getSource(), "Doar liderul poate desfiinta sindicatul.");
                    md.syndicates.remove(s.name.toLowerCase());
                    for (Territory t : md.territories.values()) if (t.syndicate.equalsIgnoreCase(s.name)) t.syndicate = "";
                    md.setDirty();
                    p.server.getPlayerList().broadcastSystemMessage(Component.literal("Sindicatul " + s.name + " a fost desfiintat."), false);
                    return 1;
                }))
                .then(Commands.literal("info").executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    MoonData md = MoonData.get(p.server);
                    Syndicate s = syndicateOf(md, p.getUUID());
                    if (s == null) return fail(c.getSource(), "Nu esti intr-un sindicat.");
                    return showSyndicate(c.getSource(), md, s);
                })
                        .then(Commands.argument("nume", StringArgumentType.word()).executes(c -> {
                            MoonData md = MoonData.get(c.getSource().getServer());
                            Syndicate s = md.syndicates.get(StringArgumentType.getString(c, "nume").toLowerCase());
                            if (s == null) return fail(c.getSource(), "Sindicatul nu exista.");
                            return showSyndicate(c.getSource(), md, s);
                        })))
                .then(Commands.literal("lista").executes(c -> {
                    MoonData md = MoonData.get(c.getSource().getServer());
                    if (md.syndicates.isEmpty()) {
                        ok(c.getSource(), "Nu exista sindicate.");
                        return 1;
                    }
                    for (Syndicate s : md.syndicates.values()) ok(c.getSource(), s.name + " - " + s.members.size() + " membri");
                    return 1;
                })));
    }

    private static int showSyndicate(CommandSourceStack src, MoonData md, Syndicate s) {
        ok(src, "Sindicat: " + s.name + " | Lider: " + s.members.getOrDefault(s.leader, "?") + " | Membri: " + String.join(", ", s.members.values()));
        StringBuilder terr = new StringBuilder();
        for (Territory t : md.territories.values()) if (t.syndicate.equalsIgnoreCase(s.name)) terr.append(t.name).append(' ');
        ok(src, "Teritorii: " + (terr.length() == 0 ? "niciunul" : terr.toString().trim()));
        return 1;
    }

    // ------------------------------------------------------------ teritorii

    private static void registerTerritory(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("teritoriu")
                .then(Commands.literal("creeaza").requires(s -> s.hasPermission(2))
                        .then(Commands.argument("nume", StringArgumentType.word())
                                .executes(c -> {
                                    ServerPlayer p = c.getSource().getPlayerOrException();
                                    String name = StringArgumentType.getString(c, "nume");
                                    Region r = Selection.get(p);
                                    if (r == null) return fail(c.getSource(), "Seteaza 2 puncte cu /selectie pos1 si /selectie pos2.");
                                    MoonData md = MoonData.get(p.server);
                                    if (md.territories.containsKey(name.toLowerCase())) return fail(c.getSource(), "Exista deja un teritoriu cu acest nume.");
                                    md.territories.put(name.toLowerCase(), new Territory(name, r));
                                    md.setDirty();
                                    ok(c.getSource(), "Teritoriul " + name + " a fost creat.");
                                    return 1;
                                })))
                .then(Commands.literal("sterge").requires(s -> s.hasPermission(2))
                        .then(Commands.argument("nume", StringArgumentType.word())
                                .executes(c -> {
                                    MoonData md = MoonData.get(c.getSource().getServer());
                                    if (md.territories.remove(StringArgumentType.getString(c, "nume").toLowerCase()) == null)
                                        return fail(c.getSource(), "Teritoriul nu exista.");
                                    md.setDirty();
                                    ok(c.getSource(), "Teritoriul a fost sters.");
                                    return 1;
                                })))
                .then(Commands.literal("atribuie").requires(s -> s.hasPermission(2))
                        .then(Commands.argument("teritoriu", StringArgumentType.word())
                                .then(Commands.argument("sindicat", StringArgumentType.word())
                                        .executes(c -> {
                                            MoonData md = MoonData.get(c.getSource().getServer());
                                            Territory t = md.territories.get(StringArgumentType.getString(c, "teritoriu").toLowerCase());
                                            if (t == null) return fail(c.getSource(), "Teritoriul nu exista.");
                                            Syndicate s = md.syndicates.get(StringArgumentType.getString(c, "sindicat").toLowerCase());
                                            if (s == null) return fail(c.getSource(), "Sindicatul nu exista.");
                                            t.syndicate = s.name;
                                            md.setDirty();
                                            ok(c.getSource(), "Teritoriul " + t.name + " apartine acum sindicatului " + s.name + ".");
                                            return 1;
                                        }))))
                .then(Commands.literal("elibereaza").requires(s -> s.hasPermission(2))
                        .then(Commands.argument("teritoriu", StringArgumentType.word())
                                .executes(c -> {
                                    MoonData md = MoonData.get(c.getSource().getServer());
                                    Territory t = md.territories.get(StringArgumentType.getString(c, "teritoriu").toLowerCase());
                                    if (t == null) return fail(c.getSource(), "Teritoriul nu exista.");
                                    t.syndicate = "";
                                    md.setDirty();
                                    ok(c.getSource(), "Teritoriul " + t.name + " este acum liber.");
                                    return 1;
                                })))
                .then(Commands.literal("lista").executes(c -> {
                    MoonData md = MoonData.get(c.getSource().getServer());
                    if (md.territories.isEmpty()) {
                        ok(c.getSource(), "Nu exista teritorii.");
                        return 1;
                    }
                    for (Territory t : md.territories.values())
                        ok(c.getSource(), t.name + " - " + (t.syndicate.isEmpty() ? "liber" : t.syndicate));
                    return 1;
                })));
    }

    // ------------------------------------------------------------ diverse

    private static void registerMisc(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("anunt").executes(c -> {
            Announcements.sendHistoryTo(c.getSource().getPlayerOrException());
            return 1;
        }));
        d.register(Commands.literal("vinde").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            Network.CH.send(PacketDistributor.PLAYER.with(() -> p), new Network.OpenSell());
            return 1;
        }));

        d.register(Commands.literal("moonrp").requires(s -> s.hasPermission(2))
                .then(Commands.literal("npc")
                        .then(Commands.literal("anunturi").executes(c -> spawnNpc(c, "anunturi")))
                        .then(Commands.literal("vanzare").executes(c -> spawnNpc(c, "vanzare")))
                        .then(Commands.literal("sterge").executes(c -> {
                            ServerPlayer p = c.getSource().getPlayerOrException();
                            List<Villager> near = p.serverLevel().getEntitiesOfClass(Villager.class,
                                    p.getBoundingBox().inflate(4), v -> v.getPersistentData().contains(NPC_TAG));
                            for (Villager v : near) v.discard();
                            ok(c.getSource(), near.size() + " NPC sters.");
                            return 1;
                        })))
                .then(Commands.literal("anunt")
                        .then(Commands.argument("text", StringArgumentType.greedyString())
                                .executes(c -> {
                                    Announcements.postFree(c.getSource().getPlayerOrException(), StringArgumentType.getString(c, "text"));
                                    return 1;
                                }))));
    }

    private static int spawnNpc(CommandContext<CommandSourceStack> c, String type) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        ServerLevel level = p.serverLevel();
        Villager v = EntityType.VILLAGER.create(level);
        if (v == null) return fail(c.getSource(), "Nu am putut crea NPC-ul.");
        v.moveTo(p.getX(), p.getY(), p.getZ(), p.getYRot(), 0f);
        v.setNoAi(true);
        v.setInvulnerable(true);
        v.setPersistenceRequired();
        v.setCustomName(Component.literal(type.equals("anunturi") ? "Anunturi" : "Vanzare"));
        v.setCustomNameVisible(true);
        v.getPersistentData().putString(NPC_TAG, type);
        level.addFreshEntity(v);
        ok(c.getSource(), "NPC '" + type + "' creat.");
        return 1;
    }
}

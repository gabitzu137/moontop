package ro.mooncity.moonrp;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.server.ServerLifecycleHooks;
import ro.mooncity.moonrp.data.House;
import ro.mooncity.moonrp.data.MoonData;
import ro.mooncity.moonrp.data.Territory;

public class ServerEvents {
    /** ultima zona (casa/teritoriu) in care a fost jucatorul, ca sa nu repetam mesajul */
    private final Map<UUID, String> lastZone = new HashMap<>();
    private int secondTimer = 0;

    // ---------------------------------------------------------- NPC

    @SubscribeEvent
    public void onEntityInteract(PlayerInteractEvent.EntityInteract e) {
        Entity target = e.getTarget();
        if (!target.getPersistentData().contains(Cmds.NPC_TAG)) return;

        // oprim meniul de comert al satenului, pe client si pe server
        e.setCanceled(true);
        e.setCancellationResult(InteractionResult.SUCCESS);

        if (e.getLevel().isClientSide() || e.getHand() != InteractionHand.MAIN_HAND) return;
        if (!(e.getEntity() instanceof ServerPlayer p)) return;

        String type = target.getPersistentData().getString(Cmds.NPC_TAG);
        if (type.equals("anunturi")) {
            Announcements.sendHistoryTo(p);
        } else if (type.equals("vanzare")) {
            Network.CH.send(PacketDistributor.PLAYER.with(() -> p), new Network.OpenSell());
        }
    }

    // ---------------------------------------------------------- protectia caselor

    private boolean blocked(Player p, Level level, BlockPos pos) {
        if (p.hasPermissions(2)) return false;
        if (level.getServer() == null) return false;
        MoonData d = MoonData.get(level.getServer());
        String dim = level.dimension().location().toString();
        for (House h : d.houses.values()) {
            if (h.region.contains(dim, pos)) {
                if (h.owner == null) return true;
                return !(h.owner.equals(p.getUUID()) || h.trusted.contains(p.getUUID()));
            }
        }
        return false;
    }

    @SubscribeEvent
    public void onBreak(BlockEvent.BreakEvent e) {
        if (!(e.getLevel() instanceof ServerLevel level)) return;
        if (blocked(e.getPlayer(), level, e.getPos())) {
            e.setCanceled(true);
            e.getPlayer().displayClientMessage(Component.literal("Aceasta zona apartine unei case."), true);
        }
    }

    @SubscribeEvent
    public void onPlace(BlockEvent.EntityPlaceEvent e) {
        if (!(e.getLevel() instanceof ServerLevel level)) return;
        if (!(e.getEntity() instanceof Player p)) return;
        if (blocked(p, level, e.getPos())) {
            e.setCanceled(true);
            p.displayClientMessage(Component.literal("Aceasta zona apartine unei case."), true);
        }
    }

    /** Containerele (lazi, cuptoare etc.) dintr-o casa straina nu pot fi deschise. */
    @SubscribeEvent
    public void onRightClickBlock(PlayerInteractEvent.RightClickBlock e) {
        Level level = e.getLevel();
        if (level.isClientSide()) return;
        if (level.getBlockEntity(e.getPos()) == null) return;
        if (blocked(e.getEntity(), level, e.getPos())) {
            e.setCanceled(true);
            e.getEntity().displayClientMessage(Component.literal("Aceasta zona apartine unei case."), true);
        }
    }

    // ---------------------------------------------------------- tick-uri

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        if (++secondTimer < 20) return;
        secondTimer = 0;
        if (ServerLifecycleHooks.getCurrentServer() == null) return;
        Offers.tick(ServerLifecycleHooks.getCurrentServer());
    }

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        if (!(e.player instanceof ServerPlayer p)) return;
        if (p.tickCount % 20 != 0) return;

        MoonData d = MoonData.get(p.server);
        String dim = Selection.dimOf(p);
        BlockPos pos = p.blockPosition();

        String zone = "";
        Component msg = null;

        for (Territory t : d.territories.values()) {
            if (t.region.contains(dim, pos)) {
                zone = "T:" + t.name;
                msg = Component.literal("Teritoriu: " + t.name + (t.syndicate.isEmpty() ? " (liber)" : " | Sindicat: " + t.syndicate));
                break;
            }
        }
        if (zone.isEmpty()) {
            for (House h : d.houses.values()) {
                if (h.region.contains(dim, pos)) {
                    zone = "H:" + h.name;
                    msg = Component.literal("Casa " + h.name + (h.owner == null ? " - de vanzare, " + Money.fmt(h.price) + "$ (/casa cumpara)" : " - proprietar " + h.ownerName));
                    break;
                }
            }
        }

        String prev = lastZone.getOrDefault(p.getUUID(), "");
        if (!zone.equals(prev)) {
            lastZone.put(p.getUUID(), zone);
            if (msg != null) p.displayClientMessage(msg, true);
        }
    }

    @SubscribeEvent
    public void onLogout(PlayerEvent.PlayerLoggedOutEvent e) {
        lastZone.remove(e.getEntity().getUUID());
    }
}

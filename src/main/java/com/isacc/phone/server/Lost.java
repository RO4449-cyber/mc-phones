package com.isacc.phone.server;

import com.isacc.phone.item.ModItems;
import com.isacc.phone.net.Net;
import com.isacc.phone.net.RingPacket;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import org.jetbrains.annotations.Nullable;

public final class Lost {
    private static final String OWNER = "PhoneOwner";
    private static final int EVERY = 60;
    private static final int CHUNKS = 4;
    private static final double RANGE = 16.0;
    private static final List<Lost.Ring> RINGS = new ArrayList<>();
    private static int clock;

    @Nullable
    public static UUID owner(ItemStack stack) {
        CustomData cd = stack.get(DataComponents.CUSTOM_DATA);
        if (cd == null) return null;
        CompoundTag tag = cd.copyTag();
        var arr = tag.getIntArray("PhoneOwner");
        return arr.isPresent() && arr.get().length == 4 ? UUIDUtil.uuidFromIntArray(arr.get()) : null;
    }

    private static boolean belongs(ItemStack stack, UUID owner) {
        return stack.is(ModItems.PHONES) && owner.equals(owner(stack));
    }

    public static void tag(ServerPlayer player) {
        Inventory inventory = player.getInventory();

        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (stack.is(ModItems.PHONES) && owner(stack) == null) {
                CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putIntArray("PhoneOwner", UUIDUtil.uuidToIntArray(player.getUUID())));
            }
        }
    }

    @Nullable
    public static Lost.Spot find(MinecraftServer server, ServerPlayer owner) {
        UUID id = owner.getUUID();
        List<Lost.Spot> found = new ArrayList<>();

        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (p != owner) {
                Inventory inventory = p.getInventory();

                for (int i = 0; i < inventory.getContainerSize(); i++) {
                    if (belongs(inventory.getItem(i), id)) {
                        found.add(new Lost.Spot(p.level(), p, p.blockPosition()));
                        break;
                    }
                }
            }
        }

        for (ServerLevel level : server.getAllLevels()) {
            for (Entity e : level.getAllEntities()) {
                if (e instanceof ItemEntity item && belongs(item.getItem(), id)) {
                    found.add(new Lost.Spot(level, item, item.blockPosition()));
                } else if (e instanceof ItemFrame frame && belongs(frame.getItem(), id)) {
                    found.add(new Lost.Spot(level, frame, frame.blockPosition()));
                }
            }
        }

        ServerLevel here = owner.level();
        ChunkPos center = owner.chunkPosition();

        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                LevelChunk chunk = here.getChunkSource().getChunkNow(center.x + dx, center.z + dz);
                if (chunk != null) {
                    for (BlockEntity be : chunk.getBlockEntities().values()) {
                        if (be instanceof Container container) {
                            for (int ix = 0; ix < container.getContainerSize(); ix++) {
                                if (belongs(container.getItem(ix), id)) {
                                    found.add(new Lost.Spot(here, null, be.getBlockPos()));
                                    break;
                                }
                            }
                        }
                    }
                }
            }
        }

        Lost.Spot best = null;
        double nearest = Double.MAX_VALUE;

        for (Lost.Spot s : found) {
            double d = s.level() == here ? s.where().distSqr(owner.blockPosition()) : 8.988465674311579E307;
            if (best == null || d < nearest) {
                best = s;
                nearest = d;
            }
        }

        return best;
    }

    public static boolean ring(MinecraftServer server, ServerPlayer owner, int seconds) {
        Lost.Spot spot = find(server, owner);
        if (spot == null) {
            return false;
        } else {
            RINGS.removeIf(r -> r.owner.equals(owner.getUUID()));
            RINGS.add(new Lost.Ring(owner.getUUID(), spot, seconds * 20));
            return true;
        }
    }

    public static boolean ringing(UUID owner) {
        for (Lost.Ring r : RINGS) {
            if (r.owner.equals(owner)) {
                return true;
            }
        }

        return false;
    }

    public static void tick(MinecraftServer server) {
        if (++clock % 40 == 0) {
            for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                tag(p);
            }
        }

        Iterator<Lost.Ring> it = RINGS.iterator();

        while (it.hasNext()) {
            Lost.Ring r = it.next();
            ServerPlayer owner = server.getPlayerList().getPlayer(r.owner);
            Entity holder = r.spot.holder();
            if (--r.left <= 0 || owner == null || !PhoneService.lacksPhone(owner) || holder != null && holder.isRemoved()) {
                it.remove();
            } else if (r.next-- <= 0) {
                r.next = 60;
                BlockPos pos = r.spot.where();
                RingPacket packet = holder != null ? new RingPacket(holder.getId(), 0) : new RingPacket(-1, 0, pos);

                for (ServerPlayer p : r.spot.level().players()) {
                    if (p.distanceToSqr(pos.getCenter()) <= 256.0) {
                        Net.toPlayer(p, packet);
                    }
                }

                double up = holder instanceof ItemEntity ? 0.6 : 1.2;
                r.spot.level().sendParticles(ParticleTypes.NOTE, pos.getX() + 0.5, pos.getY() + up, pos.getZ() + 0.5, 3, 0.25, 0.1, 0.25, 1.0);
            }
        }
    }

    public static void reset() {
        RINGS.clear();
        clock = 0;
    }

    private Lost() {
    }

    private static final class Ring {
        final UUID owner;
        final Lost.Spot spot;
        int left;
        int next;

        Ring(UUID owner, Lost.Spot spot, int left) {
            this.owner = owner;
            this.spot = spot;
            this.left = left;
        }
    }

    public record Spot(ServerLevel level, @Nullable Entity holder, BlockPos pos) {
        BlockPos where() {
            return this.holder != null ? this.holder.blockPosition() : this.pos;
        }
    }
}

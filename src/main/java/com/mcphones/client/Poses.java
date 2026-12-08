package com.mcphones.client;

import com.mcphones.net.ActionPacket;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public final class Poses {
    private static final ParticleOptions[] REACTIONS = new ParticleOptions[]{
        ParticleTypes.HEART, ParticleTypes.HAPPY_VILLAGER, ParticleTypes.NOTE, ParticleTypes.END_ROD, ParticleTypes.FLAME, ParticleTypes.FIREWORK
    };
    private static final Map<Integer, Integer> POSES = new HashMap<>();
    private static int sent = 0;

    public static void applyPose(HumanoidModel<?> model, HumanoidArm arm, int pose, boolean lens) {
        if (lens) {
            hold(model, arm, -1.4F, -0.2F, 0.15F);
        } else if (pose == 2) {
            hold(model, arm, -1.3F, -0.42F, 0.3F);
        } else if (pose == 3) {
            hold(model, arm, -1.15F, 0.5F, 0.45F);
        } else if (pose == 1) {
            hold(model, arm, -1.5F, 0.38F, 0.7F);
        }
    }

    private static void hold(HumanoidModel<?> model, HumanoidArm arm, float lift, float inward, float follow) {
        ModelPart part = arm == HumanoidArm.RIGHT ? model.rightArm : model.leftArm;
        float turn = Mth.wrapDegrees(model.head.yRot * (180.0F / (float)Math.PI)) * (float)(Math.PI / 180.0);
        part.xRot = lift + model.head.xRot * follow;
        part.yRot = turn * follow + (arm == HumanoidArm.RIGHT ? -inward : inward);
        part.zRot = 0.0F;
    }

    /** Pose 3: on a FaceTime / video call, holding the phone up like a selfie. */
    public static final int FACETIME = 3;

    /** Called after vanilla posed a player model; raises the arm that holds the phone. */
    public static void model(HumanoidModel<?> model, net.minecraft.client.renderer.entity.state.AvatarRenderState state) {
        int pose = poseOf(state.id);
        if (pose != 0) {
            applyPose(model, pose == FACETIME ? faceTimeArm(state) : state.mainArm, pose, false);
        }
    }

    /** FaceTime uses the offhand so your main hand stays free, unless the offhand is busy with something else. */
    public static HumanoidArm faceTimeArm(net.minecraft.client.renderer.entity.state.ArmedEntityRenderState state) {
        HumanoidArm off = state.mainArm.getOpposite();
        ItemStack offStack = off == HumanoidArm.LEFT ? state.leftHandItemStack : state.rightHandItemStack;
        ItemStack mainStack = off == HumanoidArm.LEFT ? state.rightHandItemStack : state.leftHandItemStack;
        if (!free(offStack) && free(mainStack)) {
            return state.mainArm;
        }

        return off;
    }

    private static boolean free(ItemStack stack) {
        return stack == null || stack.isEmpty() || isPhone(stack);
    }

    public static boolean isPhone(ItemStack stack) {
        return stack.getItem() instanceof com.mcphones.item.PhoneItem || PhoneClient.isPaperPhone(stack);
    }

    /** The phone to draw in a FaceTime hand: your own phone if we can find it, otherwise a plain one. */
    public static ItemStack phoneFor(Entity entity) {
        if (entity instanceof Player player) {
            for (ItemStack stack : player.getInventory().getNonEquipmentItems()) {
                if (!stack.isEmpty() && isPhone(stack)) {
                    return stack;
                }
            }
        }

        return new ItemStack(com.mcphones.item.ModItems.PHONE);
    }

    /** True while the local player is on FaceTime and the phone should show in first person. */
    public static boolean faceTimeLocal() {
        return !Camera.active() && Video.on() && PhoneClient.call.active();
    }

    public static int mine() {
        if (Camera.active()) {
            return Camera.selfie() ? 2 : 1;
        } else {
            return Video.mine() != 0 ? 3 : 0;
        }
    }

    public static void tick() {
        int want = mine();
        if (want != sent) {
            sent = want;
            PhoneClient.act(ActionPacket.Op.CAMERA, String.valueOf(want));
        }
    }

    public static void reset() {
        POSES.clear();
        sent = 0;
    }

    public static int poseOf(int entityId) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && mc.player.getId() == entityId) {
            return mine();
        }
        return POSES.getOrDefault(entityId, 0);
    }

    public static int poseOf(Player player) {
        return player == Minecraft.getInstance().player ? mine() : POSES.getOrDefault(player.getId(), 0);
    }

    public static void cue(int entity, int kind) {
        if (kind <= 3) {
            if (kind == 0) {
                POSES.remove(entity);
            } else {
                POSES.put(entity, kind);
            }
        } else {
            ClientLevel level = Minecraft.getInstance().level;
            Entity at = level == null ? null : level.getEntity(entity);
            if (at != null) {
                if (kind != 8 && kind != 9) {
                    int reaction = kind - 16;
                    if (reaction >= 0 && reaction < REACTIONS.length) {
                        burst(level, at, reaction);
                    }
                } else {
                    Tones.shutterFrom(at);
                    if (kind == 9) {
                        Vec3 eye = at.getEyePosition().add(at.getLookAngle().scale(0.6));
                        level.addParticle(ColorParticleOption.create(ParticleTypes.FLASH, 0xFFFFFFFF), eye.x, eye.y, eye.z, 0.0, 0.0, 0.0);
                    }
                }
            }
        }
    }

    private static void burst(ClientLevel level, Entity at, int reaction) {
        RandomSource random = level.getRandom();
        ParticleOptions type = REACTIONS[reaction];
        int count = reaction == 0 ? 5 : 9;
        double top = at.getY() + at.getBbHeight() + 0.25;

        for (int i = 0; i < count; i++) {
            double x = at.getX() + (random.nextDouble() - 0.5) * 0.9;
            double z = at.getZ() + (random.nextDouble() - 0.5) * 0.9;
            double y = top + random.nextDouble() * 0.4;
            if (type == ParticleTypes.NOTE) {
                level.addParticle(type, x, y, z, random.nextInt(24) / 24.0, 0.0, 0.0);
            } else {
                level.addParticle(type, x, y, z, (random.nextDouble() - 0.5) * 0.04, 0.03 + random.nextDouble() * 0.05, (random.nextDouble() - 0.5) * 0.04);
            }
        }
    }

    private Poses() {
    }
}

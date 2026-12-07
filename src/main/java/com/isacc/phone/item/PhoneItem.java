package com.isacc.phone.item;

import com.isacc.phone.IsaacPhone;
import com.isacc.phone.server.Swaps;
import java.util.function.Consumer;
import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.Item.TooltipContext;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

public class PhoneItem extends Item {
    private final Identifier skin;

    public PhoneItem(Properties properties) {
        this(properties, IsaacPhone.id("modern"));
    }

    public PhoneItem(Properties properties, Identifier skin) {
        super(properties);
        this.skin = skin;
    }

    public Identifier skin() {
        return this.skin;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide() && FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT) {
            ClientOpener.open(this.skin);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (target instanceof Player other) {
            if (player instanceof ServerPlayer me && other instanceof ServerPlayer them) {
                Swaps.bump(me, them);
            }
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
        lines.accept(Component.translatable("item.isaacphone.phone.hint", Component.keybind("key.isaacphone.open")).withStyle(ChatFormatting.GRAY));
        lines.accept(Component.translatable("item.isaacphone.phone.swap_hint").withStyle(ChatFormatting.GRAY));
    }

    private static final class ClientOpener {
        static void open(Identifier skin) {
            com.isacc.phone.client.PhoneClient.open(skin);
        }
    }
}

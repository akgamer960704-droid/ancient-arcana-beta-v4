package com.ancientarcana.item;

import com.ancientarcana.entity.AncientGrimoireEntity;
import com.ancientarcana.registry.ModEntities;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Ancient Grimoire item: Right-click any solid block to place the 3D closed Ancient Grimoire entity
 * on top of it, facing the player. Right-click the placed 3D Grimoire to unbuckle its leather straps,
 * open its animated pages, browse Ancient spells, and hold to learn (requires 1,000 Max & Current Mana).
 */
public class AncientGrimoireItem extends Item {
    public static final int REQUIRED_MANA = 1000;

    public AncientGrimoireItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        BlockPos clickedPos = context.getClickedPos();
        Direction face = context.getClickedFace();
        BlockState clickedState = level.getBlockState(clickedPos);

        // Must be placed on top of a solid support surface (or adjacent block's top surface if side-clicked)
        BlockPos supportPos = (face == Direction.UP) ? clickedPos : clickedPos.relative(face).below();
        BlockPos spawnPos = supportPos.above();
        BlockState supportState = level.getBlockState(supportPos);

        if (!supportState.isFaceSturdy(level, supportPos, Direction.UP) && !clickedState.isSolid()) {
            if (!level.isClientSide && player != null) {
                player.displayClientMessage(
                        Component.translatable("message.ancient_arcana.grimoire_place_solid").withStyle(ChatFormatting.RED),
                        true
                );
            }
            return InteractionResult.FAIL;
        }

        if (!level.getBlockState(spawnPos).canBeReplaced()) {
            return InteractionResult.FAIL;
        }

        // Prevent stacking two Grimoires on the exact same block space
        AABB checkBox = new AABB(spawnPos).inflate(0.15D);
        if (!level.getEntitiesOfClass(AncientGrimoireEntity.class, checkBox).isEmpty()) {
            return InteractionResult.FAIL;
        }

        if (level instanceof ServerLevel serverLevel) {
            AncientGrimoireEntity grimoire = new AncientGrimoireEntity(ModEntities.ANCIENT_GRIMOIRE.get(), serverLevel);
            double x = spawnPos.getX() + 0.5D;
            double y = spawnPos.getY();
            double z = spawnPos.getZ() + 0.5D;
            grimoire.setPos(x, y, z);

            // Snap yaw cleanly to 90-degree cardinal or smooth player-facing angle so the 'N' reading side faces the placer
            float facingYaw = player != null ? Math.round(player.getYRot() / 90.0F) * 90.0F : 0.0F;
            grimoire.setPlacedYaw(facingYaw);
            if (player != null) {
                grimoire.setOwnerUUID(player.getUUID());
            }

            serverLevel.addFreshEntity(grimoire);
            serverLevel.playSound(null, spawnPos, SoundEvents.BOOK_PUT, SoundSource.BLOCKS, 1.0F, 0.85F);

            ItemStack stack = context.getItemInHand();
            if (player == null || !player.getAbilities().instabuild) {
                stack.shrink(1);
            }
        }

        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide) {
            player.displayClientMessage(
                    Component.translatable("message.ancient_arcana.grimoire_place_hint").withStyle(Style.EMPTY.withColor(0xD4AF37)),
                    true
            );
        }
        return InteractionResultHolder.pass(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        tooltip.add(Component.translatable("tooltip.ancient_arcana.ancient_grimoire.line1")
                .withStyle(Style.EMPTY.withColor(0x9FA8DA)));
        tooltip.add(Component.translatable("tooltip.ancient_arcana.ancient_grimoire.mana_req", REQUIRED_MANA)
                .withStyle(Style.EMPTY.withColor(0xD4AF37)));
    }
}

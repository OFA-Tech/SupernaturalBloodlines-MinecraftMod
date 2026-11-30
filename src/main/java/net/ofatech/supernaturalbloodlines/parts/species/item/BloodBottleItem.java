package net.ofatech.supernaturalbloodlines.parts.species.item;

import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.ofatech.supernaturalbloodlines.parts.species.SpeciesRegistries;

/**
 * Unified blood bottle (R40, R164): replaces KlausBloodItem, HybridBloodItem, OriginalBloodItem.
 * Stores blood metadata in NBT alongside fluid amount.
 */
public final class BloodBottleItem extends Item {
 private static final int DRINK_TICKS = 32;
 private static final String TAG_BLOOD_TYPE = "blood_type";
 private static final String TAG_SOURCE_UUID = "source_uuid";
 private static final String TAG_SOURCE_NAME = "source_name";
 private static final String TAG_ORIGINAL_NAME = "original_name";
 private static final String TAG_DISCOVERED = "discovered";

 public enum BloodType {
 ORIGINAL, HYBRID, KLAUS, PLAYER, NPC
 }

 public BloodBottleItem(Properties properties) {
 super(properties.stacksTo(1));
 }

 @Override
 public UseAnim getUseAnimation(ItemStack stack) {
 return UseAnim.DRINK;
 }

 @Override
 public int getUseDuration(ItemStack stack, LivingEntity entity) {
 return DRINK_TICKS;
 }

 @Override
 public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
 ItemStack stack = player.getItemInHand(hand);
 if (level.isClientSide || !(player instanceof ServerPlayer sp)) {
 return InteractionResultHolder.pass(stack);
 }
 // Only werewolves can drink this to start hybrid transition
 if (!canDrink(sp, stack)) {
 return InteractionResultHolder.fail(stack);
 }
 return ItemUtils.startUsingInstantly(level, player, hand);
 }

 private boolean canDrink(ServerPlayer player, ItemStack stack) {
 CompoundTag tag = stack.getOrDefault(net.minecraft.core.component.DataComponents.CUSTOM_DATA, net.minecraft.world.item.component.CustomData.EMPTY).copyTag();
 if (!tag.contains(TAG_BLOOD_TYPE)) {
 return false;
 }
 // Werewolves can drink any blood type for hybrid transition
 // Others may have different rules based on blood type
 return true;
 }

 @Override
 public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
 if (!(entity instanceof ServerPlayer player)) {
 return stack;
 }

 CompoundTag tag = stack.getOrDefault(net.minecraft.core.component.DataComponents.CUSTOM_DATA, net.minecraft.world.item.component.CustomData.EMPTY).copyTag();
 String bloodType = tag.getString(TAG_BLOOD_TYPE);

 // Apply ORIGINAL_BLOOD_EFFECT for hybrid transition
 if ("original".equals(bloodType) || "klaus".equals(bloodType) || "hybrid".equals(bloodType)) {
 player.addEffect(new net.minecraft.world.effect.MobEffectInstance(
 SpeciesRegistries.ORIGINAL_BLOOD_EFFECT, 6000, 0, false, false));

 // Store blood source data for TransitionHandler
 if (tag.hasUUID(TAG_SOURCE_UUID)) {
 player.setData(SpeciesRegistries.BLOOD_SOURCE, tag.getUUID(TAG_SOURCE_UUID));
 }
 if (tag.contains(TAG_SOURCE_NAME)) {
 player.setData(SpeciesRegistries.BLOOD_SOURCE_SPECIES, tag.getString(TAG_SOURCE_NAME));
 }
 }

 // Consume one unit of fluid (if using fluid system) or just consume the item
 return ItemUtils.createFilledResult(stack, player, new ItemStack(Items.GLASS_BOTTLE));
 }

 @Override
 public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
 CompoundTag tag = stack.getOrDefault(net.minecraft.core.component.DataComponents.CUSTOM_DATA, net.minecraft.world.item.component.CustomData.EMPTY).copyTag();

 String bloodType = tag.getString(TAG_BLOOD_TYPE);
 String sourceName = tag.getString(TAG_SOURCE_NAME);
 String originalName = tag.getString(TAG_ORIGINAL_NAME);
 boolean discovered = tag.getBoolean(TAG_DISCOVERED);

 // Show blood type
 if (!bloodType.isEmpty()) {
 tooltip.add(Component.translatable("tooltip.supernaturalbloodlines.blood_type." + bloodType)
 .withStyle(ChatFormatting.RED));
 }

 // Show source name (hidden as "?" until discovered for Originals)
 if (!sourceName.isEmpty()) {
 if ("original".equals(bloodType) && !discovered) {
 tooltip.add(Component.translatable("tooltip.supernaturalbloodlines.blood_source", "?")
 .withStyle(ChatFormatting.GRAY));
 } else {
 tooltip.add(Component.translatable("tooltip.supernaturalbloodlines.blood_source", sourceName)
 .withStyle(ChatFormatting.GRAY));
 }
 }

 // Show original name if known
 if (!originalName.isEmpty() && !originalName.equals("?")) {
 if (!discovered && "original".equals(bloodType)) {
 tooltip.add(Component.translatable("tooltip.supernaturalbloodlines.original_blood", "?")
 .withStyle(ChatFormatting.DARK_RED));
 } else {
 tooltip.add(Component.translatable("tooltip.supernaturalbloodlines.original_blood", originalName)
 .withStyle(ChatFormatting.DARK_RED));
 }
 }
 }

 /**
 * Creates a blood bottle with the given metadata.
 */
 public static ItemStack create(BloodType type, @Nullable UUID sourceUuid, @Nullable String sourceName,
 @Nullable String originalName, boolean discovered) {
 ItemStack stack = new ItemStack(net.ofatech.supernaturalbloodlines.parts.species.SpeciesRegistries.BLOOD_BOTTLE.get());
 CompoundTag tag = new CompoundTag();
 tag.putString(TAG_BLOOD_TYPE, type.name().toLowerCase());
 if (sourceUuid != null) {
 tag.putUUID(TAG_SOURCE_UUID, sourceUuid);
 }
 if (sourceName != null) {
 tag.putString(TAG_SOURCE_NAME, sourceName);
 }
 if (originalName != null) {
 tag.putString(TAG_ORIGINAL_NAME, originalName);
 }
 tag.putBoolean(TAG_DISCOVERED, discovered);
 stack.set(net.minecraft.core.component.DataComponents.CUSTOM_DATA, net.minecraft.world.item.component.CustomData.of(tag));
 return stack;
 }

 /**
 * Creates a Klaus blood bottle.
 */
 public static ItemStack createKlausBlood(boolean discovered) {
 return create(BloodType.KLAUS, null, "Klaus", "Klaus Mikaelson", discovered);
 }

 /**
 * Creates a player blood bottle (from vampire bite).
 */
 public static ItemStack createPlayerBlood(UUID playerUuid, String playerName) {
 return create(BloodType.PLAYER, playerUuid, playerName, null, true);
 }

 /**
 * Creates an NPC blood bottle.
 */
 public static ItemStack createNpcBlood(String npcType, String npcName) {
 return create(BloodType.NPC, null, npcName, null, true);
 }

 /**
 * Gets the blood type from the stack.
 */
 public static BloodType getBloodType(ItemStack stack) {
 CompoundTag tag = stack.getOrDefault(net.minecraft.core.component.DataComponents.CUSTOM_DATA, net.minecraft.world.item.component.CustomData.EMPTY).copyTag();
 if (!tag.contains(TAG_BLOOD_TYPE)) {
 return null;
 }
 try {
 return BloodType.valueOf(tag.getString(TAG_BLOOD_TYPE).toUpperCase());
 } catch (IllegalArgumentException e) {
 return null;
 }
 }

 /**
 * Gets the source UUID from the stack.
 */
 @Nullable
 public static UUID getSourceUuid(ItemStack stack) {
 CompoundTag tag = stack.getOrDefault(net.minecraft.core.component.DataComponents.CUSTOM_DATA, net.minecraft.world.item.component.CustomData.EMPTY).copyTag();
 if (tag.hasUUID(TAG_SOURCE_UUID)) {
 return tag.getUUID(TAG_SOURCE_UUID);
 }
 return null;
 }

 /**
 * Gets the source name from the stack.
 */
 @Nullable
 public static String getSourceName(ItemStack stack) {
 CompoundTag tag = stack.getOrDefault(net.minecraft.core.component.DataComponents.CUSTOM_DATA, net.minecraft.world.item.component.CustomData.EMPTY).copyTag();
 if (tag.contains(TAG_SOURCE_NAME)) {
 return tag.getString(TAG_SOURCE_NAME);
 }
 return null;
 }

 /**
 * Checks if the blood source has been discovered.
 */
 public static boolean isDiscovered(ItemStack stack) {
 CompoundTag tag = stack.getOrDefault(net.minecraft.core.component.DataComponents.CUSTOM_DATA, net.minecraft.world.item.component.CustomData.EMPTY).copyTag();
 return tag.getBoolean(TAG_DISCOVERED);
 }

 /**
 * Marks the blood source as discovered.
 */
 public static void markDiscovered(ItemStack stack) {
 CompoundTag tag = stack.getOrDefault(net.minecraft.core.component.DataComponents.CUSTOM_DATA, net.minecraft.world.item.component.CustomData.EMPTY).copyTag();
 tag.putBoolean(TAG_DISCOVERED, true);
 stack.set(net.minecraft.core.component.DataComponents.CUSTOM_DATA, net.minecraft.world.item.component.CustomData.of(tag));
 }
}
package com.bobrovich.chemcreate;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.List;

public class ChemItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems("chemcreate");

    // 1. Сырьё и реагенты (база 8 класса)
    public static final DeferredItem<Item> SULFUR = ITEMS.register("sulfur",
            () -> new FormulaItem(new Item.Properties(), "S", "item.chemcreate.sulfur.desc"));

    public static final DeferredItem<Item> SODIUM_CHLORIDE = ITEMS.register("sodium_chloride",
            () -> new FormulaItem(new Item.Properties(), "NaCl", "item.chemcreate.sodium_chloride.desc"));

    public static final DeferredItem<Item> COPPER_SULFATE = ITEMS.register("copper_sulfate",
            () -> new FormulaItem(new Item.Properties(), "CuSO₄·5H₂O", "item.chemcreate.copper_sulfate.desc"));

    public static final DeferredItem<Item> CALCIUM_HYDROXIDE = ITEMS.register("calcium_hydroxide",
            () -> new NeutralizerItem(new Item.Properties(), "Ca(OH)₂", "item.chemcreate.calcium_hydroxide.desc"));

    public static final DeferredItem<Item> ACTIVATED_CHARCOAL = ITEMS.register("activated_charcoal",
            () -> new NeutralizerItem(new Item.Properties(), "C (акт.)", "item.chemcreate.activated_charcoal.desc"));

    // 2. Едкая / хардкорная ветка
    public static final DeferredItem<Item> SULFURIC_ACID = ITEMS.register("sulfuric_acid",
            () -> new CorrosiveItem(new Item.Properties().stacksTo(16), "H₂SO₄", "item.chemcreate.sulfuric_acid.desc"));

    public static final DeferredItem<Item> HYDROCHLORIC_ACID = ITEMS.register("hydrochloric_acid",
            () -> new CorrosiveItem(new Item.Properties().stacksTo(16), "HCl", "item.chemcreate.hydrochloric_acid.desc"));

    public static final DeferredItem<Item> SODIUM_HYDROXIDE = ITEMS.register("sodium_hydroxide",
            () -> new CorrosiveItem(new Item.Properties().stacksTo(16), "NaOH", "item.chemcreate.sodium_hydroxide.desc"));

    // 3. Хим-аналитика и защита
    public static final DeferredItem<Item> LITMUS_PAPER = ITEMS.register("litmus_paper",
            () -> new LitmusItem(new Item.Properties().stacksTo(64), "pH", "item.chemcreate.litmus_paper.desc"));

    public static final DeferredItem<Item> GLASS_FLASK = ITEMS.register("glass_flask",
            () -> new FormulaItem(new Item.Properties().stacksTo(16), "SiO₂", "item.chemcreate.glass_flask.desc"));

    public static final DeferredItem<Item> GAS_MASK = ITEMS.register("gas_mask",
            () -> new GasMaskItem(new Item.Properties().stacksTo(1).durability(240), "СИЗ", "item.chemcreate.gas_mask.desc"));

    public static void register(IEventBus eventBus) {
        ITEMS.register(eventBus);
    }

    // Базовый класс с формулой и описанием в тултипе
    public static class FormulaItem extends Item {
        protected final String formula;
        protected final String descKey;

        public FormulaItem(Properties props, String formula, String descKey) {
            super(props);
            this.formula = formula;
            this.descKey = descKey;
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
            tooltip.add(Component.literal("Формула: " + formula).withStyle(ChatFormatting.AQUA));
            tooltip.add(Component.translatable(descKey).withStyle(ChatFormatting.GRAY));
        }
    }

    // Кислоты и щёлочь: при ПКМ обжигают, если нет противогаза/защиты
    public static class CorrosiveItem extends FormulaItem {
        public CorrosiveItem(Properties props, String formula, String descKey) {
            super(props, formula, descKey);
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (!level.isClientSide) {
                boolean protectedByMask = player.getItemBySlot(EquipmentSlot.HEAD).is(GAS_MASK.get());
                if (!protectedByMask) {
                    player.hurt(level.damageSources().magic(), 2.0F);
                    player.addEffect(new MobEffectInstance(MobEffects.POISON, 60, 0));
                    player.displayClientMessage(Component.literal("Ожог парами! Наденьте противогаз.").withStyle(ChatFormatting.RED), true);
                } else {
                    player.displayClientMessage(Component.literal("Защита сработала: пары не причинили вреда.").withStyle(ChatFormatting.GREEN), true);
                }
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
    }

    // Гашёная известь и активированный уголь: снимают отравление/тошноту при ПКМ
    public static class NeutralizerItem extends FormulaItem {
        public NeutralizerItem(Properties props, String formula, String descKey) {
            super(props, formula, descKey);
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (!level.isClientSide) {
                player.removeEffect(MobEffects.POISON);
                player.removeEffect(MobEffects.CONFUSION);
                player.displayClientMessage(Component.literal("Реакция нейтрализации: токсины удалены.").withStyle(ChatFormatting.GREEN), true);
                if (!player.getAbilities().instabuild) stack.shrink(1);
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
    }

    // Лакмусовая бумажка: проверяет pH предмета в другой руке (оффхенде)
    public static class LitmusItem extends FormulaItem {
        public LitmusItem(Properties props, String formula, String descKey) {
            super(props, formula, descKey);
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack offhand = player.getItemInHand(hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
            if (!level.isClientSide) {
                if (offhand.is(SULFURIC_ACID.get()) || offhand.is(HYDROCHLORIC_ACID.get())) {
                    player.displayClientMessage(Component.literal("Индикатор КРАСНЫЙ — кислая среда (pH < 7)").withStyle(ChatFormatting.RED), true);
                } else if (offhand.is(SODIUM_HYDROXIDE.get()) || offhand.is(CALCIUM_HYDROXIDE.get())) {
                    player.displayClientMessage(Component.literal("Индикатор СИНИЙ — щелочная среда (pH > 7)").withStyle(ChatFormatting.BLUE), true);
                } else {
                    player.displayClientMessage(Component.literal("Индикатор не изменился — нейтрально (pH ≈ 7)").withStyle(ChatFormatting.YELLOW), true);
                }
            }
            return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
        }
    }

    // Противогаз: можно надеть в слот шлема через ПКМ
    public static class GasMaskItem extends FormulaItem {
        public GasMaskItem(Properties props, String formula, String descKey) {
            super(props, formula, descKey);
        }

        @Override
        public EquipmentSlot getEquipmentSlot(ItemStack stack) {
            return EquipmentSlot.HEAD;
        }
    }
}

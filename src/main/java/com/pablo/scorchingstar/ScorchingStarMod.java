package com.pablo.scorchingstar;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(ScorchingStarMod.MOD_ID)
public class ScorchingStarMod {
    public static final String MOD_ID = "scorchingstar";
    private static final int DURATION_TICKS = 200;
    private static final String ACTIVE_TICKS = "ScorchingStarActiveTicks";
    private static final String ARMED = "ScorchingStarArmed";

    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, MOD_ID);

    public static final RegistryObject<Item> SCORCHING_STAR = ITEMS.register(
            "scorching_star",
            () -> new Item(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC))
    );

    public ScorchingStarMod() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ITEMS.register(modBus);
        modBus.addListener(this::addCreative);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(this);
    }

    private void addCreative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.INGREDIENTS
                || event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(SCORCHING_STAR);
        }
    }

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.level().isClientSide) return;

        Player player = event.player;
        var data = player.getPersistentData();
        boolean holdingOffhand = player.getOffhandItem().is(SCORCHING_STAR.get());
        float threshold = player.getMaxHealth() * 0.15F;

        if (player.getHealth() > threshold) {
            data.putBoolean(ARMED, true);
        }

        int remaining = data.getInt(ACTIVE_TICKS);

        if (remaining <= 0 && holdingOffhand && data.getBoolean(ARMED)
                && player.getHealth() <= threshold && player.getHealth() > 0) {
            remaining = DURATION_TICKS;
            data.putInt(ACTIVE_TICKS, remaining);
            data.putBoolean(ARMED, false);
            player.level().playSound(null, player.blockPosition(),
                    SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 0.85F, 0.75F);
        }

        if (remaining <= 0) return;

        remaining--;
        data.putInt(ACTIVE_TICKS, remaining);

        if (!holdingOffhand) {
            // The star must remain in the offhand for the effect to continue.
            data.putInt(ACTIVE_TICKS, 0);
            return;
        }

        if (player.level() instanceof ServerLevel serverLevel) {
            double elapsed = DURATION_TICKS - remaining;
            double angle = elapsed * 0.22D;
            double radius = 1.15D;
            double x = player.getX() + Math.cos(angle) * radius;
            double z = player.getZ() + Math.sin(angle) * radius;
            double y = player.getY() + 1.15D;

            // Bright orbiting spark plus a trail of flame particles behind it.
            serverLevel.sendParticles(ParticleTypes.FLAME, x, y, z, 5, 0.08, 0.08, 0.08, 0.01);
            double trailAngle = angle - 0.55D;
            for (int i = 0; i < 3; i++) {
                double trailRadius = radius - (i * 0.10D);
                double tx = player.getX() + Math.cos(trailAngle - i * 0.10D) * trailRadius;
                double tz = player.getZ() + Math.sin(trailAngle - i * 0.10D) * trailRadius;
                serverLevel.sendParticles(ParticleTypes.FLAME, tx, y - i * 0.04D, tz,
                        2, 0.04, 0.04, 0.04, 0.005);
            }

            // A small ring of flame particles, approximately one block from the player.
            for (int i = 0; i < 8; i++) {
                double ringAngle = (Math.PI * 2.0D * i / 8.0D) + elapsed * 0.035D;
                double fx = player.getX() + Math.cos(ringAngle) * 0.95D;
                double fz = player.getZ() + Math.sin(ringAngle) * 0.95D;
                serverLevel.sendParticles(ParticleTypes.FLAME, fx, player.getY() + 0.12D, fz,
                        1, 0.03, 0.04, 0.03, 0.005);
                serverLevel.sendParticles(ParticleTypes.SMOKE, fx, player.getY() + 0.18D, fz,
                        1, 0.02, 0.02, 0.02, 0.002);
            }
        }

        // Strength rises by one level every two seconds, up to Strength V.
        int elapsedTicks = DURATION_TICKS - remaining;
        int amplifier = Math.min(4, elapsedTicks / 40);
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 5, amplifier, false, false, true));
    }

    @SubscribeEvent
    public void onLivingHurt(LivingHurtEvent event) {
        DamageSource source = event.getSource();
        if (!(source.getEntity() instanceof Player player)) return;
        if (!player.getMainHandItem().is(Items.BLAZE_ROD)) return;

        int remaining = player.getPersistentData().getInt(ACTIVE_TICKS);
        if (remaining <= 0 || !player.getOffhandItem().is(SCORCHING_STAR.get())) return;

        int elapsedSeconds = (DURATION_TICKS - remaining) / 20;
        int fireProtectionPieces = 0;
        for (var armorPiece : player.getArmorSlots()) {
            int level = EnchantmentHelper.getItemEnchantmentLevel(Enchantments.FIRE_PROTECTION, armorPiece);
            if (level > 0) fireProtectionPieces++;
        }

        int fireResistanceLevels = 0;
        MobEffectInstance fireResistance = player.getEffect(MobEffects.FIRE_RESISTANCE);
        if (fireResistance != null) {
            fireResistanceLevels = fireResistance.getAmplifier() + 1;
        }

        float bonus = elapsedSeconds + fireProtectionPieces + (2.0F * fireResistanceLevels);
        if (bonus > 0) {
            event.setAmount(event.getAmount() + bonus);
        }
    }
}

package com.crownmod;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.DamageResistantComponent;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.damage.DamageType;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.item.ItemStack;
import net.minecraft.item.equipment.ArmorMaterials;
import net.minecraft.item.equipment.EquipmentType;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.Unit;

public class CrownMod implements ModInitializer {
    public static final String MOD_ID = "crownmod";

    public static Item CROWN;

    @Override
    public void onInitialize() {
        RegistryKey<Item> key = RegistryKey.of(RegistryKeys.ITEM, Identifier.of(MOD_ID, "crown"));

        // Damage types the crown item entity is immune to (fire, lava, explosions, lightning, cactus).
        // Defined in data/crownmod/tags/damage_type/crown_immune.json
        TagKey<DamageType> immune = TagKey.of(RegistryKeys.DAMAGE_TYPE, Identifier.of(MOD_ID, "crown_immune"));

        CROWN = Registry.register(Registries.ITEM, key,
                new Item(new Item.Settings()
                        .registryKey(key)
                        // netherite material = same armor, toughness and knockback resistance as a netherite helmet
                        .armor(ArmorMaterials.NETHERITE, EquipmentType.HELMET)
                        // never loses durability
                        .component(DataComponentTypes.UNBREAKABLE, Unit.INSTANCE)
                        // the dropped item can't be burnt, blown up, etc.
                        .component(DataComponentTypes.DAMAGE_RESISTANT, new DamageResistantComponent(immune))));

        ItemGroupEvents.modifyEntriesEvent(ItemGroups.COMBAT).register(entries -> entries.add(CROWN));

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            int tick = server.getTicks();
            for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {

                // Speed II for as long as the crown is on the head
                if (player.getEquippedStack(EquipmentSlot.HEAD).isOf(CROWN)) {
                    StatusEffectInstance current = player.getStatusEffect(StatusEffects.SPEED);
                    if (current == null || current.getAmplifier() < 1 || current.getDuration() <= 10) {
                        player.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 40, 1, true, false, true));
                    }
                }

                // Every second: make sure any crown in the inventory has Protection IV
                // (covers /give, creative menu, loot, etc. - crafting already gives it)
                if (tick % 20 == 0) {
                    RegistryEntry<Enchantment> protection = player.getRegistryManager()
                            .getOrThrow(RegistryKeys.ENCHANTMENT)
                            .getOrThrow(Enchantments.PROTECTION);
                    for (int i = 0; i < player.getInventory().size(); i++) {
                        ItemStack stack = player.getInventory().getStack(i);
                        if (stack.isOf(CROWN) && stack.getEnchantments().isEmpty()) {
                            stack.addEnchantment(protection, 4);
                        }
                    }
                }
            }
        });
    }
}

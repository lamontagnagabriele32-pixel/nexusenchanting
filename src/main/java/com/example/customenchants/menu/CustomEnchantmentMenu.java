package com.example.customenchants.menu;

import com.example.customenchants.enchantment.ModEnchantmentPool;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.EnchantmentMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.level.block.Block;

import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

/** Server menu using the vanilla enchanting transaction with a table-specific selection pool. */
public final class CustomEnchantmentMenu extends EnchantmentMenu {
    // Shields and other supported equipment with zero enchantability use the book's value (1).
    // The candidate stream is still filtered against the original stack.
    private final ItemStack minimumEnchantability = new ItemStack(Items.BOOK);
    private final ContainerLevelAccess access;
    private final Block table;
    private final List<ResourceKey<Enchantment>> pool;

    public CustomEnchantmentMenu(int containerId, Inventory inventory, ContainerLevelAccess access,
                                 Block table, int poolIndex) {
        super(containerId, inventory, access);
        this.access = access;
        this.table = table;
        this.pool = ModEnchantmentPool.forIndex(poolIndex);
    }

    @Override
    public MenuType<?> getType() {
        return ModMenus.RESTRICTED_ENCHANTING_MENU.get();
    }

    public ItemStack enchantabilityInput(ItemStack stack) {
        return stack.getEnchantmentValue() > 0 ? stack : minimumEnchantability;
    }

    public List<EnchantmentInstance> selectThemedEnchantments(RegistryAccess registries, ItemStack stack,
                                                              int cost, RandomSource random) {
        Registry<Enchantment> registry = registries.registryOrThrow(Registries.ENCHANTMENT);
        Set<Holder<Enchantment>> existing = EnchantmentHelper.getEnchantmentsForCrafting(stack).keySet();
        Stream<Holder<Enchantment>> candidates = pool.stream()
                .<Holder<Enchantment>>flatMap(key -> registry.getHolder(key).stream())
                .filter(holder -> EnchantmentHelper.isEnchantmentCompatible(existing, holder));
        ItemStack input = enchantabilityInput(stack);
        if (input != stack) {
            candidates = candidates.filter(stack::isPrimaryItemFor);
        }

        List<EnchantmentInstance> selected = EnchantmentHelper.selectEnchantment(random, input, cost, candidates);
        if (stack.is(Items.BOOK) && selected.size() > 1) {
            selected.remove(random.nextInt(selected.size()));
        }
        return selected;
    }

    @Override
    public void broadcastChanges() {
        // Vanilla can leave an XP cost on a row with no candidate. Disable those rows.
        for (int row = 0; row < costs.length; row++) {
            if (enchantClue[row] < 0) {
                costs[row] = 0;
            }
        }
        super.broadcastChanges();
    }

    @Override
    public boolean stillValid(Player player) {
        return access.evaluate((level, pos) -> level == player.level() && level.hasChunkAt(pos)
                && level.getBlockState(pos).is(table) && player.canInteractWithBlock(pos, 4.0), false);
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        return stillValid(player) && id >= 0 && id < costs.length && enchantClue[id] >= 0
                && super.clickMenuButton(player, id);
    }
}

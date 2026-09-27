package com.example.customenchants.menu;

import com.example.customenchants.block.ModBlocks;
import com.example.customenchants.enchantment.ModEnchantmentPool;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.HolderSet;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;

import java.util.ArrayList;
import java.util.List;

/**
 * Re-implements the vanilla enchanting-table LOOP (lapis + bookshelves + XP levels, 3 rolled
 * options, click a row to enchant the item sitting in the slot) instead of using vanilla's own
 * {@link net.minecraft.world.inventory.EnchantmentMenu}, because vanilla's menu always draws its
 * candidates from the single global "in enchanting table" pool. Here the candidate pool is our own
 * fixed list per table ({@link ModEnchantmentPool#forIndex(int)}) instead - one physical table
 * per pool, chosen when the block opens the menu.
 *
 * NOTE: the cost formula is a simplified approximation of vanilla's own formula (it does not read
 * the item's "enchantability" value). Bookshelf counting is a simplified 5x5 scan. See RIEPILOGO.md.
 */
public class RestrictedEnchantingMenu extends AbstractContainerMenu {

    public static final int ITEM_SLOT = 0;
    public static final int LAPIS_SLOT = 1;

    private final Container enchantSlots = new SimpleContainer(2) {
        @Override
        public void setChanged() {
            super.setChanged();
            RestrictedEnchantingMenu.this.slotsChanged(this);
        }
    };

    private final ContainerLevelAccess access;
    private final int poolIndex;
    private final net.minecraft.util.RandomSource random = net.minecraft.util.RandomSource.create();

    public final int[] costs = new int[3];
    /** Index into ModEnchantmentPool.forIndex(poolIndex) for the rolled candidate, or -1 if none. */
    public final int[] rolledIndex = new int[3];
    public final int[] rolledLevel = new int[3];

    public RestrictedEnchantingMenu(int containerId, Inventory playerInventory, ContainerLevelAccess access, int poolIndex) {
        super(ModMenus.CUSTOM_ENCHANTING_MENU.get(), containerId);
        this.access = access;
        this.poolIndex = poolIndex;
        java.util.Arrays.fill(rolledIndex, -1);

        this.addSlot(new Slot(enchantSlots, ITEM_SLOT, 14, 46) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return true;
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }
        });
        this.addSlot(new Slot(enchantSlots, LAPIS_SLOT, 34, 46) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.is(Items.LAPIS_LAZULI);
            }
        });

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(playerInventory, col, 8 + col * 18, 142));
        }

        for (int i = 0; i < 3; i++) {
            int idx = i;
            this.addDataSlot(new DataSlot() {
                @Override
                public int get() { return costs[idx]; }
                @Override
                public void set(int value) { costs[idx] = value; }
            });
        }
        for (int i = 0; i < 3; i++) {
            int idx = i;
            this.addDataSlot(new DataSlot() {
                @Override
                public int get() { return rolledIndex[idx]; }
                @Override
                public void set(int value) { rolledIndex[idx] = value; }
            });
        }
        for (int i = 0; i < 3; i++) {
            int idx = i;
            this.addDataSlot(new DataSlot() {
                @Override
                public int get() { return rolledLevel[idx]; }
                @Override
                public void set(int value) { rolledLevel[idx] = value; }
            });
        }
    }

    /** Client-side construction from the network payload (poolIndex read from the buffer). */
    public RestrictedEnchantingMenu(int containerId, Inventory playerInventory, int poolIndex) {
        this(containerId, playerInventory, ContainerLevelAccess.NULL, poolIndex);
    }

    public ItemStack getItemToEnchant() {
        return enchantSlots.getItem(ITEM_SLOT);
    }

    public int getPoolIndex() {
        return poolIndex;
    }

    public List<ResourceKey<Enchantment>> getPool() {
        return ModEnchantmentPool.forIndex(poolIndex);
    }

    @Override
    public void slotsChanged(Container container) {
        super.slotsChanged(container);
        if (container != enchantSlots) return;
        ItemStack stack = enchantSlots.getItem(ITEM_SLOT);
        if (stack.isEmpty()) {
            for (int i = 0; i < 3; i++) { costs[i] = 0; rolledIndex[i] = -1; rolledLevel[i] = 0; }
            broadcastChanges();
            return;
        }
        access.execute((level, pos) -> {
            int bookshelfPower = countBookshelves(level, pos);
            List<ResourceKey<Enchantment>> pool = ModEnchantmentPool.forIndex(poolIndex);
            HolderLookup.RegistryLookup<Enchantment> lookup = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);

            for (int i = 0; i < 3; i++) {
                int base = 1 + random.nextInt(8) + bookshelfPower + i * 3;
                costs[i] = Mth.clamp(base, i + 1, 30 + i * 15);

                List<Integer> candidates = new ArrayList<>();
                for (int p = 0; p < pool.size(); p++) {
                    Holder<Enchantment> holder = lookup.getOrThrow(pool.get(p));
                    if (isSupported(holder.value().getSupportedItems(), stack.getItem())) {
                        candidates.add(p);
                    }
                }
                if (candidates.isEmpty()) {
                    rolledIndex[i] = -1;
                    rolledLevel[i] = 0;
                } else {
                    int chosen = candidates.get(random.nextInt(candidates.size()));
                    Holder<Enchantment> holder = lookup.getOrThrow(pool.get(chosen));
                    int maxLevel = holder.value().getMaxLevel();
                    int lvl = Mth.clamp(1 + costs[i] / 10, 1, maxLevel);
                    rolledIndex[i] = chosen;
                    rolledLevel[i] = lvl;
                }
            }
            broadcastChanges();
        });
    }

    /**
     * Manual membership check instead of relying on a single ItemStack#is(HolderSet) overload -
     * HolderSet<Item> is Iterable<Holder<Item>>, so this works regardless of which is()/test()
     * overloads exist on the exact NeoForge/Minecraft version being compiled against.
     */
    private static boolean isSupported(HolderSet<Item> supportedItems, Item item) {
        for (Holder<Item> holder : supportedItems) {
            if (holder.value() == item) return true;
        }
        return false;
    }

    private int countBookshelves(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos tablePos) {
        int count = 0;
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (Math.abs(dx) < 2 && Math.abs(dz) < 2) continue;
                for (int dy = 0; dy <= 1; dy++) {
                    if (level.getBlockState(tablePos.offset(dx, dy, dz)).is(net.minecraft.world.level.block.Blocks.BOOKSHELF)) {
                        count++;
                    }
                }
            }
        }
        return Math.min(15, count);
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id < 0 || id > 2) return false;
        ItemStack stack = enchantSlots.getItem(ITEM_SLOT);
        ItemStack lapis = enchantSlots.getItem(LAPIS_SLOT);
        int rolled = rolledIndex[id];
        if (stack.isEmpty() || rolled < 0) return false;

        int lapisNeeded = id + 1;
        int xpNeeded = costs[id];
        if (lapis.getCount() < lapisNeeded) return false;
        if (player.experienceLevel < xpNeeded && !player.getAbilities().instabuild) return false;

        HolderLookup.RegistryLookup<Enchantment> lookup =
                player.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        ResourceKey<Enchantment> key = ModEnchantmentPool.forIndex(poolIndex).get(rolled);
        Holder<Enchantment> holder = lookup.getOrThrow(key);
        int level = rolledLevel[id];

        ItemEnchantments current = stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
        ItemEnchantments.Mutable mutable = new ItemEnchantments.Mutable(current);
        mutable.set(holder, level);
        stack.set(DataComponents.ENCHANTMENTS, mutable.toImmutable());

        if (!player.getAbilities().instabuild) {
            player.giveExperienceLevels(-xpNeeded);
            lapis.shrink(lapisNeeded);
        }

        access.execute((level1, pos) -> {
            if (level1 instanceof net.minecraft.server.level.ServerLevel serverLevel) {
                serverLevel.sendParticles(net.minecraft.core.particles.ParticleTypes.ENCHANT,
                        pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 30, 0.4, 0.4, 0.4, 0.2);
            }
        });

        enchantSlots.setChanged();
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (slot == null || !slot.hasItem()) return ItemStack.EMPTY;
        ItemStack original = slot.getItem();
        ItemStack copy = original.copy();
        int inventoryStart = 2;
        int inventoryEnd = inventoryStart + 36;
        if (index < inventoryStart) {
            if (!this.moveItemStackTo(original, inventoryStart, inventoryEnd, true)) {
                return ItemStack.EMPTY;
            }
        } else {
            if (original.is(Items.LAPIS_LAZULI)) {
                if (!this.moveItemStackTo(original, LAPIS_SLOT, LAPIS_SLOT + 1, false)) {
                    return ItemStack.EMPTY;
                }
            } else if (!this.moveItemStackTo(original, ITEM_SLOT, ITEM_SLOT + 1, false)) {
                return ItemStack.EMPTY;
            }
        }
        if (original.isEmpty()) slot.set(ItemStack.EMPTY); else slot.setChanged();
        return copy;
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(access, player, ModBlocks.OCEAN_ENCHANTING_TABLE.get())
                || stillValid(access, player, ModBlocks.NETHER_ENCHANTING_TABLE.get())
                || stillValid(access, player, ModBlocks.VOID_ENCHANTING_TABLE.get())
                || stillValid(access, player, ModBlocks.SKULK_ENCHANTING_TABLE.get())
                || stillValid(access, player, ModBlocks.NEXUS_ENCHANTING_TABLE.get());
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        access.execute((level, pos) -> this.clearContainer(player, enchantSlots));
    }
}

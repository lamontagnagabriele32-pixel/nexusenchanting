package com.example.customenchants.test;

import com.example.customenchants.CustomEnchantsMod;
import com.example.customenchants.block.CustomEnchantingTableBlock;
import com.example.customenchants.block.ModBlocks;
import com.example.customenchants.enchantment.ModEnchantmentPool;
import com.example.customenchants.enchantment.ModEnchantments;
import com.example.customenchants.menu.CustomEnchantmentMenu;
import com.example.customenchants.menu.ModMenus;
import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.game.ClientboundContainerSetDataPacket;
import net.minecraft.network.protocol.game.ClientboundOpenScreenPacket;
import net.minecraft.network.protocol.game.ServerboundContainerButtonClickPacket;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EnchantingTableBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.network.connection.ConnectionType;
import net.neoforged.neoforge.network.registration.ChannelAttributes;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@GameTestHolder(CustomEnchantsMod.MODID)
@PrefixGameTestTemplate(false)
public final class EnchantingTableGameTests {
    private static final BlockPos TABLE_POS = new BlockPos(3, 1, 3);

    private EnchantingTableGameTests() {}

    @GameTest(template = "enchanting_test")
    public static void themedTables(GameTestHelper test) {
        List<CustomEnchantingTableBlock> tables = List.of(ModBlocks.OCEAN_ENCHANTING_TABLE.get(),
                ModBlocks.NETHER_ENCHANTING_TABLE.get(), ModBlocks.VOID_ENCHANTING_TABLE.get(),
                ModBlocks.SKULK_ENCHANTING_TABLE.get(), ModBlocks.NEXUS_ENCHANTING_TABLE.get());
        ServerPlayer player = nearbyPlayer(test);
        var level = test.getLevel();
        BlockPos pos = test.absolutePos(TABLE_POS);
        Registry<Enchantment> registry = level.registryAccess().registryOrThrow(Registries.ENCHANTMENT);

        for (int theme = 0; theme < tables.size(); theme++) {
            CustomEnchantingTableBlock table = tables.get(theme);
            test.setBlock(TABLE_POS.below(), Blocks.STONE);
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(table));
            var hit = new BlockHitResult(Vec3.atCenterOf(pos.below()), Direction.UP, pos.below(), false);
            test.assertTrue(player.getMainHandItem().useOn(
                    new BlockPlaceContext(player, InteractionHand.MAIN_HAND, player.getMainHandItem(), hit))
                    .consumesAction(), "Block item could not place its table");
            test.assertBlockPresent(table, TABLE_POS);
            var state = level.getBlockState(pos);
            test.assertValueEqual(state.getCollisionShape(level, pos).max(Direction.Axis.Y), 0.75, "collision height");
            BlockEntity entity = Objects.requireNonNull(level.getBlockEntity(pos));
            var saved = entity.saveWithFullMetadata(level.registryAccess());
            BlockEntity restored = BlockEntity.loadStatic(pos, state, saved, level.registryAccess());
            test.assertTrue(restored != null && restored.getType() == entity.getType(), "Table block entity failed NBT round trip");

            var pool = ModEnchantmentPool.forIndex(theme);
            pool.forEach(key -> {
                var enchantment = registry.getHolderOrThrow(key).value();
                test.assertTrue(enchantment.getMaxLevel() >= 1 && enchantment.getSupportedItems().size() > 0,
                        "Invalid enchantment definition: " + key.location());
            });
            addBookshelves(test);
            var menu = openMenu(test, player);
            ItemStack book = new ItemStack(Items.BOOK);
            book.set(DataComponents.CUSTOM_NAME, Component.literal("Test book"));
            menu.getSlot(0).set(book);
            test.assertValueEqual(menu.costs[2], 30, "15-shelf offer price");
            var clue = registry.asHolderIdMap().byId(menu.enchantClue[2]);
            test.assertTrue(clue != null && clue.unwrapKey().filter(pool::contains).isPresent(), "Wrong theme in offer");
            int clueLevel = menu.levelClue[2];
            var connection = (TestConnection) player.connection;
            test.assertTrue(connection.packets.stream().anyMatch(packet -> packet instanceof ClientboundContainerSetDataPacket data
                            && data.getContainerId() == menu.containerId && data.getId() == 6 && data.getValue() == menu.enchantClue[2]),
                    "The server did not send the third row's enchantment clue");

            player.experienceLevel = 30;
            test.assertFalse(menu.clickMenuButton(player, 2), "An offer accepted without lapis");
            menu.getSlot(1).set(new ItemStack(Items.LAPIS_LAZULI, 5));
            test.assertValueEqual(menu.enchantClue[2], registry.asHolderIdMap().getId(clue), "lapis rerolled the clue");
            player.experienceLevel = 29;
            test.assertFalse(menu.clickMenuButton(player, 2), "An offer accepted below its XP requirement");
            player.experienceLevel = 30;
            player.connection.handleContainerButtonClick(new ServerboundContainerButtonClickPacket(menu.containerId, 2));

            ItemStack result = menu.getSlot(0).getItem();
            test.assertTrue(result.is(Items.ENCHANTED_BOOK), "Book did not become an enchanted book");
            test.assertValueEqual(result.get(DataComponents.CUSTOM_NAME), book.get(DataComponents.CUSTOM_NAME), "book name");
            var applied = EnchantmentHelper.getEnchantmentsForCrafting(result);
            test.assertValueEqual(applied.getLevel(clue), clueLevel, "clue and applied enchantment level");
            for (var holder : applied.keySet()) {
                test.assertTrue(holder.unwrapKey().filter(pool::contains).isPresent(), "An enchantment came from another theme");
            }
            test.assertValueEqual(player.experienceLevel, 27, "XP after enchanting");
            test.assertValueEqual(menu.getGoldCount(), 2, "lapis after enchanting");

            var drops = Block.getDrops(state, level, pos, entity, player, new ItemStack(Items.DIAMOND_PICKAXE));
            test.assertTrue(drops.size() == 1 && drops.getFirst().is(table.asItem())
                    && drops.getFirst().getCount() == 1, "Incorrect table drops");
            ServerLevel nether = Objects.requireNonNull(level.getServer().getLevel(Level.NETHER));
            player.setServerLevel(nether);
            test.assertFalse(menu.stillValid(player), "Menu survived a dimension change");
            player.setServerLevel(level);
            test.destroyBlock(TABLE_POS);
            test.assertFalse(menu.stillValid(player), "Menu survived removal of its table");
            player.closeContainer();
            test.assertTrue(menu.getSlot(0).getItem().isEmpty() && menu.getSlot(1).getItem().isEmpty(), "Closing left items in the menu");
            test.assertValueEqual(player.getInventory().countItem(Items.ENCHANTED_BOOK), 1, "books returned on close");
            test.assertValueEqual(player.getInventory().countItem(Items.LAPIS_LAZULI), 2, "lapis returned on close");
            player.getInventory().clearContent();
        }
        test.succeed();
    }

    @GameTest(template = "enchanting_test", batch = "equipment")
    public static void equipmentAndConflicts(GameTestHelper test) {
        ServerPlayer player = nearbyPlayer(test);
        ServerPlayer other = nearbyPlayer(test);
        ServerLevel level = test.getLevel();
        var registry = level.registryAccess().registryOrThrow(Registries.ENCHANTMENT);
        addBookshelves(test);
        test.setBlock(TABLE_POS, ModBlocks.OCEAN_ENCHANTING_TABLE.get());

        var ocean = openMenu(test, player);
        var second = openMenu(test, other);
        ocean.getSlot(0).set(new ItemStack(Items.DIRT));
        test.assertValueEqual(ocean.costs[2], 0, "unsupported item cost");
        ItemStack shield = new ItemStack(Items.SHIELD);
        shield.setDamageValue(10);
        ocean.getSlot(0).set(shield);
        ocean.getSlot(1).set(new ItemStack(Items.LAPIS_LAZULI, 3));
        test.assertTrue(second.getSlot(0).getItem().isEmpty() && second.getGoldCount() == 0, "Menus shared inventory");
        player.experienceLevel = 30;
        test.assertTrue(ocean.clickMenuButton(player, 2), "Ocean shield had no offer");
        test.assertTrue(EnchantmentHelper.getItemEnchantmentLevel(registry.getHolderOrThrow(ModEnchantments.BUBBLE_GUARD), shield) > 0,
                "Shield did not receive Bubble Guard");
        test.assertValueEqual(shield.getDamageValue(), 10, "shield damage");
        player.closeContainer();
        other.closeContainer();

        test.setBlock(TABLE_POS, ModBlocks.VOID_ENCHANTING_TABLE.get());
        var voidMenu = openMenu(test, player);
        ItemStack bow = new ItemStack(Items.BOW);
        Holder<Enchantment> infinity = registry.getHolderOrThrow(Enchantments.INFINITY);
        Holder<Enchantment> magnetize = registry.getHolderOrThrow(ModEnchantments.MAGNETIZE);
        bow.enchant(infinity, 1);
        voidMenu.getSlot(0).set(bow);
        voidMenu.getSlot(1).set(new ItemStack(Items.LAPIS_LAZULI, 3));
        player.experienceLevel = 30;
        test.assertTrue(voidMenu.clickMenuButton(player, 2), "A compatible Void bow offer was rejected");
        test.assertValueEqual(EnchantmentHelper.getItemEnchantmentLevel(infinity, bow), 1, "existing Infinity level");
        test.assertValueEqual(EnchantmentHelper.getItemEnchantmentLevel(magnetize, bow), 0, "conflicting Magnetize level");

        BlockPos pos = test.absolutePos(TABLE_POS);
        var anvil = new AnvilMenu(99, player.getInventory(), ContainerLevelAccess.create(level, pos));
        ItemStack magnetizeBook = new ItemStack(Items.ENCHANTED_BOOK);
        magnetizeBook.enchant(magnetize, 1);
        anvil.getSlot(0).set(new ItemStack(Items.BOW));
        anvil.getSlot(1).set(magnetizeBook);
        test.assertTrue(!anvil.getSlot(2).getItem().isEmpty(), "Anvil rejected eligible Magnetize book");
        ItemStack infinityBow = new ItemStack(Items.BOW);
        infinityBow.enchant(infinity, 1);
        anvil.getSlot(0).set(infinityBow);
        test.assertTrue(anvil.getSlot(2).getItem().isEmpty(), "Anvil accepted Magnetize with Infinity");
        test.succeed();
    }

    @GameTest(template = "enchanting_test", batch = "legacy")
    public static void registeredEnchantments(GameTestHelper test) {
        var player = nearbyPlayer(test);
        test.assertTrue(new EnchantmentTestRunner(test.getLevel(), player).runAllTests(),
                "The existing enchantment smoke tests reported failures");
        test.succeed();
    }

    @GameTest(template = "enchanting_test", batch = "nexus")
    public static void nexusOffersTimeBreakThree(GameTestHelper test) {
        ServerPlayer player = nearbyPlayer(test);
        var playerData = new CompoundTag();
        player.addAdditionalSaveData(playerData);
        // With 15 shelves this seed gives the third row an effective power of 42 for netherite.
        playerData.putInt("XpSeed", 308);
        player.readAdditionalSaveData(playerData);

        addBookshelves(test);
        test.setBlock(TABLE_POS, ModBlocks.NEXUS_ENCHANTING_TABLE.get());
        var menu = openMenu(test, player);
        var sword = new ItemStack(Items.NETHERITE_SWORD);
        menu.getSlot(0).set(sword);
        menu.getSlot(1).set(new ItemStack(Items.LAPIS_LAZULI, 3));
        player.experienceLevel = 30;

        var registry = test.getLevel().registryAccess().registryOrThrow(Registries.ENCHANTMENT);
        var timeBreak = registry.getHolderOrThrow(ModEnchantments.TIME_BREAK);
        test.assertValueEqual(menu.costs[2], 30, "Nexus offer price");
        test.assertValueEqual(menu.enchantClue[2], registry.asHolderIdMap().getId(timeBreak), "Nexus offer clue");
        test.assertValueEqual(menu.levelClue[2], 3, "Time Break offered level");
        player.connection.handleContainerButtonClick(new ServerboundContainerButtonClickPacket(menu.containerId, 2));
        test.assertValueEqual(EnchantmentHelper.getItemEnchantmentLevel(timeBreak, sword), 3, "Time Break applied level");
        test.assertValueEqual(player.experienceLevel, 27, "levels after enchanting");
        test.assertValueEqual(menu.getGoldCount(), 0, "lapis after enchanting");
        player.closeContainer();
        test.succeed();
    }

    private static ServerPlayer nearbyPlayer(GameTestHelper test) {
        ServerLevel level = test.getLevel();
        ServerPlayer player = new ServerPlayer(level.getServer(), level,
                new GameProfile(UUID.randomUUID(), "nexus-test"), ClientInformation.createDefault()) {
            @Override
            public void sendSystemMessage(Component message) {
                // This GameTest player has no client connection.
            }
        };
        new TestConnection(player);
        player.setPos(Vec3.atBottomCenterOf(test.absolutePos(TABLE_POS.north())));
        return player;
    }

    private static CustomEnchantmentMenu openMenu(GameTestHelper test, ServerPlayer player) {
        var connection = (TestConnection) player.connection;
        connection.packets.clear();
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        test.useBlock(TABLE_POS, player);
        test.assertTrue(player.containerMenu instanceof CustomEnchantmentMenu, "Right-click did not open the table menu");
        var menu = (CustomEnchantmentMenu) player.containerMenu;
        test.assertTrue(menu.stillValid(player), "New table menu is invalid");
        test.assertTrue(connection.packets.stream().anyMatch(packet -> packet instanceof ClientboundOpenScreenPacket open
                        && open.getContainerId() == menu.containerId && open.getType() == ModMenus.RESTRICTED_ENCHANTING_MENU.get()),
                "The server did not send the expected screen-open packet");
        return menu;
    }

    private static final class TestConnection extends ServerGamePacketListenerImpl {
        private final List<Packet<?>> packets = new ArrayList<>();

        private TestConnection(ServerPlayer player) {
            super(player.serverLevel().getServer(), embeddedConnection(), player,
                    CommonListenerCookie.createInitial(player.getGameProfile(), false));
        }

        private static Connection embeddedConnection() {
            Connection connection = new Connection(PacketFlow.SERVERBOUND);
            new EmbeddedChannel(connection);
            ChannelAttributes.setConnectionType(connection, ConnectionType.NEOFORGE);
            return connection;
        }

        @Override
        public void send(Packet<?> packet) {
            packets.add(packet);
        }
    }

    private static void addBookshelves(GameTestHelper test) {
        for (BlockPos offset : EnchantingTableBlock.BOOKSHELF_OFFSETS.subList(0, 15)) {
            test.setBlock(TABLE_POS.offset(offset), Blocks.BOOKSHELF);
        }
    }
}

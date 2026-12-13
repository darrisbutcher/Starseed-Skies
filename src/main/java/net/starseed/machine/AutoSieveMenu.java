package net.starseed.machine;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.starseed.ModContent;
import net.starseed.resource.MeshTier;

/** The Auto Sieve's slots: its input and mesh, nine for finds, and the player's inventory. */
public class AutoSieveMenu extends AbstractContainerMenu {
    private static final int SIZE = AutoSieveBlockEntity.SIZE;

    private final Container sieve;
    private final ContainerData data;

    /** The client's side, filled in by the server. */
    public AutoSieveMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(SIZE), new SimpleContainerData(AutoSieveBlockEntity.DATA));
    }

    AutoSieveMenu(int id, Inventory inventory, Container sieve, ContainerData data) {
        super(ModContent.AUTO_SIEVE_MENU, id);
        this.sieve = sieve;
        this.data = data;
        addSlot(new Slot(sieve, AutoSieveBlockEntity.INPUT, 32, 25) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return AutoSieveBlockEntity.work(stack) != AutoSieveBlock.Work.NONE;
            }
        });
        addSlot(new Slot(sieve, AutoSieveBlockEntity.MESH, 32, 49) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return MeshTier.of(stack) != null;
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }
        });
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 3; column++) {
                addSlot(new Slot(sieve, AutoSieveBlockEntity.FIRST_OUTPUT + row * 3 + column, 99 + column * 18, 19 + row * 18) {
                    @Override
                    public boolean mayPlace(ItemStack stack) {
                        return false;
                    }
                });
            }
        }
        addStandardInventorySlots(inventory, 8, 104);
        addDataSlots(data);
    }

    public int progress() {
        return data.get(0);
    }

    /** The ticks a block takes. */
    public int ticks() {
        return data.get(6);
    }

    public long stored() {
        return whole(1);
    }

    public long capacity() {
        return whole(3);
    }

    /** Nexus Energy a tick while it works. */
    public int cost() {
        return data.get(5) & 0xFFFF;
    }

    private long whole(int index) {
        return (data.get(index) & 0xFFFFL) | (data.get(index + 1) & 0xFFFFL) << 16;
    }

    /** Shift-clicking: out of the sieve into the inventory, blocks and a mesh into the sieve, otherwise to the other rows. */
    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem(), before = stack.copy();
        int bar = SIZE + 27;
        boolean moved;
        if (index < SIZE) {
            moved = moveItemStackTo(stack, SIZE, slots.size(), true);
        } else if (slots.get(AutoSieveBlockEntity.INPUT).mayPlace(stack)) {
            moved = moveItemStackTo(stack, AutoSieveBlockEntity.INPUT, AutoSieveBlockEntity.INPUT + 1, false);
        } else if (slots.get(AutoSieveBlockEntity.MESH).mayPlace(stack) && !slots.get(AutoSieveBlockEntity.MESH).hasItem()) {
            moved = moveItemStackTo(stack, AutoSieveBlockEntity.MESH, AutoSieveBlockEntity.MESH + 1, false);
        } else {
            moved = moveItemStackTo(stack, index < bar ? bar : SIZE, index < bar ? slots.size() : bar, false);
        }
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return before;
    }

    @Override
    public boolean stillValid(Player player) {
        return sieve.stillValid(player);
    }
}

package io.github.asdru22.fridium.systems.render.hud.window;

import io.github.asdru22.fridium.components.inventory.InventoryComponent;
import io.github.asdru22.fridium.content.progression.RaisePrice;
import io.github.asdru22.fridium.items.ItemInstance;
import io.github.asdru22.fridium.net.Protocol;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.stream.IntStream;

/**
 * Client side: which of the player's items, worn or in the bag, the blacksmith whose window is open can raise, and which
 * of them the player chose. The items are those of the {@link InventoryComponent}, the depth what the server said as the
 * window opened. Nothing changes hands here: {@link #raise} only asks. {@link RaiseWindow} shows it.
 */
public final class RaiseChoice {
    /**
     * What {@link #cell} is while nothing is chosen.
     */
    public static final int NONE = -1;

    /**
     * An item that can be raised.
     *
     * @param cell  where it is in the inventory
     * @param to    the level it gets
     * @param price coins that takes
     */
    public record Entry(int cell, ItemInstance item, int to, int price) {
        public boolean worn() {
            return InventoryComponent.isSlot(cell);
        }
    }

    private final InventoryComponent inventory;
    private final Consumer<Protocol.RaiseItem> send;
    private int blacksmith = Protocol.NpcVisit.NONE;
    private int depth;
    private int cell = NONE;
    /**
     * The chosen item as it was when last looked at.
     */
    private ItemInstance chosen;
    /**
     * Whether nothing else the player has looked like the chosen item then: only so can it be told where it went.
     */
    private boolean single;
    /**
     * Whether it was asked for and not answered yet: a double click must not ask twice.
     */
    private boolean asked;

    public RaiseChoice(InventoryComponent inventory, Consumer<Protocol.RaiseItem> send) {
        this.inventory = inventory;
        this.send = send;
    }

    /**
     * The server said what the blacksmith whose window opens next can do.
     */
    public void sync(Protocol.SmithState state) {
        depth = state.depth;
    }

    /**
     * The window of the NPC with network id {@code npc} opened, or closed: nothing is chosen in it.
     */
    public void visit(int npc) {
        blacksmith = npc;
        forget();
    }

    private void forget() {
        cell = NONE;
        chosen = null;
        asked = false;
    }

    /**
     * The depth items are raised to; 0 where none can be.
     */
    public int depth() {
        return depth;
    }

    /**
     * Every item below the depth, those worn first.
     */
    public List<Entry> entries() {
        var entries = new ArrayList<Entry>();
        IntStream.concat(IntStream.range(InventoryComponent.BAG, InventoryComponent.CELLS),
            IntStream.range(0, InventoryComponent.BAG)).forEach(i -> entry(i).ifPresent(entries::add));
        return entries;
    }

    private Optional<Entry> entry(int index) {
        return inventory.get(index).filter(item -> item.level() < depth)
            .map(item -> new Entry(index, item, depth, RaisePrice.of(item.level(), depth)));
    }

    /**
     * The server reported the inventory again. An item that moved stays chosen where it is now; one raised, sold or
     * dropped is not chosen any more, and nor is one that left its cell while the player has others just like it.
     */
    public void inventoryChanged() {
        if (cell == NONE) return;
        var alike = alike();
        if (alike.contains(cell)) {
            single = alike.size() == 1;
            return;
        }
        if (!single || alike.size() != 1) {
            forget();
            return;
        }
        cell = alike.getFirst();
        // What was asked for named the cell it left, so it came to nothing.
        asked = false;
    }

    /**
     * The cells of every item no different from the chosen one.
     */
    private List<Integer> alike() {
        return IntStream.range(0, InventoryComponent.CELLS)
            .filter(i -> inventory.get(i).filter(chosen::equals).isPresent()).boxed().toList();
    }

    /**
     * The server refused to raise it.
     */
    public void refused() {
        asked = false;
    }

    /**
     * The cell of the chosen item, or {@link #NONE}.
     */
    public int cell() {
        return cell;
    }

    /**
     * The chosen item, and what raising it takes.
     */
    public Optional<Entry> entry() {
        return entry(cell);
    }

    /**
     * Chooses the item in cell {@code index}, if it can be raised. Not while a request is on its way.
     */
    public void choose(int index) {
        var entry = entry(index);
        if (asked || entry.isEmpty()) return;
        cell = index;
        chosen = entry.get().item();
        single = alike().size() == 1;
    }

    /**
     * Whether an item is chosen that was not asked for yet.
     */
    public boolean canAsk() {
        return cell != NONE && !asked;
    }

    /**
     * Asks the server to raise the chosen item; whether it still can and the player can pay for it is for the server to
     * say.
     */
    public void raise() {
        if (!canAsk()) return;
        asked = true;
        var message = new Protocol.RaiseItem();
        message.npc = blacksmith;
        message.cell = cell;
        message.to = depth;
        message.item = chosen.toData();
        send.accept(message);
    }
}

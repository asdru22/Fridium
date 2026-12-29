package io.github.asdru22.fridium.systems.render.hud.window;

import io.github.asdru22.fridium.components.inventory.InventoryComponent;
import io.github.asdru22.fridium.content.items.ItemDef;
import io.github.asdru22.fridium.items.Enchant;
import io.github.asdru22.fridium.items.ItemInstance;
import io.github.asdru22.fridium.net.Protocol;

import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * Client side: which of the player's items, worn or in the bag, and which of its offers the player chose at the
 * enchanter whose window is open. The items and their offers are those of the {@link InventoryComponent}, as the server
 * last said. Nothing changes hands here: {@link #buy} only asks. The chosen item is told by its offers' ticket, so the
 * choice goes with it when it moves and never falls on what took its place. {@link EnchantWindow} shows it.
 */
public final class EnchantChoice {
    /**
     * What {@link #cell} and {@link #offer} are while nothing is chosen.
     */
    public static final int NONE = -1;

    private final InventoryComponent inventory;
    private final Consumer<Protocol.BuyOffer> send;
    private int enchanter = Protocol.NpcVisit.NONE;
    private int cell = NONE, offer = NONE;
    /**
     * Of the chosen item: what it is, and which offers it had when last looked at.
     */
    private ItemDef def;
    private int ticket;
    /**
     * Whether the chosen offer was asked for and not answered yet: a double click must not ask twice.
     */
    private boolean asked;

    public EnchantChoice(InventoryComponent inventory, Consumer<Protocol.BuyOffer> send) {
        this.inventory = inventory;
        this.send = send;
    }

    /**
     * The window of the NPC with network id {@code npc} opened, or closed: nothing is chosen in it.
     */
    public void visit(int npc) {
        enchanter = npc;
        forget();
    }

    private void forget() {
        cell = NONE;
        offer = NONE;
        asked = false;
    }

    /**
     * The server reported the inventory again. An item that moved stays chosen where it is now, and so does one just
     * enchanted, with its new offers and none of them chosen; one sold or dropped is not chosen any more.
     */
    public void inventoryChanged() {
        if (cell == NONE || chosenIn(cell)) return;
        for (int i = 0; i < InventoryComponent.CELLS; i++)
            if (chosenIn(i)) {
                cell = i;
                // The purchase named the cell it left, so it came to nothing.
                asked = false;
                return;
            }
        int before = cell;
        boolean enchanted = asked && inventory.get(before).filter(item -> item.def() == def).isPresent();
        forget();
        if (enchanted) choose(before);
    }

    /**
     * Whether the item in cell {@code index} is the chosen one, with the offers it had.
     */
    private boolean chosenIn(int index) {
        return inventory.get(index).map(ItemInstance::offers).filter(offers -> offers.ticket() == ticket).isPresent();
    }

    /**
     * The server refused the purchase.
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
     * The chosen item.
     */
    public Optional<ItemInstance> item() {
        return inventory.get(cell);
    }

    /**
     * What is on sale for the chosen item: nothing without one, or once nothing could make it better.
     */
    public List<Enchant> offers() {
        return item().map(item -> item.offers().list()).orElse(List.of());
    }

    /**
     * The index in {@link #offers} of the chosen one, or {@link #NONE}.
     */
    public int offer() {
        return offer;
    }

    /**
     * Chooses the item in cell {@code index}, and none of its offers yet, unless it is chosen already. An empty cell
     * cannot be, nor an item just picked up whose offers the server has yet to say.
     */
    public void choose(int index) {
        var item = inventory.get(index).filter(i -> i.offers() != null);
        if (item.isEmpty() || index == cell) return;
        forget();
        cell = index;
        def = item.get().def();
        ticket = item.get().offers().ticket();
    }

    /**
     * Chooses offer number {@code index} of the chosen item, if it has one. Not while a purchase is on its way.
     */
    public void chooseOffer(int index) {
        if (!asked && index >= 0 && index < offers().size()) offer = index;
    }

    /**
     * Whether an offer is chosen that was not asked for yet.
     */
    public boolean canAsk() {
        return offer != NONE && !asked;
    }

    /**
     * Asks the server for the chosen offer; whether it still stands and the player can pay for it is for the server to
     * say.
     */
    public void buy() {
        if (!canAsk()) return;
        asked = true;
        var message = new Protocol.BuyOffer();
        message.npc = enchanter;
        message.cell = cell;
        message.offer = offer;
        message.ticket = ticket;
        send.accept(message);
    }
}

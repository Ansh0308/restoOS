package com.restoos.ordering.service;

import com.restoos.ordering.domain.CartItem;
import com.restoos.ordering.repository.CartItemRepository;
import com.restoos.shared.contract.MenuReadContract;
import com.restoos.shared.contract.SessionReadContract;
import com.restoos.shared.domain.DomainException;
import com.restoos.shared.domain.Money;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Manages the active TableSession's cart with server-side MenuReadContract validation.
 */
@Service
public class CartService {

    private final CartItemRepository cartItemRepository;
    private final MenuReadContract menuReadContract;
    private final SessionReadContract sessionReadContract;

    public CartService(
            CartItemRepository cartItemRepository,
            MenuReadContract menuReadContract,
            SessionReadContract sessionReadContract
    ) {
        this.cartItemRepository = cartItemRepository;
        this.menuReadContract = menuReadContract;
        this.sessionReadContract = sessionReadContract;
    }

    @Transactional
    public CartItem addItem(Long tableSessionId, Long menuItemId, int quantity, String specialInstructions) {
        requireOpenSession(tableSessionId);
        MenuReadContract.MenuItemView item = menuReadContract.findActiveItem(menuItemId)
                .filter(MenuReadContract.MenuItemView::available)
                .orElseThrow(() -> DomainException.conflict("ITEM_UNAVAILABLE",
                        "Menu item is currently unavailable: " + menuItemId));

        CartItem cartItem = cartItemRepository.findByTableSessionIdAndMenuItemId(tableSessionId, item.id())
                .map(existing -> {
                    existing.addQuantity(quantity, specialInstructions);
                    return existing;
                })
                .orElseGet(() -> new CartItem(tableSessionId, item.id(), quantity, specialInstructions));

        return cartItemRepository.save(cartItem);
    }

    @Transactional
    public void updateQuantity(Long tableSessionId, Long menuItemId, int quantity, String specialInstructions) {
        requireOpenSession(tableSessionId);
        if (quantity <= 0) {
            cartItemRepository.findByTableSessionIdAndMenuItemId(tableSessionId, menuItemId)
                    .ifPresent(cartItemRepository::delete);
            return;
        }
        CartItem existing = cartItemRepository.findByTableSessionIdAndMenuItemId(tableSessionId, menuItemId)
                .orElseThrow(() -> DomainException.notFound("CART_ITEM_NOT_FOUND", "Item not in cart"));
        existing.updateQuantityAndNotes(quantity, specialInstructions);
        cartItemRepository.save(existing);
    }

    @Transactional(readOnly = true)
    public CartSummary getCartSummary(Long tableSessionId) {
        List<CartItem> items = cartItemRepository.findAllByTableSessionIdOrderByIdAsc(tableSessionId);
        if (items.isEmpty()) {
            return new CartSummary(List.of(), Money.zero().amount());
        }
        List<Long> ids = items.stream().map(CartItem::getMenuItemId).toList();
        Map<Long, MenuReadContract.MenuItemView> menuMap = menuReadContract.findActiveItemsByIds(ids).stream()
                .collect(Collectors.toMap(MenuReadContract.MenuItemView::id, Function.identity()));

        Money subtotal = Money.zero();
        List<CartLineView> lines = new java.util.ArrayList<>();
        for (CartItem ci : items) {
            MenuReadContract.MenuItemView menu = menuMap.get(ci.getMenuItemId());
            if (menu == null) {
                continue;
            }
            Money lineTotal = Money.of(menu.unitPrice()).multiply(ci.getQuantity());
            subtotal = subtotal.add(lineTotal);
            lines.add(new CartLineView(
                    ci.getMenuItemId(),
                    menu.name(),
                    menu.unitPrice(),
                    ci.getQuantity(),
                    lineTotal.amount(),
                    ci.getSpecialInstructions()
            ));
        }
        return new CartSummary(lines, subtotal.amount());
    }

    @Transactional
    public void clearCart(Long tableSessionId) {
        cartItemRepository.deleteAllByTableSessionId(tableSessionId);
    }

    private void requireOpenSession(Long tableSessionId) {
        if (!sessionReadContract.isSessionOpen(tableSessionId)) {
            throw DomainException.conflict("SESSION_CLOSED", "Dining session is not active");
        }
    }

    public record CartLineView(
            Long menuItemId,
            String name,
            BigDecimal unitPrice,
            int quantity,
            BigDecimal lineTotal,
            String specialInstructions
    ) {
    }

    public record CartSummary(List<CartLineView> lines, BigDecimal subtotalAmount) {
    }
}


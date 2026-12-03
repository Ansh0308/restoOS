package com.restoos.ordering.repository;

import com.restoos.ordering.domain.CartItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CartItemRepository extends JpaRepository<CartItem, Long> {

    List<CartItem> findAllByTableSessionIdOrderByIdAsc(Long tableSessionId);

    Optional<CartItem> findByTableSessionIdAndMenuItemId(Long tableSessionId, Long menuItemId);

    void deleteAllByTableSessionId(Long tableSessionId);
}


package com.restoos.erp.inventory.repository;

import com.restoos.erp.inventory.domain.InventoryItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface InventoryItemRepository extends JpaRepository<InventoryItem, Long> {

    Optional<InventoryItem> findBySkuIgnoreCase(String sku);

    List<InventoryItem> findAllByActiveTrueOrderByNameAsc();

    @Query("""
            SELECT i FROM InventoryItem i
            WHERE i.active = true AND i.currentQty <= i.reorderLevel
            ORDER BY (i.reorderLevel - i.currentQty) DESC, i.name ASC
            """)
    List<InventoryItem> findLowStockItems();

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            UPDATE InventoryItem i
            SET i.currentQty = i.currentQty + :qty, i.version = i.version + 1
            WHERE i.id = :itemId AND i.active = true
            """)
    int addStockAtomic(@Param("itemId") Long itemId, @Param("qty") BigDecimal qty);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            UPDATE InventoryItem i
            SET i.reservedQty = i.reservedQty + :qty, i.version = i.version + 1
            WHERE i.id = :itemId AND i.active = true
              AND (i.currentQty - i.reservedQty) >= :qty
            """)
    int reserveStockAtomic(@Param("itemId") Long itemId, @Param("qty") BigDecimal qty);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            UPDATE InventoryItem i
            SET i.currentQty = i.currentQty - :qty,
                i.reservedQty = i.reservedQty - :qty,
                i.version = i.version + 1
            WHERE i.id = :itemId
              AND i.currentQty >= :qty
              AND i.reservedQty >= :qty
            """)
    int consumeReservedAtomic(@Param("itemId") Long itemId, @Param("qty") BigDecimal qty);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            UPDATE InventoryItem i
            SET i.reservedQty = i.reservedQty - :qty, i.version = i.version + 1
            WHERE i.id = :itemId AND i.reservedQty >= :qty
            """)
    int releaseReservedAtomic(@Param("itemId") Long itemId, @Param("qty") BigDecimal qty);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            UPDATE InventoryItem i
            SET i.currentQty = i.currentQty - :qty, i.version = i.version + 1
            WHERE i.id = :itemId
              AND (i.currentQty - i.reservedQty) >= :qty
            """)
    int deductUnreservedAtomic(@Param("itemId") Long itemId, @Param("qty") BigDecimal qty);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            UPDATE InventoryItem i
            SET i.unitCost = :unitCost, i.version = i.version + 1
            WHERE i.id = :itemId AND i.active = true
            """)
    int updateUnitCostAtomic(@Param("itemId") Long itemId, @Param("unitCost") BigDecimal unitCost);
}

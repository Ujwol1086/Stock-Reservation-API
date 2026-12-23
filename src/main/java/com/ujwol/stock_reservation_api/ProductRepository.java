package com.ujwol.stock_reservation_api;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProductRepository extends JpaRepository<Product, Long> {
    @Modifying
    @Query("""
            update Product p set p.stock = p.stock - :quantity
            where p.id = :id and p.stock >= :quantity and :quantity > 0
            """)
    int deductAvailableStock(@Param("id") long id, @Param("quantity") int quantity);
}

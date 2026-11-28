package com.innovationinventory.api.product;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ProductRepository extends JpaRepository<Product, Long> {

    @Query("""
            select p from Product p
            where (:category is null or lower(p.category) = lower(:category))
              and (:brand is null or lower(p.brand) = lower(:brand))
              and (:inStock is null
                   or (:inStock = true and p.stockQty > 0)
                   or (:inStock = false and p.stockQty = 0))
              and (:q is null or :q = ''
                   or lower(p.sku) like lower(concat('%', :q, '%'))
                   or lower(p.name) like lower(concat('%', :q, '%'))
                   or lower(p.brand) like lower(concat('%', :q, '%')))
            order by p.id
            """)
    List<Product> findFiltered(
            @Param("category") String category,
            @Param("brand") String brand,
            @Param("inStock") Boolean inStock,
            @Param("q") String query);

    Optional<Product> findBySku(String sku);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Product p where p.sku = :sku")
    Optional<Product> findBySkuForUpdate(@Param("sku") String sku);

    List<Product> findAllBySkuInOrderByIdAsc(Collection<String> skus);

    @Modifying(flushAutomatically = true)
    @Query("UPDATE Product p SET p.stockQty = p.stockQty - :qty WHERE p.id = :id AND p.stockQty >= :qty")
    int decrementStock(@Param("id") Long id, @Param("qty") int qty);

    @Modifying(flushAutomatically = true)
    @Query("UPDATE Product p SET p.stockQty = p.stockQty + :qty WHERE p.id = :id")
    int incrementStock(@Param("id") Long id, @Param("qty") int qty);
}

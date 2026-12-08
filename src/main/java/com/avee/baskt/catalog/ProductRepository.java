package com.avee.baskt.catalog;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProductRepository extends JpaRepository<Product, Long> {

    @Query("""
    SELECT p FROM Product p
    WHERE (CAST(:q AS string) IS NULL OR LOWER(p.name) LIKE LOWER(CONCAT('%', CAST(:q AS string), '%')))
      AND (CAST(:category AS string) IS NULL OR p.category = CAST(:category AS string))
    """)
    Page<Product> search(@Param("q") String q,
                         @Param("category") String category,
                         Pageable pageable);
}
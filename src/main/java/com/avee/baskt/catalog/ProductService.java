package com.avee.baskt.catalog;

import com.avee.baskt.common.NotFoundException;
import com.avee.baskt.common.PageResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProductService {

    private static final int MAX_PAGE_SIZE = 50;

    private final ProductRepository productRepository;

    public ProductService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @Transactional(readOnly = true)
    public PageResponse<ProductResponse> list(String q, String category, int page, int size, String sortBy) {
        int safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        int safePage = Math.max(page, 0);
        Sort sort = switch (sortBy == null ? "name" : sortBy) {
            case "brand" -> Sort.by("brand").ascending();
            case "category" -> Sort.by("category").ascending();
            default -> Sort.by("name").ascending();
        };
        Pageable pageable = PageRequest.of(safePage, safeSize, sort);
        Page<Product> result = productRepository.search(blankToNull(q), blankToNull(category), pageable);
        return PageResponse.from(result, ProductResponse::from);
    }

    @Transactional
    public ProductResponse create(ProductRequest request) {
        Product product = new Product(request.name(), request.brand(), request.category(), request.unit());
        return ProductResponse.from(productRepository.save(product));
    }

    @Transactional
    public ProductResponse update(Long id, ProductRequest request) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Product not found: " + id));
        product.setName(request.name());
        product.setBrand(request.brand());
        product.setCategory(request.category());
        product.setUnit(request.unit());
        return ProductResponse.from(product);
    }

    private static String blankToNull(String s) {
        return (s == null || s.isBlank()) ? null : s;
    }
}
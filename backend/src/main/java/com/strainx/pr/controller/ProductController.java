package com.strainx.pr.controller;

import com.strainx.pr.model.Entities.Product;
import com.strainx.pr.repository.ProductRepository;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/products")
public class ProductController {

    private final ProductRepository productRepo;

    public ProductController(ProductRepository productRepo) {
        this.productRepo = productRepo;
    }

    @GetMapping
    public List<Product> list(@RequestParam(required = false) String q) {
        if (q == null || q.isBlank()) {
            return productRepo.findAll();
        }
        return productRepo.findByNameContainingIgnoreCaseOrSkuContainingIgnoreCaseOrCategoryContainingIgnoreCase(q, q, q);
    }
}

package com.ujwol.stock_reservation_api;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/products")
public class ProductController {
    private final ProductRepository productRepository;

    public ProductController(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    public record CreateProductRequest(String name, Integer stock) {}

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Product create(@RequestBody CreateProductRequest request) {
        if (request.name() == null || request.name().isBlank()
                || request.stock() == null || request.stock() < 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Name and non-negative stock are required");
        }

        return productRepository.save(new Product(request.name(), request.stock()));
    }

    @GetMapping("/{id}")
    public Product getProduct(@PathVariable("id") long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found"));
    }
}


package com.ujwol.stock_reservation_api;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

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
    private final Map<Long, Product> products = new ConcurrentHashMap<>();
    private final AtomicLong nextId = new AtomicLong(1);

    public record CreateProductRequest(String name, Integer stock) {}
    public record Product(long id, String name, int stock) {}

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Product create(@RequestBody CreateProductRequest request) {
        if (request.name() == null || request.name().isBlank()
                || request.stock() == null || request.stock() < 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Name and non-negative stock are required");
        }

        var product = new Product(nextId.getAndIncrement(), request.name(), request.stock());
        products.put(product.id(), product);
        return product;
    }
    @GetMapping("/{id}")
    public Product getProduct(@PathVariable("id") long id) {
        Product product = products.get(id);
        if (product == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found");
        }
        return product;
    }
}


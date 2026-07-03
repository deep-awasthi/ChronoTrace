package io.deep.chronotrace.demo.service;

import io.deep.chronotrace.demo.model.Product;
import io.deep.chronotrace.demo.repository.ProductRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ProductService {
    private final ProductRepository repository;

    public ProductService(ProductRepository repository) {
        this.repository = repository;
    }

    public List<Product> all() {
        return repository.findAll();
    }

    public Product create(Product product) {
        return repository.save(new Product(null, product.getName(), product.getPrice()));
    }
}

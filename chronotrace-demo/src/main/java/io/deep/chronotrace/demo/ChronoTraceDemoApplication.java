package io.deep.chronotrace.demo;

import io.deep.chronotrace.autoconfigure.EnableChronoTrace;
import io.deep.chronotrace.demo.model.Product;
import io.deep.chronotrace.demo.model.UserAccount;
import io.deep.chronotrace.demo.repository.ProductRepository;
import io.deep.chronotrace.demo.repository.UserAccountRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.web.client.RestTemplate;

@EnableChronoTrace
@SpringBootApplication
public class ChronoTraceDemoApplication {
    public static void main(String[] args) {
        SpringApplication.run(ChronoTraceDemoApplication.class, args);
    }

    @Bean
    RestTemplate restTemplate() {
        return new RestTemplate();
    }

    @Bean
    CommandLineRunner seed(UserAccountRepository users, ProductRepository products) {
        return args -> {
            if (users.count() == 0) {
                users.save(new UserAccount(null, "ada@example.com", "Ada Lovelace", "{noop}password"));
                users.save(new UserAccount(null, "grace@example.com", "Grace Hopper", "{noop}password"));
            }
            if (products.count() == 0) {
                products.save(new Product(null, "Timeline Notebook", 19.99));
                products.save(new Product(null, "Replay Debugger Mug", 12.50));
            }
        };
    }
}

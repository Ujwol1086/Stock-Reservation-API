package com.ujwol.stock_reservation_api;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import javax.sql.DataSource;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "server.address=127.0.0.1")
class PostgresReservationIT {

    @Value("${local.server.port}")
    private int port;

    @Autowired
    private ProductRepository products;

    @Autowired
    private DataSource dataSource;

    @Test
    void onlyOneRequestCanReserveTheLastUnit() throws Exception {
        try (var connection = dataSource.getConnection()) {
            assertThat(connection.getMetaData().getDatabaseProductName()).isEqualTo("PostgreSQL");
        }

        long id = products.save(new Product("Last-unit integration test", 1)).getId();
        try (var client = HttpClient.newHttpClient(); var workers = Executors.newFixedThreadPool(2)) {
            var request = HttpRequest.newBuilder()
                    .uri(URI.create("http://127.0.0.1:" + port + "/products/" + id + "/reservations"))
                    .header("Content-Type", "application/json")
                    .timeout(Duration.ofSeconds(15))
                    .POST(HttpRequest.BodyPublishers.ofString("{\"quantity\":1}"))
                    .build();

            var start = new CyclicBarrier(2);
            Callable<Integer> reserve = () -> {
                start.await(10, TimeUnit.SECONDS);
                return client.send(request, HttpResponse.BodyHandlers.discarding()).statusCode();
            };

            var first = workers.submit(reserve);
            var second = workers.submit(reserve);
            assertThat(List.of(first.get(), second.get())).containsExactlyInAnyOrder(200, 409);
            assertThat(products.findById(id).orElseThrow().getStock()).isZero();
        } finally {
            products.deleteById(id);
        }
    }
}

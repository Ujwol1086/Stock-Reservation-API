package com.ujwol.stock_reservation_api;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = "spring.autoconfigure.exclude=org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration")
class StockReservationApiApplicationTests {

	@Test
	void contextLoads() {
	}

}

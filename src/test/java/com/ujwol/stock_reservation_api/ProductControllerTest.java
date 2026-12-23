package com.ujwol.stock_reservation_api;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.context.ActiveProfiles;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ProductControllerTest {

    @Autowired //Asks Spring to supply the configured MockMvc object. This is dependency injection.
    private MockMvc mockMvc;

    @Test
    void rejectsNegativeStock() throws Exception {
        mockMvc.perform(post("/products")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"name":"Notebook","stock":-1}
                        """))
            .andExpect(status().isBadRequest());
    }

    @Test
    void rejectsFractionalStock() throws Exception {
        mockMvc.perform(post("/products")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"name":"Notebook","stock":1.9}
                        """))
            .andExpect(status().isBadRequest());
    }

    @Test
    void createsProductWithValidData() throws Exception {
        mockMvc.perform(post("/products")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"name":"Notebook","stock":5}
                        """))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").isNumber())
            .andExpect(jsonPath("$.name").value("Notebook"))
            .andExpect(jsonPath("$.stock").value(5));
    }

    @Test
    void getsExistingProductById() throws Exception {
        String createdProduct = mockMvc.perform(post("/products")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"name":"Pencil","stock":8}
                        """))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();

        long id = JsonPath.parse(createdProduct).read("$.id", Long.class);

        mockMvc.perform(get("/products/{id}", id))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(id))
            .andExpect(jsonPath("$.name").value("Pencil"))
            .andExpect(jsonPath("$.stock").value(8));
    }

    @Test
    void reservingTwoOfFiveUnitsLeavesThreeAvailable() throws Exception {
        long id = createProductWithFiveUnits();

        mockMvc.perform(post("/products/{id}/reservations", id)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"quantity":2}
                        """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.stock").value(3));

        mockMvc.perform(get("/products/{id}", id))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.stock").value(3));
    }

    private long createProductWithFiveUnits() throws Exception {
        String createdProduct = mockMvc.perform(post("/products")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"name":"Notebook","stock":5}
                        """))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();
        return JsonPath.parse(createdProduct).read("$.id", Long.class);
    }

    @Test
    void insufficientStockReturnsConflictAndPreservesStock() throws Exception {
        long id = createProductWithFiveUnits();

        mockMvc.perform(post("/products/{id}/reservations", id)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"quantity":6}
                        """))
            .andExpect(status().isConflict());

        mockMvc.perform(get("/products/{id}", id))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.stock").value(5));
    }

    @ParameterizedTest
    @ValueSource(strings = {"{}", "{\"quantity\":0}", "{\"quantity\":-1}", "{\"quantity\":1.5}"})
    void invalidReservationQuantityReturnsBadRequest(String body) throws Exception {
        mockMvc.perform(post("/products/{id}/reservations", createProductWithFiveUnits())
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
            .andExpect(status().isBadRequest());
    }

    @Test
    void reservingMissingProductReturnsNotFound() throws Exception {
        mockMvc.perform(post("/products/0/reservations")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"quantity":1}
                        """))
            .andExpect(status().isNotFound());
    }

    @Test
    void returnsNotFoundForMissingProduct() throws Exception {
        long missingId = 0L; // Generated product IDs start at 1.

        mockMvc.perform(get("/products/{id}", missingId))
            .andExpect(status().isNotFound());
    }
}

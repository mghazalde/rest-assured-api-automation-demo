package com.ghazal.qa.tests;

import com.ghazal.qa.client.ProductsClient;
import io.qameta.allure.Description;
import io.qameta.allure.Feature;
import io.restassured.response.Response;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;


import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Feature("Products API")
class ProductsApiTest {

    private final ProductsClient products = new ProductsClient();

    @Test
    @DisplayName("GET /products returns the requested page size with required fields")
    @Description("Functional: list endpoint honours the limit parameter and every item carries the core product fields.")
    void listProductsReturnsRequestedPageSize() {
        Response response = products.listProducts(10);

        assertEquals(200, response.statusCode(), "status code");
        List<Map<String, Object>> items = response.jsonPath().getList("products");
        assertEquals(10, items.size(), "page size");
        assertEquals(1, response.jsonPath().getInt("skip"));
        assertEquals(2, ((Number) items.get(0).get("id")).intValue());
        for (Map<String, Object> item : items) {
            assertThat("id", item.get("id"), instanceOf(Integer.class));
            assertThat("title", (String) item.get("title"), not(isEmptyOrNullString()));
            assertThat("price", ((Number) item.get("price")).doubleValue(), greaterThan(0.0));
            assertThat("category", (String) item.get("category"), not(isEmptyOrNullString()));
        }
    }

    @Test
    @DisplayName("GET /products/{id} returns the requested product matching the contract")
    @Description("Contract: single-product response validates against the product JSON schema and returns JSON.")
    void getProductByIdMatchesContract() {
        Response response = products.getProduct(1);

        assertEquals(200, response.statusCode(), "status code");
        assertEquals(1, response.jsonPath().getInt("id"), "product id");
        response.then().assertThat()
                .body(matchesJsonSchemaInClasspath("schemas/product-schema.json"));
        assertThat(response.contentType(), startsWith("application/json"));
    }

    @Test
    @DisplayName("GET /products/search returns matching products")
    @Description("Functional: search endpoint returns a non-empty result set for a common term.")
    void searchProductsReturnsMatches() {
        Response response = products.searchProducts("phone", 5);

        assertEquals(200, response.statusCode(), "status code");
        List<Map<String, Object>> items = response.jsonPath().getList("products");
        assertThat("result count", items.size(), greaterThan(0));
        assertThat("reported total", response.jsonPath().getInt("total"), greaterThan(0));
        for (Map<String, Object> item : items) {
            assertThat("title matches query", ((String) item.get("title")).toLowerCase(java.util.Locale.ROOT), containsString("phone"));
        }
    }

    private int createProduct() {
        Response response = products.addProduct(Map.of("title", "QA Demo Product", "price", 19.99, "category", "accessories"));
        assertEquals(201, response.statusCode());
        assertEquals("QA Demo Product", response.jsonPath().getString("title"));
        assertEquals(19.99, response.jsonPath().getDouble("price"), 0.001);
        int id = response.jsonPath().getInt("id");
        assertThat(id, greaterThan(0));
        return id;
    }

    @Test
    @DisplayName("POST creates a product that can be read back")
    void createPersists() {
        int id = createProduct();
        try {
            products.getProduct(id).then().statusCode(200).body("title", equalTo("QA Demo Product"));
        } finally {
            products.deleteProduct(id);
        }
    }

    @Test
    @DisplayName("PUT replaces fields and PATCH keeps fields that were not sent")
    void updatesPersist() {
        int id = createProduct();
        try {
            products.updateProduct(id, Map.of("title", "Updated demo", "price", 29.99, "category", "desk"))
                    .then().statusCode(200).body("title", equalTo("Updated demo"));
            products.patchProduct(id, Map.of("price", 49.99)).then().statusCode(200);
            Response stored = products.getProduct(id);
            assertEquals(200, stored.statusCode());
            assertEquals("Updated demo", stored.jsonPath().getString("title"));
            assertEquals("desk", stored.jsonPath().getString("category"));
            assertEquals(49.99, stored.jsonPath().getDouble("price"), 0.001);
        } finally {
            products.deleteProduct(id);
        }
    }

    @Test
    @DisplayName("DELETE removes its own product; the next GET returns 404")
    void deleteRemovesProduct() {
        int id = createProduct();
        products.deleteProduct(id).then().statusCode(200).body("isDeleted", equalTo(true));
        products.getProduct(id).then().statusCode(404).body("message", equalTo("Product not found"));
    }

    @Test
    @DisplayName("An unknown product returns the 404 error contract")
    void missingProduct() {
        products.getProduct(999999).then().statusCode(404).body("message", equalTo("Product not found"));
    }

    @Test
    @DisplayName("A negative price is rejected as invalid input")
    void rejectsNegativePrice() {
        products.addProduct(Map.of("title", "Invalid demo", "price", -1, "category", "desk"))
                .then().statusCode(400).body("message", equalTo("Invalid product fields"));
    }
}

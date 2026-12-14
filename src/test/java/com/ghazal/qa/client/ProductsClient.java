package com.ghazal.qa.client;

import com.ghazal.qa.config.Config;
import io.qameta.allure.restassured.AllureRestAssured;
import io.restassured.RestAssured;
import io.restassured.builder.RequestSpecBuilder;

import io.restassured.http.ContentType;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;

import java.util.Map;

/**
 * Client layer for the /products endpoints. Tests never build requests
 * themselves; they call this object model of the API.
 */
public class ProductsClient {

    private final RequestSpecification spec;

    public ProductsClient() {
        this.spec = new RequestSpecBuilder()
                .setBaseUri(Config.BASE_URI)
                .setBasePath("/products")
                .setContentType(ContentType.JSON)
                .addFilter(new AllureRestAssured())
                .build();
    }

    public Response listProducts(int limit) {
        return RestAssured.given(spec).queryParam("limit", limit).queryParam("skip", 1).get();
    }

    public Response getProduct(int id) {
        return RestAssured.given(spec).pathParam("id", id).get("/{id}");
    }

    public Response searchProducts(String query, int limit) {
        return RestAssured.given(spec)
                .queryParam("q", query)
                .queryParam("limit", limit)
                .get("/search");
    }

    public Response addProduct(Map<String, Object> body) {
        return RestAssured.given(spec).body(body).post("/add");
    }

    public Response updateProduct(int id, Map<String, Object> body) {
        return RestAssured.given(spec).pathParam("id", id).body(body).put("/{id}");
    }

    public Response patchProduct(int id, Map<String, Object> body) {
        return RestAssured.given(spec).pathParam("id", id).body(body).patch("/{id}");
    }

    public Response deleteProduct(int id) {
        return RestAssured.given(spec).pathParam("id", id).delete("/{id}");
    }
}

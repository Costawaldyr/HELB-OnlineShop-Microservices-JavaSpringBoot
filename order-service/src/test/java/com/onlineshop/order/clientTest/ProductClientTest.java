package com.onlineshop.order.clientTest;

import com.onlineshop.order.client.ProductClient;
import com.onlineshop.order.dto.ProductResponse;
import com.onlineshop.order.exception.CatalogueUnavailableException;
import com.onlineshop.order.exception.InsufficientStockException;
import com.onlineshop.order.exception.ProductNotFoundException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;

import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;

public class ProductClientTest {

    private static final Long PRODUCT_ID = 1L;
    private static final int QUANTITY = 2;

    private static final String BASE_URL = "http://localhost";

    private static final String PRODUCT_JSON = """
            {
                "id": 1,
                "name": "Laptop",
                "price": 10.00,
                "stock": 20
            }
            """;

    private RestClient productRestClient;
    private MockRestServiceServer mockServer;
    private ProductClient productClient;

    @BeforeEach
    public void setUp() {

        RestClient.Builder builder = RestClient.builder()
                .baseUrl(BASE_URL);

        mockServer = MockRestServiceServer
                .bindTo(builder)
                .build();

        productRestClient = builder.build();

        productClient = new ProductClient(productRestClient);
    }

    // --------------------------------------------------
    // GET PRODUCT
    // --------------------------------------------------

    @Test
    public void shouldReturnProductWhenProductExists() {

        mockServer.expect(requestTo(BASE_URL + "/products/1"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess(
                        PRODUCT_JSON,
                        MediaType.APPLICATION_JSON
                ));

        ProductResponse received =
                productClient.getProduct(PRODUCT_ID);

        Long expectedId = PRODUCT_ID;
        Long receivedId = received.id();

        assertEquals(
                expectedId,
                receivedId,
                "Expected product ID: " + expectedId
                        + ", but received: " + receivedId
        );

        String expectedName = "Laptop";
        String receivedName = received.name();

        assertEquals(
                expectedName,
                receivedName,
                "Expected product name: " + expectedName
                        + ", but received: " + receivedName
        );

        mockServer.verify();
    }

    @Test
    public void shouldThrowProductNotFoundExceptionWhenProductDoesNotExist() {

        mockServer.expect(requestTo(BASE_URL + "/products/1"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withStatus(HttpStatus.NOT_FOUND));

        assertThrows(
                ProductNotFoundException.class,
                () -> productClient.getProduct(PRODUCT_ID)
        );

        mockServer.verify();
    }

    @Test
    public void shouldThrowCatalogueUnavailableExceptionWhenCatalogueReturnsServerError() {

        mockServer.expect(requestTo(BASE_URL + "/products/1"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withStatus(HttpStatus.INTERNAL_SERVER_ERROR));

        assertThrows(
                CatalogueUnavailableException.class,
                () -> productClient.getProduct(PRODUCT_ID)
        );

        mockServer.verify();
    }

    // --------------------------------------------------
    // DECREASE STOCK
    // --------------------------------------------------

    @Test
    public void shouldDecreaseStockSuccessfully() {

        mockServer.expect(requestTo(
                        BASE_URL + "/products/1/stock/decrease?quantity=2"
                ))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess());

        productClient.decreaseStock(PRODUCT_ID, QUANTITY);

        mockServer.verify();
    }

    @Test
    public void shouldThrowProductNotFoundExceptionWhenDecreasingStockForUnknownProduct() {

        mockServer.expect(requestTo(
                        BASE_URL + "/products/1/stock/decrease?quantity=2"
                ))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withStatus(HttpStatus.NOT_FOUND));

        assertThrows(
                ProductNotFoundException.class,
                () -> productClient.decreaseStock(PRODUCT_ID, QUANTITY)
        );

        mockServer.verify();
    }

    @Test
    public void shouldThrowInsufficientStockExceptionWhenStockIsInsufficient() {

        mockServer.expect(requestTo(
                        BASE_URL + "/products/1/stock/decrease?quantity=2"
                ))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withStatus(HttpStatus.CONFLICT));

        assertThrows(
                InsufficientStockException.class,
                () -> productClient.decreaseStock(PRODUCT_ID, QUANTITY)
        );

        mockServer.verify();
    }

    @Test
    public void shouldThrowCatalogueUnavailableExceptionWhenDecreaseStockReturnsServerError() {

        mockServer.expect(requestTo(
                        BASE_URL + "/products/1/stock/decrease?quantity=2"
                ))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withStatus(HttpStatus.INTERNAL_SERVER_ERROR));

        assertThrows(
                CatalogueUnavailableException.class,
                () -> productClient.decreaseStock(PRODUCT_ID, QUANTITY)
        );

        mockServer.verify();
    }

    // --------------------------------------------------
    // INCREASE STOCK
    // --------------------------------------------------

    @Test
    public void shouldIncreaseStockSuccessfully() {

        mockServer.expect(requestTo(
                        BASE_URL + "/products/1/stock/increase?quantity=2"
                ))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess());

        productClient.increaseStock(PRODUCT_ID, QUANTITY);

        mockServer.verify();
    }

    @Test
    public void shouldThrowProductNotFoundExceptionWhenIncreasingStockForUnknownProduct() {

        mockServer.expect(requestTo(
                        BASE_URL + "/products/1/stock/increase?quantity=2"
                ))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withStatus(HttpStatus.NOT_FOUND));

        assertThrows(
                ProductNotFoundException.class,
                () -> productClient.increaseStock(PRODUCT_ID, QUANTITY)
        );

        mockServer.verify();
    }

    @Test
    public void shouldThrowCatalogueUnavailableExceptionWhenIncreaseStockReturnsServerError() {

        mockServer.expect(requestTo(
                        BASE_URL + "/products/1/stock/increase?quantity=2"
                ))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withStatus(HttpStatus.INTERNAL_SERVER_ERROR));

        assertThrows(
                CatalogueUnavailableException.class,
                () -> productClient.increaseStock(PRODUCT_ID, QUANTITY)
        );

        mockServer.verify();
    }
}

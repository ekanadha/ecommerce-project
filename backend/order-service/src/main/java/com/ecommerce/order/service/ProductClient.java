package com.ecommerce.order.service;

import com.ecommerce.order.dto.AvailabilityResponse;
import com.ecommerce.order.dto.StockRequest;
import com.ecommerce.order.exception.InsufficientStockException;
import com.ecommerce.order.exception.ProductServiceException;
import com.ecommerce.order.exception.ResourceNotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Service;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.math.BigDecimal;

@Service
public class ProductClient {
    private static final Logger LOGGER = LoggerFactory.getLogger(ProductClient.class);

    private final RestClient restClient;
    private final String apiKey;

    public ProductClient(RestClient productRestClient,
                         @Value("${internal.service.api-key}") String apiKey) {
        this.restClient = productRestClient;
        this.apiKey = apiKey;
    }

    public AvailabilityResponse getAvailability(Long productId) {
        try {
            AvailabilityResponse availabilityResponse = restClient.get()
                    .uri("/api/internal/products/{id}/availability", productId)
                    .header("X-INTERNAL-API-KEY", apiKey)
                    .retrieve()
                    .onStatus(status -> status.value() == 404,
                            (request, response) -> {
                                throw new ResourceNotFoundException(
                                        "Product " + productId + " was not found");
                            })
                    .onStatus(status -> status.value() == 401,
                            (request, response) -> {
                                LOGGER.error("Product service rejected availability request: unauthorized");
                                throw new ProductServiceException(
                                        "Product service authentication failed");
                            })
                    .onStatus(status -> status.value() == 403,
                            (request, response) -> {
                                LOGGER.error("Product service rejected availability request: forbidden");
                                throw new ProductServiceException(
                                        "Product service authorization failed");
                            })
                    .onStatus(HttpStatusCode::is4xxClientError,
                            (request, response) -> {
                                LOGGER.error("Product service availability request for product {} returned HTTP {}",
                                        productId, response.getStatusCode().value());
                                throw new ProductServiceException(
                                        "Product service rejected the availability request");
                            })
                    .onStatus(HttpStatusCode::is5xxServerError, (request, response) -> {
                        LOGGER.error("Product service returned HTTP {} while checking product {}",
                                response.getStatusCode().value(), productId);
                        throw new ProductServiceException(
                                "Product service is unavailable while checking stock");
                    })
                    .body(AvailabilityResponse.class);
            return validateAvailabilityResponse(availabilityResponse, productId, "availability");
        } catch (ResourceAccessException exception) {
            LOGGER.error("Cannot connect to product service while checking product {}",
                    productId, exception);
            throw new ProductServiceException(
                    "Product service is unavailable due to a network or timeout failure");
        } catch (RestClientResponseException exception) {
            LOGGER.error("Product service availability request for product {} returned HTTP {}",
                    productId, exception.getStatusCode().value(), exception);
            throw new ProductServiceException(
                    "Product service is unavailable while checking stock");
        }
    }

    public AvailabilityResponse reserve(Long productId, Integer quantity) {
        try {
            AvailabilityResponse availabilityResponse = restClient.post()
                    .uri("/api/internal/products/{id}/reserve", productId)
                    .header("X-INTERNAL-API-KEY", apiKey)
                    .body(new StockRequest(quantity))
                    .retrieve()
                    .onStatus(status -> status.value() == 409, (request, response) -> {
                        throw new InsufficientStockException("Insufficient stock");
                    })
                    .onStatus(status -> status.value() == 404, (request, response) -> {
                        throw new ResourceNotFoundException(
                                "Product " + productId + " was not found");
                    })
                    .onStatus(status -> status.value() == 401,
                            (request, response) -> {
                                LOGGER.error("Product service rejected stock reservation: unauthorized");
                                throw new ProductServiceException(
                                        "Product service authentication failed");
                            })
                    .onStatus(status -> status.value() == 403,
                            (request, response) -> {
                                LOGGER.error("Product service rejected stock reservation: forbidden");
                                throw new ProductServiceException(
                                        "Product service authorization failed");
                            })
                    .onStatus(status -> status.value() >= 400 && status.value() < 500,
                            (request, response) -> {
                                LOGGER.error("Product service reservation request for product {} returned HTTP {}",
                                        productId, response.getStatusCode().value());
                                throw new ProductServiceException(
                                        "Product service rejected the stock reservation request");
                            })
                    .onStatus(HttpStatusCode::is5xxServerError, (request, response) -> {
                        LOGGER.error("Product service returned HTTP {} while reserving product {}",
                                response.getStatusCode().value(), productId);
                        throw new ProductServiceException(
                                "Product service is unavailable while reserving stock");
                    })
                    .body(AvailabilityResponse.class);
            return validateAvailabilityResponse(availabilityResponse, productId, "reservation");
        } catch (InsufficientStockException
                 | ResourceNotFoundException
                 | ProductServiceException exception) {
            throw exception;
        } catch (ResourceAccessException exception) {
            LOGGER.error("Cannot connect to product service while reserving product {}",
                    productId, exception);
            throw new ProductServiceException(
                    "Product service is unavailable due to a network or timeout failure");
        } catch (RestClientResponseException exception) {
            LOGGER.error("Product service reservation request for product {} returned HTTP {}",
                    productId, exception.getStatusCode().value(), exception);
            throw new ProductServiceException(
                    "Product service is unavailable while reserving stock");
        }
    }

    public void restore(Long productId, Integer quantity) {
        try {
            restClient.post()
                    .uri("/api/internal/products/{id}/restore", productId)
                    .header("X-INTERNAL-API-KEY", apiKey)
                    .body(new StockRequest(quantity))
                    .retrieve()
                    .onStatus(status -> status.value() == 404, (request, response) -> {
                        throw new ResourceNotFoundException(
                                "Product " + productId + " was not found");
                    })
                    .onStatus(status -> status.value() == 401,
                            (request, response) -> {
                                LOGGER.error("Product service rejected stock restoration: unauthorized");
                                throw new ProductServiceException(
                                        "Product service authentication failed");
                            })
                    .onStatus(status -> status.value() == 403,
                            (request, response) -> {
                                LOGGER.error("Product service rejected stock restoration: forbidden");
                                throw new ProductServiceException(
                                        "Product service authorization failed");
                            })
                    .onStatus(HttpStatusCode::is4xxClientError,
                            (request, response) -> {
                                LOGGER.error("Product service restoration request for product {} returned HTTP {}",
                                        productId, response.getStatusCode().value());
                                throw new ProductServiceException(
                                        "Product service rejected the stock restoration request");
                            })
                    .onStatus(HttpStatusCode::is5xxServerError, (request, response) -> {
                        LOGGER.error("Product service returned HTTP {} while restoring product {}",
                                response.getStatusCode().value(), productId);
                        throw new ProductServiceException(
                                "Product service is unavailable while restoring stock");
                    })
                    .toBodilessEntity();
        } catch (ResourceNotFoundException
                 | ProductServiceException exception) {
            throw exception;
        } catch (ResourceAccessException exception) {
            LOGGER.error("Cannot connect to product service while restoring product {}",
                    productId, exception);
            throw new ProductServiceException(
                    "Product service is unavailable due to a network or timeout failure");
        } catch (RestClientResponseException exception) {
            LOGGER.error("Product service restoration request for product {} returned HTTP {}",
                    productId, exception.getStatusCode().value(), exception);
            throw new ProductServiceException(
                    "Product service is unavailable while restoring stock");
        }
    }

    private AvailabilityResponse validateAvailabilityResponse(
            AvailabilityResponse response, Long requestedProductId, String operation) {
        if (response == null
                || response.id() == null
                || response.id() <= 0
                || !response.id().equals(requestedProductId)
                || response.name() == null
                || response.name().isBlank()
                || response.price() == null
                || response.price().compareTo(BigDecimal.ZERO) < 0
                || response.quantity() == null
                || response.quantity() < 0) {
            LOGGER.error("Product service returned an invalid {} response for product {}",
                    operation, requestedProductId);
            throw new ProductServiceException(
                    "Product service returned invalid product data during " + operation);
        }
        return response;
    }
}

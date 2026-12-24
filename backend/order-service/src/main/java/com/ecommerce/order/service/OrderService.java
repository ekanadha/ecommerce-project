package com.ecommerce.order.service;

import com.ecommerce.order.dto.AvailabilityResponse;
import com.ecommerce.order.dto.CreateOrderRequest;
import com.ecommerce.order.dto.OrderItemRequest;
import com.ecommerce.order.dto.OrderItemResponse;
import com.ecommerce.order.dto.OrderResponse;
import com.ecommerce.order.entity.Order;
import com.ecommerce.order.entity.OrderItem;
import com.ecommerce.order.entity.OrderStatus;
import com.ecommerce.order.exception.InsufficientStockException;
import com.ecommerce.order.exception.ProductServiceException;
import com.ecommerce.order.exception.ResourceNotFoundException;
import com.ecommerce.order.repository.OrderRepository;
import io.jsonwebtoken.Claims;
import jakarta.validation.ValidationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class OrderService {
    private static final Logger LOGGER = LoggerFactory.getLogger(OrderService.class);

    private final OrderRepository orderRepository;
    private final ProductClient productClient;

    public OrderService(OrderRepository orderRepository, ProductClient productClient) {
        this.orderRepository = orderRepository;
        this.productClient = productClient;
    }

    @Transactional
    public OrderResponse placeOrder(CreateOrderRequest request, Authentication authentication) {
        Long userId = getUserId(authentication);
        if (request == null || request.items() == null || request.items().isEmpty()) {
            throw new ValidationException("At least one order item is required");
        }

        Map<Long, Integer> quantitiesByProduct = aggregateQuantities(request.items());
        Map<Long, AvailabilityResponse> availabilityByProduct = new LinkedHashMap<>();

        for (Map.Entry<Long, Integer> entry : quantitiesByProduct.entrySet()) {
            AvailabilityResponse product = productClient.getAvailability(entry.getKey());
            availabilityByProduct.put(entry.getKey(), product);
            if (product.quantity() < entry.getValue()) {
                throw new InsufficientStockException(
                        "Insufficient stock for product " + entry.getKey());
            }
        }

        List<Map.Entry<Long, Integer>> reservedItems = new ArrayList<>();
        for (Map.Entry<Long, Integer> entry : quantitiesByProduct.entrySet()) {
            try {
                productClient.reserve(entry.getKey(), entry.getValue());
                reservedItems.add(entry);
            } catch (RuntimeException reservationException) {
                List<Long> failedRestorations = compensateReservations(reservedItems);
                if (!failedRestorations.isEmpty()) {
                    throw new ProductServiceException(
                            "Stock reservation failed and stock restoration could not be confirmed for products: "
                                    + failedRestorations);
                }
                throw reservationException;
            }
        }

        try {
            Order order = new Order();
            order.setUserId(userId);
            order.setStatus(OrderStatus.CONFIRMED);
            BigDecimal orderTotal = BigDecimal.ZERO;

            for (Map.Entry<Long, Integer> quantityEntry : quantitiesByProduct.entrySet()) {
                AvailabilityResponse product = availabilityByProduct.get(quantityEntry.getKey());
                BigDecimal unitPrice = validateDatabaseDecimal(product.price(), "unit price");
                BigDecimal itemTotal = validateDatabaseDecimal(
                        unitPrice.multiply(BigDecimal.valueOf(quantityEntry.getValue())),
                        "item total");

                OrderItem item = new OrderItem();
                item.setProductId(quantityEntry.getKey());
                item.setProductName(product.name());
                item.setQuantity(quantityEntry.getValue());
                item.setUnitPrice(unitPrice);
                item.setTotalPrice(itemTotal);
                order.addItem(item);
                orderTotal = validateDatabaseDecimal(orderTotal.add(itemTotal), "order total");
            }
            order.setTotalPrice(orderTotal);

            Order saved = orderRepository.saveAndFlush(order);
            return toResponse(saved);
        } catch (RuntimeException orderException) {
            List<Long> failedRestorations = compensateReservations(reservedItems);
            List<Long> reservedProductIds = reservedItems.stream()
                    .map(Map.Entry::getKey)
                    .toList();
            LOGGER.error("Order placement failed after reserving stock for products {}",
                    reservedProductIds, orderException);
            if (!failedRestorations.isEmpty()) {
                LOGGER.error("Stock restoration failed for products {} after order placement failure",
                        failedRestorations);
                throw new ProductServiceException(
                        "Order placement failed and stock restoration could not be confirmed for products: "
                                + failedRestorations);
            }
            throw orderException;
        }
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> getMyOrders(Authentication authentication) {
        Long userId = getUserId(authentication);
        return orderRepository.findByUserIdWithItems(userId).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public OrderResponse getOrder(Long id, Authentication authentication) {
        Order order = orderRepository.findByIdWithItems(id)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));
        Long userId = getUserId(authentication);
        if (!isAdmin(authentication) && !order.getUserId().equals(userId)) {
            throw new AccessDeniedException("You can only access your own orders");
        }
        return toResponse(order);
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> getAllOrders() {
        return orderRepository.findAllWithItems().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public OrderResponse cancelOrder(Long id, Authentication authentication) {
        Order order = orderRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));
        Long userId = getUserId(authentication);
        if (!isAdmin(authentication) && !order.getUserId().equals(userId)) {
            throw new AccessDeniedException("You can only cancel your own orders");
        }
        if (order.getStatus() == OrderStatus.CANCELLED) {
            throw new com.ecommerce.order.exception.OrderAlreadyCancelledException(
                    "Order is already cancelled");
        }

        List<OrderItem> restoredItems = new ArrayList<>();
        for (OrderItem item : order.getItems()) {
            try {
                productClient.restore(item.getProductId(), item.getQuantity());
                restoredItems.add(item);
            } catch (RuntimeException restoreException) {
                List<OrderItem> failedReReservations = reReserveItems(restoredItems);
                LOGGER.error("Stock restoration failed for cancelled order {} at product {}",
                        id, item.getProductId(), restoreException);
                if (!failedReReservations.isEmpty()) {
                    throw new ProductServiceException(
                            "Stock restoration is incomplete and could not be confirmed for products: "
                                    + failedReReservations.stream()
                                    .map(OrderItem::getProductId).toList());
                }
                throw new ProductServiceException(
                        "Stock restoration failed; order remains active");
            }
        }

        order.setStatus(OrderStatus.CANCELLED);
        try {
            return toResponse(orderRepository.saveAndFlush(order));
        } catch (RuntimeException persistenceException) {
            List<OrderItem> failedReReservations = reReserveItems(order.getItems());
            List<Long> failedProductIds = failedReReservations.stream()
                    .map(OrderItem::getProductId)
                    .toList();
            LOGGER.error("Order cancellation status update failed for order {}. "
                            + "Re-reservation affected product IDs: {}",
                    id, failedProductIds, persistenceException);
            if (!failedReReservations.isEmpty()) {
                throw new ProductServiceException(
                        "Stock was restored but cancellation could not be saved and re-reservation is incomplete for products: "
                                + failedProductIds);
            }
            throw persistenceException;
        }
    }

    @Transactional
    public void deleteOrder(Long id) {
        Order order = orderRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));
        if (order.getStatus() != OrderStatus.CANCELLED) {
            List<OrderItem> restoredItems = new ArrayList<>();
            for (OrderItem item : order.getItems()) {
                try {
                    productClient.restore(item.getProductId(), item.getQuantity());
                    restoredItems.add(item);
                } catch (RuntimeException restoreException) {
                    List<OrderItem> failedReReservations = reReserveItems(restoredItems);
                    List<Long> failedProductIds = failedReReservations.stream()
                            .map(OrderItem::getProductId)
                            .toList();
                    LOGGER.error("Stock restoration failed before deleting order {} at product {}",
                            id, item.getProductId(), restoreException);
                    if (!failedReReservations.isEmpty()) {
                        LOGGER.error("Re-reservation failed for order {} at products {}",
                                id, failedProductIds);
                        throw new ProductServiceException(
                                "Stock restoration failed and re-reservation could not be confirmed for products: "
                                        + failedProductIds);
                    }
                    throw new ProductServiceException(
                            "Stock restoration failed; order was not deleted");
                }
            }
        }

        try {
            orderRepository.delete(order);
            orderRepository.flush();
        } catch (RuntimeException persistenceException) {
            if (order.getStatus() != OrderStatus.CANCELLED) {
                List<OrderItem> failedReReservations = reReserveItems(order.getItems());
                List<Long> failedProductIds = failedReReservations.stream()
                        .map(OrderItem::getProductId)
                        .toList();
                LOGGER.error("Order deletion failed for order {} after stock restoration. "
                                + "Re-reservation failed for product IDs: {}",
                        id, failedProductIds, persistenceException);
                if (!failedReReservations.isEmpty()) {
                    throw new ProductServiceException(
                            "Order deletion failed and stock re-reservation could not be confirmed for products: "
                                    + failedProductIds);
                }
                LOGGER.error("Order deletion failed for order {} after stock restoration; "
                                + "stock was re-reserved for all active-order items",
                        id, persistenceException);
                throw persistenceException;
            }
            LOGGER.error("Order deletion failed for order {}", id, persistenceException);
            throw persistenceException;
        }
    }

    private Map<Long, Integer> aggregateQuantities(List<OrderItemRequest> items) {
        Map<Long, Integer> quantities = new LinkedHashMap<>();
        for (OrderItemRequest item : items) {
            try {
                quantities.merge(item.productId(), item.quantity(), Math::addExact);
            } catch (ArithmeticException exception) {
                throw new ValidationException(
                        "Combined quantity for product " + item.productId()
                                + " exceeds the supported maximum");
            }
        }
        return quantities;
    }

    private BigDecimal validateDatabaseDecimal(BigDecimal value, String fieldName) {
        try {
            BigDecimal scaledValue = value.setScale(2, RoundingMode.UNNECESSARY);
            if (scaledValue.precision() > 12) {
                throw new ValidationException(
                        fieldName + " exceeds the maximum supported DECIMAL(12,2) value");
            }
            return scaledValue;
        } catch (ArithmeticException exception) {
            throw new ValidationException(
                    fieldName + " must not have more than two fractional digits");
        }
    }

    private List<Long> compensateReservations(List<Map.Entry<Long, Integer>> reservedItems) {
        List<Long> failed = new ArrayList<>();
        for (int index = reservedItems.size() - 1; index >= 0; index--) {
            Map.Entry<Long, Integer> item = reservedItems.get(index);
            try {
                productClient.restore(item.getKey(), item.getValue());
            } catch (RuntimeException restoreException) {
                failed.add(item.getKey());
                LOGGER.error("Failed to restore reserved stock for product {}", item.getKey(),
                        restoreException);
            }
        }
        return failed;
    }

    private List<OrderItem> reReserveItems(List<OrderItem> restoredItems) {
        List<OrderItem> failed = new ArrayList<>();
        for (int index = restoredItems.size() - 1; index >= 0; index--) {
            OrderItem item = restoredItems.get(index);
            try {
                productClient.reserve(item.getProductId(), item.getQuantity());
            } catch (RuntimeException reserveException) {
                failed.add(item);
                LOGGER.error("Failed to re-reserve stock for product {}", item.getProductId(),
                        reserveException);
            }
        }
        return failed;
    }

    private Long getUserId(Authentication authentication) {
        if (authentication == null || !(authentication.getDetails() instanceof Claims claims)) {
            throw new AccessDeniedException("Authenticated user identity is unavailable");
        }
        Object value = claims.get("userId");
        if (!(value instanceof Number) && !(value instanceof CharSequence)) {
            throw new AccessDeniedException("Authenticated user identity is invalid");
        }
        try {
            long userId = new BigDecimal(value.toString().trim()).longValueExact();
            if (userId <= 0) {
                throw new AccessDeniedException("Authenticated user identity is invalid");
            }
            return userId;
        } catch (NumberFormatException | ArithmeticException exception) {
            throw new AccessDeniedException("Authenticated user identity is invalid");
        }
    }

    private boolean isAdmin(Authentication authentication) {
        return authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch("ROLE_ADMIN"::equals);
    }

    private OrderResponse toResponse(Order order) {
        List<OrderItemResponse> items = order.getItems().stream()
                .map(item -> new OrderItemResponse(
                        item.getProductId(),
                        item.getProductName(),
                        item.getQuantity(),
                        item.getUnitPrice(),
                        item.getTotalPrice()))
                .toList();
        return new OrderResponse(
                order.getId(),
                order.getUserId(),
                order.getTotalPrice(),
                order.getStatus(),
                order.getCreatedAt(),
                items);
    }
}

package com.shopflow.backend.service;

import com.shopflow.backend.TestData;
import com.shopflow.backend.dto.OrderDto;
import com.shopflow.backend.entity.Address;
import com.shopflow.backend.entity.Cart;
import com.shopflow.backend.entity.Order;
import com.shopflow.backend.entity.OrderItem;
import com.shopflow.backend.entity.OrderStatus;
import com.shopflow.backend.entity.Product;
import com.shopflow.backend.entity.Role;
import com.shopflow.backend.entity.User;
import com.shopflow.backend.exception.BusinessException;
import com.shopflow.backend.exception.ForbiddenOperationException;
import com.shopflow.backend.mapper.CommerceMapper;
import com.shopflow.backend.repository.AddressRepository;
import com.shopflow.backend.repository.CartRepository;
import com.shopflow.backend.repository.OrderRepository;
import com.shopflow.backend.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class OrderServiceTest {

    @Mock
    private OrderRepository orderRepository;
    @Mock
    private CartRepository cartRepository;
    @Mock
    private AddressRepository addressRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private CouponService couponService;

    private OrderService service;
    private User customer;
    private User seller;
    private Product product;

    @BeforeEach
    void setUp() {
        PricingService pricing = new PricingService(TestData.props());
        CommerceMapper mapper = new CommerceMapper(pricing, TestData.props());
        service = new OrderService(orderRepository, cartRepository, addressRepository, userRepository,
                pricing, couponService, mapper);

        customer = TestData.user(1L, Role.CUSTOMER);
        seller = TestData.user(2L, Role.SELLER);
        product = TestData.product(10L, seller, "100.00", 5);

        when(userRepository.getReferenceById(1L)).thenReturn(customer);
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> {
            Order o = inv.getArgument(0);
            o.setId(42L);
            return o;
        });
    }

    private void givenCartWithQuantity(int quantity) {
        Cart cart = TestData.cartWith(customer, product, quantity);
        Address address = TestData.address(customer);
        when(cartRepository.findByCustomerId(1L)).thenReturn(Optional.of(cart));
        when(addressRepository.findByIdAndUserId(5L, 1L)).thenReturn(Optional.of(address));
    }

    /** Commande existante avec une ligne de 2 paires. */
    private Order existingOrder(OrderStatus status) {
        Order order = new Order();
        order.setId(7L);
        order.setCustomer(customer);
        order.setStatus(status);
        order.setShippingAddress("12 rue des Lilas");
        order.setTotal(new BigDecimal("205.99"));
        OrderItem item = new OrderItem();
        item.setOrder(order);
        item.setProduct(product);
        item.setVariant(product.getVariants().get(0));
        item.setProductName(product.getName());
        item.setQuantity(2);
        item.setUnitPrice(new BigDecimal("100.00"));
        order.getItems().add(item);
        when(orderRepository.findById(7L)).thenReturn(Optional.of(order));
        return order;
    }

    @Test
    void createOrderDecrementsStockAndNumbersTheOrder() {
        givenCartWithQuantity(2);
        OrderDto dto = service.create(1L, 5L);

        assertThat(product.getVariants().get(0).getExtraStock()).isEqualTo(3);
        assertThat(product.getStock()).isEqualTo(3);
        assertThat(product.getSoldCount()).isEqualTo(2);
        assertThat(dto.getOrderNumber()).matches("ORD-\\d{4}-00042");
        assertThat(dto.getStatus()).isEqualTo(OrderStatus.PENDING);
        assertThat(dto.getSubtotal()).isEqualByComparingTo("200.00");
        assertThat(dto.getShippingCost()).isEqualByComparingTo("0.00");
        assertThat(dto.getTotal()).isEqualByComparingTo("200.00");
    }

    @Test
    void createOrderRejectsInsufficientStock() {
        givenCartWithQuantity(9);
        assertThatThrownBy(() -> service.create(1L, 5L))
                .isInstanceOf(BusinessException.class).hasMessageContaining("Stock insuffisant");
    }

    @Test
    void createOrderRejectsEmptyCart() {
        when(cartRepository.findByCustomerId(1L)).thenReturn(Optional.of(new Cart()));
        assertThatThrownBy(() -> service.create(1L, 5L))
                .isInstanceOf(BusinessException.class).hasMessageContaining("vide");
    }

    @Test
    void cancellingAPaidOrderRestocksAndRefunds() {
        Order order = existingOrder(OrderStatus.PAID);
        product.getVariants().get(0).setExtraStock(3);

        OrderDto dto = service.cancel(7L, 1L);

        assertThat(dto.getStatus()).isEqualTo(OrderStatus.CANCELLED);
        assertThat(order.isRefunded()).isTrue();
        assertThat(product.getVariants().get(0).getExtraStock()).isEqualTo(5);
    }

    @Test
    void cancellingAPendingOrderDoesNotRefund() {
        Order order = existingOrder(OrderStatus.PENDING);
        service.cancel(7L, 1L);
        assertThat(order.isRefunded()).isFalse();
        assertThat(order.getStatus()).isEqualTo(OrderStatus.CANCELLED);
    }

    @Test
    void cannotCancelOnceShipped() {
        existingOrder(OrderStatus.SHIPPED);
        assertThatThrownBy(() -> service.cancel(7L, 1L)).isInstanceOf(BusinessException.class);
    }

    @Test
    void anotherCustomerCannotCancel() {
        existingOrder(OrderStatus.PAID);
        assertThatThrownBy(() -> service.cancel(7L, 99L)).isInstanceOf(ForbiddenOperationException.class);
    }

    @Test
    void sellerCanShipAPaidOrderThroughProcessing() {
        Order order = existingOrder(OrderStatus.PAID);
        OrderDto dto = service.updateStatus(7L, OrderStatus.PROCESSING, seller.getId(), Role.SELLER);
        assertThat(dto.getStatus()).isEqualTo(OrderStatus.PROCESSING);
        assertThat(order.isStatusUnread()).isTrue();
    }

    @Test
    void sellerCannotCancelOrSkipSteps() {
        existingOrder(OrderStatus.PAID);
        assertThatThrownBy(() -> service.updateStatus(7L, OrderStatus.CANCELLED, seller.getId(), Role.SELLER))
                .isInstanceOf(ForbiddenOperationException.class);
        assertThatThrownBy(() -> service.updateStatus(7L, OrderStatus.DELIVERED, seller.getId(), Role.SELLER))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void sellerOfAnotherShopIsRejected() {
        existingOrder(OrderStatus.PAID);
        assertThatThrownBy(() -> service.updateStatus(7L, OrderStatus.PROCESSING, 77L, Role.SELLER))
                .isInstanceOf(ForbiddenOperationException.class);
    }
}

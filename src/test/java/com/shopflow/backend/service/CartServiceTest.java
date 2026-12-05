package com.shopflow.backend.service;

import com.shopflow.backend.TestData;
import com.shopflow.backend.dto.CartDto;
import com.shopflow.backend.entity.Cart;
import com.shopflow.backend.entity.Product;
import com.shopflow.backend.entity.Role;
import com.shopflow.backend.entity.User;
import com.shopflow.backend.exception.BusinessException;
import com.shopflow.backend.mapper.CommerceMapper;
import com.shopflow.backend.repository.CartRepository;
import com.shopflow.backend.repository.ProductRepository;
import com.shopflow.backend.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class CartServiceTest {

    @Mock
    private CartRepository cartRepository;
    @Mock
    private ProductRepository productRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private CouponService couponService;

    private CartService service;
    private User customer;
    private User seller;
    private Product product;

    @BeforeEach
    void setUp() {
        PricingService pricing = new PricingService(TestData.props());
        CommerceMapper mapper = new CommerceMapper(pricing, TestData.props());
        service = new CartService(cartRepository, productRepository, userRepository, couponService, mapper);

        customer = TestData.user(1L, Role.CUSTOMER);
        seller = TestData.user(2L, Role.SELLER);
        product = TestData.product(10L, seller, "50.00", 2);

        Cart empty = new Cart();
        empty.setId(1L);
        empty.setCustomer(customer);
        when(cartRepository.findByCustomerId(1L)).thenReturn(Optional.of(empty));
        when(cartRepository.save(any(Cart.class))).thenAnswer(inv -> inv.getArgument(0));
        when(productRepository.findByIdAndActiveTrue(10L)).thenReturn(Optional.of(product));
    }

    @Test
    void addingWithinStockWorks() {
        CartDto cart = service.addItem(1L, 10L, 100L, 2);
        assertThat(cart.getItems()).hasSize(1);
        assertThat(cart.getItemCount()).isEqualTo(2);
        assertThat(cart.getSubtotal()).isEqualByComparingTo("100.00");
        assertThat(cart.getShippingCost()).isEqualByComparingTo("5.99");
    }

    @Test
    void addingMoreThanStockIsRejected() {
        assertThatThrownBy(() -> service.addItem(1L, 10L, 100L, 3))
                .isInstanceOf(BusinessException.class).hasMessageContaining("Stock insuffisant");
    }

    @Test
    void sizeIsMandatoryWhenProductHasVariants() {
        assertThatThrownBy(() -> service.addItem(1L, 10L, null, 1))
                .isInstanceOf(BusinessException.class).hasMessageContaining("pointure");
    }

    @Test
    void cumulativeQuantityIsCheckedAgainstStock() {
        service.addItem(1L, 10L, 100L, 2);
        assertThatThrownBy(() -> service.addItem(1L, 10L, 100L, 1)).isInstanceOf(BusinessException.class);
    }
}

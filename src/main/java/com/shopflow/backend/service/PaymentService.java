package com.shopflow.backend.service;

import com.shopflow.backend.dto.OrderDto;
import com.shopflow.backend.entity.Order;
import com.shopflow.backend.entity.OrderStatus;
import com.shopflow.backend.exception.BusinessException;
import com.shopflow.backend.exception.ForbiddenOperationException;
import com.shopflow.backend.exception.ResourceNotFoundException;
import com.shopflow.backend.mapper.CommerceMapper;
import com.shopflow.backend.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/** Paiement simule : aucun service bancaire reel, la commande passe simplement de PENDING a PAID. */
@Service
@RequiredArgsConstructor
public class PaymentService {

    private final OrderRepository orderRepository;
    private final CommerceMapper mapper;

    @Transactional
    public OrderDto pay(Long orderId, Long userId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Commande introuvable"));
        if (!order.getCustomer().getId().equals(userId)) {
            throw new ForbiddenOperationException("Cette commande ne vous appartient pas");
        }
        if (order.getStatus() != OrderStatus.PENDING) {
            throw new BusinessException("Seule une commande en attente de paiement peut être payée");
        }
        order.setStatus(OrderStatus.PAID);
        order.setStatusUpdatedAt(LocalDateTime.now());
        order.setStatusUnread(false);
        return mapper.toOrder(order);
    }
}

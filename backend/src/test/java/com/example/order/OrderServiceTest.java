package com.example.order;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    private static final double DELTA = 0.0001;

    @Mock
    private PaymentGateway gateway;

    private OrderService service;

    @BeforeEach
    void setUp() {
        service = new OrderService(gateway);
    }

    @Test
    void successfulCheckoutReturnsPaidAndCorrectTotal() {
        when(gateway.charge("C-1", 60.0)).thenReturn(true);

        Order order = service.checkout("C-1", 2, 30.0);

        assertEquals("PAID", order.getStatus());
        assertEquals(60.0, order.getTotal(), DELTA);
        verify(gateway).charge("C-1", 60.0);
    }

    @Test
    void declinedPaymentReturnsFailed() {
        when(gateway.charge(anyString(), anyDouble())).thenReturn(false);

        Order order = service.checkout("C-1", 2, 30.0);

        assertEquals("FAILED", order.getStatus());
    }

    @Test
    void nullCustomerIdIsRejectedBeforeGateway() {
        assertThrows(IllegalArgumentException.class,
                () -> service.checkout(null, 1, 10.0));
        verifyNoInteractions(gateway);
    }

    @Test
    void blankCustomerIdIsRejectedBeforeGateway() {
        assertThrows(IllegalArgumentException.class,
                () -> service.checkout("  ", 1, 10.0));
        verifyNoInteractions(gateway);
    }

    @Test
    void zeroQuantityIsRejectedBeforeGateway() {
        assertThrows(IllegalArgumentException.class,
                () -> service.checkout("C-1", 0, 10.0));
        verifyNoInteractions(gateway);
    }

    @Test
    void negativeQuantityIsRejectedBeforeGateway() {
        assertThrows(IllegalArgumentException.class,
                () -> service.checkout("C-1", -1, 10.0));
        verifyNoInteractions(gateway);
    }

    @Test
    void zeroUnitPriceIsRejectedBeforeGateway() {
        assertThrows(IllegalArgumentException.class,
                () -> service.checkout("C-1", 1, 0.0));
        verifyNoInteractions(gateway);
    }

    @Test
    void negativeUnitPriceIsRejectedBeforeGateway() {
        assertThrows(IllegalArgumentException.class,
                () -> service.checkout("C-1", 1, -5.0));
        verifyNoInteractions(gateway);
    }

    @Test
    void subtotalOfExactlyOneHundredGetsNoDiscount() {
        when(gateway.charge(anyString(), anyDouble())).thenReturn(true);

        Order order = service.checkout("C-1", 1, 100.0);

        assertEquals(100.0, order.getTotal(), DELTA);
        ArgumentCaptor<Double> amount = ArgumentCaptor.forClass(Double.class);
        verify(gateway).charge(anyString(), amount.capture());
        assertEquals(100.0, amount.getValue(), DELTA);
    }

    @Test
    void subtotalJustAboveOneHundredGetsTenPercentDiscount() {
        when(gateway.charge(anyString(), anyDouble())).thenReturn(true);

        Order order = service.checkout("C-1", 1, 100.01);

        assertEquals(90.009, order.getTotal(), DELTA);
        ArgumentCaptor<Double> amount = ArgumentCaptor.forClass(Double.class);
        verify(gateway).charge(anyString(), amount.capture());
        assertEquals(90.009, amount.getValue(), DELTA);
    }

    @Test
    void createdOrderCanBeFoundById() {
        when(gateway.charge(anyString(), anyDouble())).thenReturn(true);

        Order order = service.checkout("C-1", 2, 30.0);

        assertEquals(order.getId(), service.findById(order.getId()).orElseThrow().getId());
    }
}
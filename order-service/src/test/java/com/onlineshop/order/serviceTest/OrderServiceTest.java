package com.onlineshop.order.serviceTest;

import com.onlineshop.order.client.ProductClient;
import com.onlineshop.order.dto.*;
import com.onlineshop.order.entity.ClientEntity;
import com.onlineshop.order.entity.OrderEntity;
import com.onlineshop.order.entity.OrderLineEntity;
import com.onlineshop.order.enums.OrderStatus;
import com.onlineshop.order.exception.InvalidOrderException;
import com.onlineshop.order.exception.OrderAlreadyCancelledException;
import com.onlineshop.order.mapper.OrderMapper;
import com.onlineshop.order.repository.ClientRepository;
import com.onlineshop.order.repository.OrderRepository;
import com.onlineshop.order.service.OrderLineService;
import com.onlineshop.order.service.OrderService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class OrderServiceTest {

    private static final Long ORDER_ID = 10L;
    private static final Long CLIENT_ID = 20L;

    private static final Long PRODUCT_ID = 1L;
    private static final Long SECOND_PRODUCT_ID = 2L;

    private static final int FIRST_QUANTITY = 2;
    private static final int SECOND_QUANTITY = 3;

    private static final BigDecimal FIRST_PRICE = BigDecimal.valueOf(10.00);
    private static final BigDecimal SECOND_PRICE = BigDecimal.valueOf(5.00);

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private ClientRepository clientRepository;

    @Mock
    private ProductClient productClient;

    @Mock
    private OrderLineService orderLineService;

    @Mock
    private OrderMapper orderMapper;

    @Mock
    private ClientEntity client;

    @InjectMocks
    private OrderService orderService;

    private OrderEntity order;
    private OrderLineEntity firstLine;
    private OrderLineEntity secondLine;
    private OrderDto orderDto;

    @BeforeEach
    public void setUp() {

        order = new OrderEntity(client, OrderStatus.CONFIRMED);
        order.setId(ORDER_ID);

        firstLine = new OrderLineEntity(PRODUCT_ID, FIRST_QUANTITY,FIRST_PRICE );
        secondLine = new OrderLineEntity( SECOND_PRODUCT_ID, SECOND_QUANTITY, SECOND_PRICE  );

        order.addOrderLine(firstLine);
        order.addOrderLine(secondLine);

        orderDto = new OrderDto( ORDER_ID,null,LocalDateTime.now(),OrderStatus.CONFIRMED, BigDecimal.valueOf(35),List.of());
    }

    // --------------------------------------------------
    // CREATE ORDER
    // --------------------------------------------------

    @Test
    public void shouldCreateOrder_whenDataIsValid() {

        CreateOrderLineDto firstLineDto = new CreateOrderLineDto(PRODUCT_ID, FIRST_QUANTITY);

        CreateOrderDto dto = new CreateOrderDto(
                CLIENT_ID,
                List.of(firstLineDto)
        );

        OrderLineEntity preparedLine = new OrderLineEntity(
                PRODUCT_ID,
                FIRST_QUANTITY,
                FIRST_PRICE
        );

        when(clientRepository.requireById(CLIENT_ID)).thenReturn(client);

        when(orderLineService.prepareOrderLine(firstLineDto))
                .thenReturn(preparedLine);

        when(orderRepository.save(any(OrderEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        when(orderMapper.toOrderDto(any(OrderEntity.class)))
                .thenReturn(orderDto);

        OrderDto expected = orderDto;
        OrderDto received = orderService.createOrder(dto);

        assertEquals(
                expected,
                received,
                "Expected order: " + expected + ", but received: " + received
        );

        verify(clientRepository).requireById(CLIENT_ID);
        verify(orderLineService).prepareOrderLine(firstLineDto);
        verify(orderLineService).recalculateTotalAmount(any(OrderEntity.class));

        verify(productClient).decreaseStock(PRODUCT_ID, FIRST_QUANTITY);

        verify(orderRepository).save(any(OrderEntity.class));
        verify(orderRepository).flush();

        verify(orderMapper).toOrderDto(any(OrderEntity.class));
    }

    @Test
    public void shouldThrowException_whenCreateOrderDtoIsNull() {

        InvalidOrderException exception = assertThrows(
                InvalidOrderException.class,
                () -> orderService.createOrder(null)
        );

        String expected = "Client ID is required";
        String received = exception.getMessage();

        assertEquals(
                expected,
                received,
                "Expected message: " + expected + ", but received: " + received
        );

        verifyNoInteractions(clientRepository);
        verifyNoInteractions(orderLineService);
        verifyNoInteractions(productClient);
    }

    @Test
    public void shouldThrowException_whenClientIdIsNull() {

        CreateOrderDto dto = new CreateOrderDto(
                null,
                List.of(new CreateOrderLineDto(PRODUCT_ID, FIRST_QUANTITY))
        );

        InvalidOrderException exception = assertThrows(
                InvalidOrderException.class,
                () -> orderService.createOrder(dto)
        );

        String expected = "Client ID is required";
        String received = exception.getMessage();

        assertEquals(expected, received);

        verifyNoInteractions(clientRepository);
        verifyNoInteractions(orderLineService);
        verifyNoInteractions(productClient);
    }

    @Test
    public void shouldThrowException_whenOrderHasNoLines() {

        CreateOrderDto dto = new CreateOrderDto(
                CLIENT_ID,
                List.of()
        );

        InvalidOrderException exception = assertThrows(
                InvalidOrderException.class,
                () -> orderService.createOrder(dto)
        );

        String expected = "An order must contain at least one line";
        String received = exception.getMessage();

        assertEquals(expected, received);

        verifyNoInteractions(clientRepository);
        verifyNoInteractions(orderLineService);
        verifyNoInteractions(productClient);
    }

    @Test
    public void shouldRestorePreviouslyReservedStock_whenSecondReservationFails() {

        CreateOrderLineDto firstDto =
                new CreateOrderLineDto(PRODUCT_ID, FIRST_QUANTITY);

        CreateOrderLineDto secondDto =
                new CreateOrderLineDto(SECOND_PRODUCT_ID, SECOND_QUANTITY);

        CreateOrderDto dto = new CreateOrderDto(
                CLIENT_ID,
                List.of(firstDto, secondDto)
        );

        when(clientRepository.requireById(CLIENT_ID)).thenReturn(client);

        when(orderLineService.prepareOrderLine(firstDto))
                .thenReturn(firstLine);

        when(orderLineService.prepareOrderLine(secondDto))
                .thenReturn(secondLine);

        doThrow(new RuntimeException("Stock error"))
                .when(productClient)
                .decreaseStock(SECOND_PRODUCT_ID, SECOND_QUANTITY);

        assertThrows(
                RuntimeException.class,
                () -> orderService.createOrder(dto)
        );

        verify(productClient).decreaseStock(PRODUCT_ID, FIRST_QUANTITY);
        verify(productClient).decreaseStock(SECOND_PRODUCT_ID, SECOND_QUANTITY);

        verify(orderLineService).restoreStockAfterFailure(firstLine);
        verify(orderLineService, never()).restoreStockAfterFailure(secondLine);

        verify(orderRepository, never()).save(any(OrderEntity.class));
    }

    @Test
    public void shouldRestoreAllReservedStock_whenSavingOrderFails() {

        CreateOrderLineDto firstDto =
                new CreateOrderLineDto(PRODUCT_ID, FIRST_QUANTITY);

        CreateOrderLineDto secondDto =
                new CreateOrderLineDto(SECOND_PRODUCT_ID, SECOND_QUANTITY);

        CreateOrderDto dto = new CreateOrderDto(
                CLIENT_ID,
                List.of(firstDto, secondDto)
        );

        when(clientRepository.requireById(CLIENT_ID)).thenReturn(client);

        when(orderLineService.prepareOrderLine(firstDto))
                .thenReturn(firstLine);

        when(orderLineService.prepareOrderLine(secondDto))
                .thenReturn(secondLine);

        doThrow(new RuntimeException("Database error"))
                .when(orderRepository).flush();

        assertThrows(
                RuntimeException.class,
                () -> orderService.createOrder(dto)
        );

        verify(orderLineService).restoreStockAfterFailure(firstLine);
        verify(orderLineService).restoreStockAfterFailure(secondLine);

        verify(orderRepository).save(any(OrderEntity.class));
        verify(orderRepository).flush();
    }

    // --------------------------------------------------
    // UPDATE ORDER
    // --------------------------------------------------

    @Test
    public void shouldUpdateOrder_whenClientIsValid() {

        when(orderRepository.requireById(ORDER_ID)).thenReturn(order);
        when(clientRepository.requireById(CLIENT_ID)).thenReturn(client);
        when(orderRepository.save(order)).thenReturn(order);
        when(orderMapper.toOrderDto(order)).thenReturn(orderDto);

        OrderDto expected = orderDto;
        OrderDto received = orderService.updateOrder(ORDER_ID, CLIENT_ID);

        assertEquals(
                expected,
                received,
                "Expected order: " + expected + ", but received: " + received
        );

        verify(orderRepository).requireById(ORDER_ID);
        verify(clientRepository).requireById(CLIENT_ID);
        verify(orderRepository).save(order);
        verify(orderMapper).toOrderDto(order);
    }

    @Test
    public void shouldThrowException_whenUpdatingWithNullClientId() {

        InvalidOrderException exception = assertThrows(
                InvalidOrderException.class,
                () -> orderService.updateOrder(ORDER_ID, null)
        );

        String expected = "Client ID is required";
        String received = exception.getMessage();

        assertEquals(expected, received);

        verifyNoInteractions(orderRepository);
        verifyNoInteractions(clientRepository);
    }

    @Test
    public void shouldThrowException_whenUpdatingCancelledOrder() {

        order.setStatus(OrderStatus.CANCELLED);

        when(orderRepository.requireById(ORDER_ID)).thenReturn(order);

        InvalidOrderException exception = assertThrows(
                InvalidOrderException.class,
                () -> orderService.updateOrder(ORDER_ID, CLIENT_ID)
        );

        String expected = "A cancelled order cannot be updated";
        String received = exception.getMessage();

        assertEquals(expected, received);

        verify(orderRepository).requireById(ORDER_ID);
        verifyNoInteractions(clientRepository);
        verify(orderRepository, never()).save(order);
    }

    // --------------------------------------------------
    // DELETE ORDER
    // --------------------------------------------------

    @Test
    public void shouldDeleteOrder_whenOrderIsCancelled() {

        order.setStatus(OrderStatus.CANCELLED);

        when(orderRepository.requireById(ORDER_ID)).thenReturn(order);

        orderService.deleteOrder(ORDER_ID);

        verify(orderRepository).requireById(ORDER_ID);
        verify(orderRepository).delete(order);
    }

    @Test
    public void shouldThrowException_whenDeletingConfirmedOrder() {

        order.setStatus(OrderStatus.CONFIRMED);

        when(orderRepository.requireById(ORDER_ID)).thenReturn(order);

        InvalidOrderException exception = assertThrows(
                InvalidOrderException.class,
                () -> orderService.deleteOrder(ORDER_ID)
        );

        String expected = "Cancel the order before deleting it";
        String received = exception.getMessage();

        assertEquals(expected, received);

        verify(orderRepository, never()).delete(order);
    }

    @Test
    public void shouldThrowException_whenDeletingPendingOrder() {

        order.setStatus(OrderStatus.PENDING);

        when(orderRepository.requireById(ORDER_ID)).thenReturn(order);

        assertThrows(
                InvalidOrderException.class,
                () -> orderService.deleteOrder(ORDER_ID)
        );

        verify(orderRepository, never()).delete(order);
    }

    // --------------------------------------------------
    // CANCEL ORDER
    // --------------------------------------------------

    @Test
    public void shouldCancelOrder_whenOrderIsConfirmed() {

        when(orderRepository.requireById(ORDER_ID)).thenReturn(order);
        when(orderRepository.save(order)).thenReturn(order);
        when(orderMapper.toOrderDto(order)).thenReturn(orderDto);

        OrderDto expected = orderDto;
        OrderDto received = orderService.cancelOrder(ORDER_ID);

        assertEquals(  expected, received,"Expected order: " + expected + ", but received: " + received);

        OrderStatus expectedStatus = OrderStatus.CANCELLED;
        OrderStatus receivedStatus = order.getStatus();

        assertEquals(
                expectedStatus,
                receivedStatus,
                "Expected status: " + expectedStatus
                        + ", but received: " + receivedStatus
        );

        verify(productClient).increaseStock(PRODUCT_ID, FIRST_QUANTITY);
        verify(productClient).increaseStock(SECOND_PRODUCT_ID, SECOND_QUANTITY);

        verify(orderRepository).save(order);
        verify(orderRepository).flush();
        verify(orderMapper).toOrderDto(order);
    }

    @Test
    public void shouldThrowException_whenOrderIsAlreadyCancelled() {

        order.setStatus(OrderStatus.CANCELLED);
        when(orderRepository.requireById(ORDER_ID)).thenReturn(order);

        assertThrows(
                OrderAlreadyCancelledException.class,
                () -> orderService.cancelOrder(ORDER_ID)
        );

        verifyNoInteractions(productClient);
        verify(orderRepository, never()).save(order);
    }

    @Test
    public void shouldThrowException_whenCancellingPendingOrder() {

        order.setStatus(OrderStatus.PENDING)
        when(orderRepository.requireById(ORDER_ID)).thenReturn(order);

        InvalidOrderException exception = assertThrows(
                InvalidOrderException.class,
                () -> orderService.cancelOrder(ORDER_ID)
        );

        String expected = "Only a confirmed order can be cancelled";
        String received = exception.getMessage();

        assertEquals(expected, received);

        verifyNoInteractions(productClient);
        verify(orderRepository, never()).save(order);
    }

    @Test
    public void shouldReservePreviouslyRestoredStock_whenSecondStockReturnFails() {

        doThrow(new RuntimeException("Stock error"))
                .when(productClient)
                .increaseStock(SECOND_PRODUCT_ID, SECOND_QUANTITY);

        when(orderRepository.requireById(ORDER_ID)).thenReturn(order);

        assertThrows( RuntimeException.class, () -> orderService.cancelOrder(ORDER_ID));

        verify(productClient).increaseStock(PRODUCT_ID, FIRST_QUANTITY);
        verify(productClient).increaseStock(SECOND_PRODUCT_ID, SECOND_QUANTITY);

        verify(orderLineService).reserveStockAfterFailure(firstLine);
        verify(orderLineService, never()).reserveStockAfterFailure(secondLine);

        verify(orderRepository, never()).save(order);
    }

    @Test
    public void shouldReserveAllRestoredStock_whenCancellationFlushFails() {

        when(orderRepository.requireById(ORDER_ID)).thenReturn(order);

        doThrow(new RuntimeException("Database error")).when(orderRepository).flush();

        assertThrows( RuntimeException.class,() -> orderService.cancelOrder(ORDER_ID));

        verify(productClient).increaseStock(PRODUCT_ID, FIRST_QUANTITY);
        verify(productClient).increaseStock(SECOND_PRODUCT_ID, SECOND_QUANTITY);

        verify(orderLineService).reserveStockAfterFailure(firstLine);
        verify(orderLineService).reserveStockAfterFailure(secondLine);
    }

    // --------------------------------------------------
    // GET ORDER BY ID
    // --------------------------------------------------

    @Test
    public void shouldReturnOrderById_whenOrderExists() {

        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(order));

        when(orderMapper.toOrderDto(order)).thenReturn(orderDto);

        Optional<OrderDto> expected = Optional.of(orderDto);
        Optional<OrderDto> received = orderService.getOrderById(ORDER_ID);

        assertEquals(  expected, received,"Expected order: " + expected + ", but received: " + received);

        verify(orderRepository).findById(ORDER_ID);
        verify(orderMapper).toOrderDto(order);
    }

    @Test
    public void shouldReturnEmptyOptional_whenOrderDoesNotExist() {

        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.empty());

        Optional<OrderDto> expected = Optional.empty();
        Optional<OrderDto> received = orderService.getOrderById(ORDER_ID);

        assertEquals(  expected, received,"Expected an empty Optional, but received: " + received);

        verify(orderRepository).findById(ORDER_ID);
        verifyNoInteractions(orderMapper);
    }

    // --------------------------------------------------
    // GET ALL ORDERS
    // --------------------------------------------------

    @Test
    public void shouldReturnAllOrders() {

        List<OrderEntity> orders = List.of(order);

        when(orderRepository.findAll()).thenReturn(orders);
        when(orderMapper.toOrderDto(order)).thenReturn(orderDto);

        List<OrderDto> expected = List.of(orderDto);
        List<OrderDto> received = orderService.getAllOrders();

        assertEquals( expected, received,"Expected orders: " + expected + ", but received: " + received);

        verify(orderRepository).findAll();
        verify(orderMapper).toOrderDto(order);
    }

    @Test
    public void shouldReturnEmptyList_whenNoOrdersExist() {

        when(orderRepository.findAll()).thenReturn(List.of());

        List<OrderDto> expected = List.of();
        List<OrderDto> received = orderService.getAllOrders();

        assertEquals(  expected, received,"Expected an empty list, but received: " + received);

        verify(orderRepository).findAll();
        verifyNoInteractions(orderMapper);
    }

    // --------------------------------------------------
    // GET ORDERS BY CLIENT
    // --------------------------------------------------

    @Test
    public void shouldReturnOrdersByClient() {

        when(clientRepository.requireById(CLIENT_ID)).thenReturn(client);

        when(orderRepository.findByClientId(CLIENT_ID)).thenReturn(List.of(order));

        when(orderMapper.toOrderDto(order)).thenReturn(orderDto);

        List<OrderDto> expected = List.of(orderDto);
        List<OrderDto> received = orderService.getOrdersByClient(CLIENT_ID);

        assertEquals(  expected, received,"Expected orders: " + expected + ", but received: " + received);

        verify(clientRepository).requireById(CLIENT_ID);
        verify(orderRepository).findByClientId(CLIENT_ID);
        verify(orderMapper).toOrderDto(order);
    }

    @Test
    public void shouldReturnEmptyList_whenClientHasNoOrders() {

        when(clientRepository.requireById(CLIENT_ID)).thenReturn(client);

        when(orderRepository.findByClientId(CLIENT_ID)).thenReturn(List.of());

        List<OrderDto> expected = List.of();
        List<OrderDto> received = orderService.getOrdersByClient(CLIENT_ID);

        assertEquals(  expected, received,"Expected an empty list, but received: " + received);

        verify(clientRepository).requireById(CLIENT_ID);
        verify(orderRepository).findByClientId(CLIENT_ID);
        verifyNoInteractions(orderMapper);
    }
}

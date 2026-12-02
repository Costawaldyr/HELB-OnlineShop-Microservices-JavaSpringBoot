package com.onlineshop.order.serviceTest;


import com.onlineshop.order.client.ProductClient;
import com.onlineshop.order.dto.CreateOrderLineDto;
import com.onlineshop.order.dto.OrderLineDto;
import com.onlineshop.order.dto.ProductResponse;
import com.onlineshop.order.entity.OrderEntity;
import com.onlineshop.order.entity.OrderLineEntity;
import com.onlineshop.order.enums.OrderStatus;
import com.onlineshop.order.exception.InvalidOrderException;
import com.onlineshop.order.exception.OrderLineNotFoundException;
import com.onlineshop.order.mapper.OrderMapper;
import com.onlineshop.order.repository.OrderLineRepository;
import com.onlineshop.order.repository.OrderRepository;
import com.onlineshop.order.service.OrderLineService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class OrderLineServiceTest {

    private static final Long ORDER_ID = 10L;
    private static final Long LINE_ID = 100L;
    private static final Long PRODUCT_ID = 1L;
    private static final Long SECOND_PRODUCT_ID = 2L;
    private static final int FIRST_QUANTITY = 2;
    private static final int SECOND_QUANTITY = 3;
    private static final BigDecimal FIRST_PRICE = BigDecimal.valueOf(10.00);
    private static final BigDecimal SECOND_PRICE = BigDecimal.valueOf(5.00);
    private static final BigDecimal EXPECTED_TOTAL_AMOUNT = BigDecimal.valueOf(35.00);

    @Mock
    private OrderLineRepository orderLineRepository;
    @Mock
    private OrderRepository orderRepository;
    @Mock
    private ProductClient productClient;
    @Mock
    private OrderMapper orderMapper;

    @InjectMocks
    private OrderLineService orderLineService;

    private OrderEntity order;
    private OrderLineEntity orderLineEntity;
    private OrderLineDto orderLineDto;

    @BeforeEach
    public void setUp() {
        order = new OrderEntity();
        order.setStatus(OrderStatus.CONFIRMED);

        orderLineEntity = new OrderLineEntity();
        orderLineEntity.setId(PRODUCT_ID);
        orderLineEntity.setQuantity(FIRST_QUANTITY);

        orderLineDto = new OrderLineDto(LINE_ID,PRODUCT_ID, FIRST_QUANTITY,FIRST_PRICE);
    }

    @Test
    public void shouldRecalculateTotalAmount_whenOrderContainsMultipleLines() {

        OrderEntity order = new OrderEntity();

        OrderLineEntity firstLine = new OrderLineEntity(PRODUCT_ID, FIRST_QUANTITY, FIRST_PRICE);
        OrderLineEntity secondLine = new OrderLineEntity(SECOND_PRODUCT_ID, SECOND_QUANTITY, SECOND_PRICE);
        order.addOrderLine(firstLine);
        order.addOrderLine(secondLine);

        orderLineService.recalculateTotalAmount(order);

        BigDecimal expected = EXPECTED_TOTAL_AMOUNT;
        BigDecimal received = order.getTotalAmount();

        assertEquals(expected, received, "Expected total amount: " + expected + ", but received: " + received);
    }

    @Test
    public void shouldReturnAllOrderLines() {

        List<OrderLineEntity> orderLines = List.of(orderLineEntity);
        List<OrderLineDto> expected = List.of(orderLineDto);

        when(orderLineRepository.findAll()).thenReturn(orderLines);
        when(orderMapper.toOrderLineDto(orderLineEntity)).thenReturn(orderLineDto);

        List<OrderLineDto> received = orderLineService.getAllOrderLines();

        assertEquals(expected, received, "Expected order lines: " + expected + ", but received: " + received);

        verify(orderLineRepository).findAll();
        verify(orderMapper).toOrderLineDto(orderLineEntity);
    }

    @Test
    public void shouldReturnEmptyList_whenNoOrderLinesExist() {

        when(orderLineRepository.findAll()).thenReturn(List.of());

        List<OrderLineDto> expected = List.of();
        List<OrderLineDto> received = orderLineService.getAllOrderLines();

        assertEquals( expected,  received,"Expected an empty list, but received: " + received);

        verify(orderLineRepository).findAll();
        verifyNoInteractions(orderMapper);
    }

    @Test
    public void shouldReturnOrderLineById_whenOrderLineExists() {

        when(orderLineRepository.findByIdAndOrderId(LINE_ID, ORDER_ID)).thenReturn(Optional.of(orderLineEntity));

        when(orderMapper.toOrderLineDto(orderLineEntity)).thenReturn(orderLineDto);

        Optional<OrderLineDto> expected = Optional.of(orderLineDto);
        Optional<OrderLineDto> received =orderLineService.getOrderLineById(ORDER_ID, LINE_ID);

        assertEquals( expected,received,"Expected order line: " + expected + ", but received: " + received );

        verify(orderLineRepository).findByIdAndOrderId(LINE_ID, ORDER_ID);
        verify(orderMapper).toOrderLineDto(orderLineEntity);
    }

    @Test
    public void shouldReturnEmptyOptional_whenOrderLineDoesNotExist() {

        when(orderLineRepository.findByIdAndOrderId(LINE_ID, ORDER_ID)).thenReturn(Optional.empty());

        Optional<OrderLineDto> expected = Optional.empty();
        Optional<OrderLineDto> received = orderLineService.getOrderLineById(ORDER_ID, LINE_ID);

        assertEquals( expected,received,"Expected an empty Optional, but received: " + received );

        verify(orderLineRepository).findByIdAndOrderId(LINE_ID, ORDER_ID);
        verifyNoInteractions(orderMapper);
    }

    // --------------------------------------------------
    // GET LINES BY ORDER ID
    // --------------------------------------------------

    @Test
    public void shouldReturnLinesByOrderId() {

        when(orderRepository.requireById(ORDER_ID)).thenReturn(order);

        when(orderLineRepository.findByOrderId(ORDER_ID)).thenReturn(List.of(orderLineEntity));

        when(orderMapper.toOrderLineDto(orderLineEntity)).thenReturn(orderLineDto);

        List<OrderLineDto> expected = List.of(orderLineDto);
        List<OrderLineDto> received =
                orderLineService.getLinesByOrderId(ORDER_ID);

        assertEquals(
                expected,
                received,
                "Expected order lines: " + expected + ", but received: " + received
        );

        verify(orderRepository).requireById(ORDER_ID);
        verify(orderLineRepository).findByOrderId(ORDER_ID);
        verify(orderMapper).toOrderLineDto(orderLineEntity);
    }

    @Test
    public void shouldReturnEmptyList_whenOrderHasNoLines() {

        when(orderRepository.requireById(ORDER_ID)).thenReturn(order);
        when(orderLineRepository.findByOrderId(ORDER_ID)).thenReturn(List.of());

        List<OrderLineDto> expected = List.of();
        List<OrderLineDto> received =
                orderLineService.getLinesByOrderId(ORDER_ID);

        assertEquals(
                expected,
                received,
                "Expected an empty list, but received: " + received
        );

        verify(orderRepository).requireById(ORDER_ID);
        verify(orderLineRepository).findByOrderId(ORDER_ID);
        verifyNoInteractions(orderMapper);
    }

    // --------------------------------------------------
    // PREPARE ORDER LINE
    // --------------------------------------------------

    @Test
    public void shouldPrepareOrderLine_whenProductIsValid() {

        CreateOrderLineDto dto = new CreateOrderLineDto(PRODUCT_ID, FIRST_QUANTITY);

        ProductResponse product = new ProductResponse(  PRODUCT_ID, "Laptop",FIRST_PRICE,20 );

        when(productClient.getProduct(PRODUCT_ID)).thenReturn(product);

        OrderLineEntity received = orderLineService.prepareOrderLine(dto);

        Long expectedProductId = PRODUCT_ID;
        Long receivedProductId = received.getProductId();

        assertEquals( expectedProductId,receivedProductId,"Expected product ID: " + expectedProductId  + ", but received: " + receivedProductId );

        int expectedQuantity = FIRST_QUANTITY;
        int receivedQuantity = received.getQuantity();

        assertEquals( expectedQuantity,receivedQuantity,"Expected quantity: " + expectedQuantity  + ", but received: " + receivedQuantity );

        BigDecimal expectedPrice = FIRST_PRICE;
        BigDecimal receivedPrice = received.getUnitPrice();

        assertEquals( expectedPrice,receivedPrice,"Expected price: " + expectedPrice  + ", but received: " + receivedPrice );

        verify(productClient).getProduct(PRODUCT_ID);
    }

    @Test
    public void shouldThrowException_whenCreateOrderLineDtoIsNull() {

        InvalidOrderException exception = assertThrows( InvalidOrderException.class,() -> orderLineService.prepareOrderLine(null) );

        String expected = "Product ID is required";
        String received = exception.getMessage();

        assertEquals( expected,received,"Expected message: " + expected  + ", but received: " + received );

        verifyNoInteractions(productClient);
    }

    @Test
    public void shouldThrowException_whenProductIdIsNull() {

        CreateOrderLineDto dto = new CreateOrderLineDto(null, FIRST_QUANTITY);

        InvalidOrderException exception = assertThrows( InvalidOrderException.class,() -> orderLineService.prepareOrderLine(dto) );

        String expected = "Product ID is required";
        String received = exception.getMessage();

        assertEquals( expected,received,"Expected message: " + expected  + ", but received: " + received );

        verifyNoInteractions(productClient);
    }

    @Test
    public void shouldThrowException_whenQuantityIsInvalid() {

        CreateOrderLineDto dto = new CreateOrderLineDto(PRODUCT_ID, 0);

        InvalidOrderException exception = assertThrows( InvalidOrderException.class,() -> orderLineService.prepareOrderLine(dto) );

        String expected = "Quantity must be at least one";
        String received = exception.getMessage();

        assertEquals( expected,received,"Expected message: " + expected  + ", but received: " + received );

        verifyNoInteractions(productClient);
    }

    @Test
    public void shouldThrowException_whenProductDoesNotExist() {

        CreateOrderLineDto dto =
                new CreateOrderLineDto(PRODUCT_ID, FIRST_QUANTITY);

        when(productClient.getProduct(PRODUCT_ID)).thenReturn(null);

        InvalidOrderException exception = assertThrows( InvalidOrderException.class,() -> orderLineService.prepareOrderLine(dto) );

        String expected = "The catalogue did not return a product price";
        String received = exception.getMessage();

        assertEquals( expected,received,"Expected message: " + expected  + ", but received: " + received );

        verify(productClient).getProduct(PRODUCT_ID);
    }

    @Test
    public void shouldThrowException_whenProductPriceIsNull() {

        CreateOrderLineDto dto = new CreateOrderLineDto(PRODUCT_ID, FIRST_QUANTITY);

        ProductResponse product = new ProductResponse(PRODUCT_ID, "Laptop", null, 20);

        when(productClient.getProduct(PRODUCT_ID)).thenReturn(product);

        InvalidOrderException exception = assertThrows( InvalidOrderException.class,() -> orderLineService.prepareOrderLine(dto) );

        String expected = "The catalogue did not return a product price";
        String received = exception.getMessage();

        assertEquals( expected,received,"Expected message: " + expected  + ", but received: " + received );
    }

    @Test
    public void shouldThrowException_whenProductPriceIsNegative() {

        CreateOrderLineDto dto = new CreateOrderLineDto(PRODUCT_ID, FIRST_QUANTITY);

        ProductResponse product = new ProductResponse( PRODUCT_ID, "Laptop", BigDecimal.valueOf(-10),20);

        when(productClient.getProduct(PRODUCT_ID)).thenReturn(product);

        InvalidOrderException exception = assertThrows( InvalidOrderException.class,() -> orderLineService.prepareOrderLine(dto) );

        String expected = "The catalogue returned a negative price";
        String received = exception.getMessage();

        assertEquals(expected, received,"Expected message: " + expected  + ", but received: " + received );
    }



    @Test
    public void shouldSetTotalAmountToZero_whenOrderHasNoLines() {

        OrderEntity testOrder = new OrderEntity();

        orderLineService.recalculateTotalAmount(testOrder);

        BigDecimal expected = BigDecimal.ZERO;
        BigDecimal received = testOrder.getTotalAmount();

        assertEquals(  expected, received,"Expected total amount: " + expected + ", but received: " + received );
    }

    // --------------------------------------------------
    // CREATE ORDER LINE
    // --------------------------------------------------

    @Test
    public void shouldCreateOrderLine_whenOrderIsConfirmed() {

        CreateOrderLineDto dto =
                new CreateOrderLineDto(PRODUCT_ID, FIRST_QUANTITY);

        ProductResponse product = new ProductResponse( PRODUCT_ID, "Laptop", FIRST_PRICE,20);

        when(orderRepository.requireById(ORDER_ID)).thenReturn(order);
        when(productClient.getProduct(PRODUCT_ID)).thenReturn(product);
        when(orderMapper.toOrderLineDto( org.mockito.ArgumentMatchers.any(OrderLineEntity.class) )).thenReturn(orderLineDto);

        OrderLineDto expected = orderLineDto;
        OrderLineDto received = orderLineService.createOrderLine(ORDER_ID, dto);

        assertEquals( expected, received, "Expected order line: " + expected + ", but received: " + received );

        BigDecimal expectedTotal = FIRST_PRICE.multiply(BigDecimal.valueOf(FIRST_QUANTITY));

        BigDecimal receivedTotal = order.getTotalAmount();

        assertEquals( expectedTotal, receivedTotal,"Expected total amount: " + expectedTotal + ", but received: " + receivedTotal );

        verify(productClient).decreaseStock(PRODUCT_ID, FIRST_QUANTITY);
        verify(orderRepository).save(order);
        verify(orderRepository).flush();
    }

    @Test
    public void shouldThrowException_whenCreatingLineForUnconfirmedOrder() {

        order.setStatus(OrderStatus.PENDING);

        CreateOrderLineDto dto =  new CreateOrderLineDto(PRODUCT_ID, FIRST_QUANTITY);

        when(orderRepository.requireById(ORDER_ID)).thenReturn(order);

        InvalidOrderException exception = assertThrows(  InvalidOrderException.class,
                () -> orderLineService.createOrderLine(ORDER_ID, dto)
        );

        String expected = "Only confirmed orders can have their lines changed";

        String received = exception.getMessage();

        assertEquals(expected, received,"Expected exception message: " + expected + ", but received: " + received);

        verifyNoInteractions(productClient);
        verify(orderRepository, never()).save(order);
    }

    @Test
    public void shouldRestoreStock_whenCreatingOrderLineFailsDuringFlush() {

        CreateOrderLineDto dto = new CreateOrderLineDto(PRODUCT_ID, FIRST_QUANTITY);

        ProductResponse product = new ProductResponse(  PRODUCT_ID,"Laptop",  FIRST_PRICE,20 );

        when(orderRepository.requireById(ORDER_ID)).thenReturn(order);
        when(productClient.getProduct(PRODUCT_ID)).thenReturn(product);

        doThrow(new RuntimeException("Database error")) .when(orderRepository).flush();

        assertThrows(RuntimeException.class,
                () -> orderLineService.createOrderLine(ORDER_ID, dto)
        );

        verify(productClient).decreaseStock(PRODUCT_ID, FIRST_QUANTITY);
        verify(productClient).increaseStock(PRODUCT_ID, FIRST_QUANTITY);
    }

    // --------------------------------------------------
    // UPDATE ORDER LINE
    // --------------------------------------------------

    @Test
    public void shouldIncreaseQuantity_whenNewQuantityIsGreater() {

        when(orderRepository.requireById(ORDER_ID)).thenReturn(order);

        when(orderLineRepository.findByIdAndOrderId(LINE_ID, ORDER_ID)).thenReturn(Optional.of(orderLineEntity));
        when(orderMapper.toOrderLineDto(orderLineEntity)).thenReturn(orderLineDto);

        int newQuantity = 5;

        OrderLineDto expected = orderLineDto;
        OrderLineDto received = orderLineService.updateOrderLine(ORDER_ID, LINE_ID, newQuantity);

        assertEquals(expected, received,"Expected order line DTO: " + expected + ", but received: " + received);

        int expectedQuantity = newQuantity;
        int receivedQuantity = orderLineEntity.getQuantity();

        assertEquals(expectedQuantity, receivedQuantity);

        verify(productClient).decreaseStock(PRODUCT_ID, 3);
        verify(orderRepository).save(order);
        verify(orderRepository).flush();
    }

    @Test
    public void shouldDecreaseQuantity_whenNewQuantityIsSmaller() {

        when(orderRepository.requireById(ORDER_ID)).thenReturn(order);

        when(orderLineRepository.findByIdAndOrderId(LINE_ID, ORDER_ID)).thenReturn(Optional.of(orderLineEntity));

        when(orderMapper.toOrderLineDto(orderLineEntity)).thenReturn(orderLineDto);

        int newQuantity = 1;

        OrderLineDto received = orderLineService.updateOrderLine(ORDER_ID, LINE_ID, newQuantity);

        int expectedQuantity = newQuantity;
        int receivedQuantity = orderLineEntity.getQuantity();

        assertEquals(expectedQuantity, receivedQuantity,"Expected quantity: " + expectedQuantity + ", but received: " + receivedQuantity);

        verify(productClient).increaseStock(PRODUCT_ID, 1);
        verify(orderRepository).save(order);
        verify(orderRepository).flush();
    }

    @Test
    public void shouldNotChangeStock_whenQuantityRemainsTheSame() {

        when(orderRepository.requireById(ORDER_ID)).thenReturn(order);
        when(orderLineRepository.findByIdAndOrderId(LINE_ID, ORDER_ID)).thenReturn(Optional.of(orderLineEntity));
        when(orderMapper.toOrderLineDto(orderLineEntity)).thenReturn(orderLineDto);

        OrderLineDto expected = orderLineDto;
        OrderLineDto received = orderLineService.updateOrderLine( ORDER_ID,LINE_ID, FIRST_QUANTITY );

        assertEquals(expected, received);

        verifyNoInteractions(productClient);
        verify(orderRepository, never()).save(order);
        verify(orderRepository, never()).flush();
    }

    @Test
    public void shouldThrowException_whenUpdatingWithInvalidQuantity() {

        InvalidOrderException exception = assertThrows(
                InvalidOrderException.class,
                () -> orderLineService.updateOrderLine(ORDER_ID, LINE_ID, 0)
        );

        String expected = "Quantity must be at least one";
        String received = exception.getMessage();

        assertEquals(expected, received, "Expected exception message: " + expected + ", but received: " + received);

        verifyNoInteractions(orderRepository);
        verifyNoInteractions(orderLineRepository);
        verifyNoInteractions(productClient);
    }

    @Test
    public void shouldThrowException_whenUpdatingNonExistingLine() {

        when(orderRepository.requireById(ORDER_ID)).thenReturn(order);

        when(orderLineRepository.findByIdAndOrderId(LINE_ID, ORDER_ID)) .thenReturn(Optional.empty());

        assertThrows(OrderLineNotFoundException.class,  () -> orderLineService.updateOrderLine(ORDER_ID, LINE_ID, 5) );

        verifyNoInteractions(productClient);
    }

    @Test
    public void shouldThrowException_whenUpdatingLineOfUnconfirmedOrder() {

        order.setStatus(OrderStatus.PENDING);

        when(orderRepository.requireById(ORDER_ID)).thenReturn(order);

        assertThrows(
                InvalidOrderException.class,
                () -> orderLineService.updateOrderLine(ORDER_ID, LINE_ID, 5)
        );

        verifyNoInteractions(orderLineRepository);
        verifyNoInteractions(productClient);
    }

    @Test
    public void shouldUndoStockChange_whenUpdatingOrderLineFailsDuringFlush() {

        when(orderRepository.requireById(ORDER_ID)).thenReturn(order);

        when(orderLineRepository.findByIdAndOrderId(LINE_ID, ORDER_ID)).thenReturn(Optional.of(orderLineEntity));

        doThrow(new RuntimeException("Database error")).when(orderRepository).flush();

        assertThrows(
                RuntimeException.class,
                () -> orderLineService.updateOrderLine(ORDER_ID, LINE_ID, 5)
        );

        verify(productClient).decreaseStock(PRODUCT_ID, 3);
        verify(productClient).increaseStock(PRODUCT_ID, 3);
    }

    // --------------------------------------------------
    // DELETE ORDER LINE
    // --------------------------------------------------

    @Test
    public void shouldDeleteOrderLine_whenOrderContainsMultipleLines() {

        OrderLineEntity secondLine = new OrderLineEntity( SECOND_PRODUCT_ID, SECOND_QUANTITY, SECOND_PRICE );

        order.addOrderLine(secondLine);

        when(orderRepository.requireById(ORDER_ID)).thenReturn(order);
        when(orderLineRepository.findByIdAndOrderId(LINE_ID, ORDER_ID)).thenReturn(Optional.of(orderLineEntity));

        orderLineService.deleteOrderLine(ORDER_ID, LINE_ID);

        int expectedSize = 1;
        int receivedSize = order.getOrderLineList().size();

        assertEquals(
                expectedSize,
                receivedSize,
                "Expected line count: " + expectedSize
                        + ", but received: " + receivedSize
        );

        verify(productClient).increaseStock(PRODUCT_ID, FIRST_QUANTITY);
        verify(orderRepository).save(order);
        verify(orderRepository).flush();
    }

    @Test
    public void shouldThrowException_whenDeletingLastOrderLine() {

        when(orderRepository.requireById(ORDER_ID)).thenReturn(order);

        when(orderLineRepository.findByIdAndOrderId(LINE_ID, ORDER_ID)) .thenReturn(Optional.of(orderLineEntity));

        InvalidOrderException exception = assertThrows(
                InvalidOrderException.class,
                () -> orderLineService.deleteOrderLine(ORDER_ID, LINE_ID)
        );

        String expected = "Cancel the order instead of deleting its last line";

        String received = exception.getMessage();

        assertEquals(expected, received, "Expected exception message: " + expected + ", but received: " + received);

        verifyNoInteractions(productClient);
        verify(orderRepository, never()).save(order);
    }

    @Test
    public void shouldThrowException_whenDeletingNonExistingLine() {

        when(orderRepository.requireById(ORDER_ID)).thenReturn(order);

        when(orderLineRepository.findByIdAndOrderId(LINE_ID, ORDER_ID)).thenReturn(Optional.empty());

        assertThrows(
                OrderLineNotFoundException.class,
                () -> orderLineService.deleteOrderLine(ORDER_ID, LINE_ID)
        );

        verifyNoInteractions(productClient);
    }

    @Test
    public void shouldThrowException_whenDeletingLineOfUnconfirmedOrder() {

        order.setStatus(OrderStatus.PENDING);

        when(orderRepository.requireById(ORDER_ID)).thenReturn(order);

        assertThrows(
                InvalidOrderException.class,
                () -> orderLineService.deleteOrderLine(ORDER_ID, LINE_ID)
        );

        verifyNoInteractions(orderLineRepository);
        verifyNoInteractions(productClient);
    }

    @Test
    public void shouldReserveStockAgain_whenDeletingOrderLineFailsDuringFlush() {

        OrderLineEntity secondLine = new OrderLineEntity(SECOND_PRODUCT_ID,SECOND_QUANTITY, SECOND_PRICE  );

        order.addOrderLine(secondLine);

        when(orderRepository.requireById(ORDER_ID)).thenReturn(order);
        when(orderLineRepository.findByIdAndOrderId(LINE_ID, ORDER_ID)).thenReturn(Optional.of(orderLineEntity));

        doThrow(new RuntimeException("Database error")).when(orderRepository).flush();

        assertThrows( RuntimeException.class,
                () -> orderLineService.deleteOrderLine(ORDER_ID, LINE_ID)
        );

        verify(productClient).increaseStock(PRODUCT_ID, FIRST_QUANTITY);
        verify(productClient).decreaseStock(PRODUCT_ID, FIRST_QUANTITY);
    }

    // --------------------------------------------------
    // RESTORE AND RESERVE STOCK
    // --------------------------------------------------

    @Test
    public void shouldRestoreStockAfterFailure() {
        orderLineService.restoreStockAfterFailure(orderLineEntity);
        verify(productClient).increaseStock(PRODUCT_ID, FIRST_QUANTITY);
    }

    @Test
    public void shouldReserveStockAfterFailure() {
        orderLineService.reserveStockAfterFailure(orderLineEntity);
        verify(productClient).decreaseStock(PRODUCT_ID, FIRST_QUANTITY);
    }
}

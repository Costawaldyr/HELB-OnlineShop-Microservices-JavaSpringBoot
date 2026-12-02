
package com.onlineshop.order.controllerTest;

import com.onlineshop.order.controller.OrderController;
import com.onlineshop.order.dto.*;
import com.onlineshop.order.enums.OrderStatus;
import com.onlineshop.order.service.OrderService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
public class OrderControllerTest {

    private static final Long ORDER_ID = 10L;
    private static final Long CLIENT_ID = 20L;

    private static final String ORDERS_URL = "/orders";
    private static final String ORDER_URL = ORDERS_URL + "/{id}";
    private static final String CLIENT_ORDERS_URL =
            ORDERS_URL + "/by-client/{clientId}";

    private static final String REQUEST_JSON = """
            {
                "clientId": 20,
                "lines": [
                    {
                        "productId": 1,
                        "quantity": 2
                    }
                ]
            }
            """;

    @Mock
    private OrderService orderService;

    private MockMvc mockMvc;
    private OrderDto orderDto;

    @BeforeEach
    public void setUp() {

        mockMvc = MockMvcBuilders
                .standaloneSetup(new OrderController(orderService))
                .build();

        orderDto = new OrderDto(
                ORDER_ID,
                new ClientDto(CLIENT_ID, "John", "john@test.com", "Brussels"),
                LocalDateTime.now(),
                OrderStatus.CONFIRMED,
                BigDecimal.valueOf(20),
                List.of(
                        new OrderLineDto(
                                100L,
                                1L,
                                2,
                                BigDecimal.valueOf(10)
                        )
                )
        );
    }

    // --------------------------------------------------
    // GET ORDER BY ID
    // --------------------------------------------------

    @Test
    public void shouldReturnOrderWhenIdExists() throws Exception {

        when(orderService.getOrderById(ORDER_ID))
                .thenReturn(Optional.of(orderDto));

        MvcResult result = mockMvc.perform(get(ORDER_URL, ORDER_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(ORDER_ID.intValue()))
                .andExpect(jsonPath("$.status").value("CONFIRMED"))
                .andExpect(jsonPath("$.totalAmount").value(20))
                .andReturn();

        int expected = 200;
        int received = result.getResponse().getStatus();

        assertEquals(
                expected,
                received,
                "Expected HTTP status: " + expected
                        + ", but received: " + received
        );

        verify(orderService).getOrderById(ORDER_ID);
    }

    @Test
    public void shouldReturnNotFoundWhenOrderDoesNotExist() throws Exception {

        when(orderService.getOrderById(ORDER_ID))
                .thenReturn(Optional.empty());

        MvcResult result = mockMvc.perform(get(ORDER_URL, ORDER_ID))
                .andExpect(status().isNotFound())
                .andReturn();

        int expected = 404;
        int received = result.getResponse().getStatus();

        assertEquals(
                expected,
                received,
                "Expected HTTP status: " + expected
                        + ", but received: " + received
        );

        verify(orderService).getOrderById(ORDER_ID);
    }

    // --------------------------------------------------
    // GET ALL ORDERS
    // --------------------------------------------------

    @Test
    public void shouldReturnAllOrders() throws Exception {

        when(orderService.getAllOrders())
                .thenReturn(List.of(orderDto));

        MvcResult result = mockMvc.perform(get(ORDERS_URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(ORDER_ID.intValue()))
                .andExpect(jsonPath("$[0].status").value("CONFIRMED"))
                .andReturn();

        int expected = 200;
        int received = result.getResponse().getStatus();

        assertEquals(expected, received,
                "Expected HTTP status: " + expected + ", but received: " + received);

        verify(orderService).getAllOrders();
    }

    @Test
    public void shouldReturnEmptyListWhenNoOrdersExist() throws Exception {

        when(orderService.getAllOrders()).thenReturn(List.of());

        MvcResult result = mockMvc.perform(get(ORDERS_URL))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"))
                .andReturn();

        int expected = 200;
        int received = result.getResponse().getStatus();

        assertEquals(expected, received,
                "Expected HTTP status: " + expected + ", but received: " + received);

        verify(orderService).getAllOrders();
    }

    // --------------------------------------------------
    // CREATE ORDER
    // --------------------------------------------------

    @Test
    public void shouldCreateOrder() throws Exception {

        when(orderService.createOrder(any(CreateOrderDto.class)))
                .thenReturn(orderDto);

        MvcResult result = mockMvc.perform(
                        post(ORDERS_URL)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(REQUEST_JSON)
                )
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(ORDER_ID.intValue()))
                .andExpect(jsonPath("$.status").value("CONFIRMED"))
                .andReturn();

        int expected = 201;
        int received = result.getResponse().getStatus();

        assertEquals(expected, received,
                "Expected HTTP status: " + expected + ", but received: " + received);

        verify(orderService).createOrder(any(CreateOrderDto.class));
    }

    @Test
    public void shouldRejectMalformedJson() throws Exception {

        String invalidJson = "{";

        MvcResult result = mockMvc.perform(
                        post(ORDERS_URL)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(invalidJson)
                )
                .andExpect(status().isBadRequest())
                .andReturn();

        int expected = 400;
        int received = result.getResponse().getStatus();

        assertEquals(expected, received,
                "Expected HTTP status: " + expected + ", but received: " + received);

        verifyNoInteractions(orderService);
    }

    // --------------------------------------------------
    // GET ORDERS BY CLIENT
    // --------------------------------------------------

    @Test
    public void shouldReturnOrdersByClient() throws Exception {

        when(orderService.getOrdersByClient(CLIENT_ID))
                .thenReturn(List.of(orderDto));

        MvcResult result = mockMvc.perform(
                        get(CLIENT_ORDERS_URL, CLIENT_ID)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(ORDER_ID.intValue()))
                .andReturn();

        int expected = 200;
        int received = result.getResponse().getStatus();

        assertEquals(expected, received,
                "Expected HTTP status: " + expected + ", but received: " + received);

        verify(orderService).getOrdersByClient(CLIENT_ID);
    }

    @Test
    public void shouldReturnEmptyOrdersWhenClientHasNoOrders() throws Exception {

        when(orderService.getOrdersByClient(CLIENT_ID))
                .thenReturn(List.of());

        MvcResult result = mockMvc.perform(
                        get(CLIENT_ORDERS_URL, CLIENT_ID)
                )
                .andExpect(status().isOk())
                .andExpect(content().json("[]"))
                .andReturn();

        int expected = 200;
        int received = result.getResponse().getStatus();

        assertEquals(expected, received,
                "Expected HTTP status: " + expected + ", but received: " + received);

        verify(orderService).getOrdersByClient(CLIENT_ID);
    }

    // --------------------------------------------------
    // UPDATE ORDER
    // --------------------------------------------------

    @Test
    public void shouldUpdateOrder() throws Exception {

        when(orderService.updateOrder(ORDER_ID, CLIENT_ID))
                .thenReturn(orderDto);

        MvcResult result = mockMvc.perform(
                        put(ORDER_URL, ORDER_ID)
                                .param("clientId", CLIENT_ID.toString())
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(ORDER_ID.intValue()))
                .andReturn();

        int expected = 200;
        int received = result.getResponse().getStatus();

        assertEquals(expected, received,
                "Expected HTTP status: " + expected + ", but received: " + received);

        verify(orderService).updateOrder(ORDER_ID, CLIENT_ID);
    }

    // --------------------------------------------------
    // CANCEL ORDER
    // --------------------------------------------------

    @Test
    public void shouldCancelOrder() throws Exception {

        OrderDto cancelledOrder = new OrderDto(
                ORDER_ID,
                orderDto.client(),
                orderDto.orderDate(),
                OrderStatus.CANCELLED,
                orderDto.totalAmount(),
                orderDto.orderLineList()
        );

        when(orderService.cancelOrder(ORDER_ID))
                .thenReturn(cancelledOrder);

        MvcResult result = mockMvc.perform(
                        post(ORDER_URL + "/cancel", ORDER_ID)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"))
                .andReturn();

        int expected = 200;
        int received = result.getResponse().getStatus();

        assertEquals(expected, received,
                "Expected HTTP status: " + expected + ", but received: " + received);

        verify(orderService).cancelOrder(ORDER_ID);
    }

    // --------------------------------------------------
    // DELETE ORDER
    // --------------------------------------------------

    @Test
    public void shouldDeleteOrder() throws Exception {

        MvcResult result = mockMvc.perform(delete(ORDER_URL, ORDER_ID))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""))
                .andReturn();

        int expected = 204;
        int received = result.getResponse().getStatus();

        assertEquals(expected, received,
                "Expected HTTP status: " + expected + ", but received: " + received);

        verify(orderService).deleteOrder(ORDER_ID);
    }
}

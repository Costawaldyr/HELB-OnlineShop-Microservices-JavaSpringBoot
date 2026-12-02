
package com.onlineshop.order.controllerTest;

import com.onlineshop.order.controller.OrderLineController;
import com.onlineshop.order.dto.CreateOrderLineDto;
import com.onlineshop.order.dto.OrderLineDto;
import com.onlineshop.order.service.OrderLineService;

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
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
public class OrderLineControllerTest {

    private static final Long ORDER_ID = 10L;
    private static final Long LINE_ID = 100L;
    private static final Long PRODUCT_ID = 1L;

    private static final String ORDER_LINES_URL =
            "/orders/{orderId}/lines";

    private static final String ORDER_LINE_URL =
            ORDER_LINES_URL + "/{lineId}";

    private static final String REQUEST_JSON = """
            {
                "productId": 1,
                "quantity": 2
            }
            """;

    @Mock
    private OrderLineService orderLineService;

    private MockMvc mockMvc;
    private OrderLineDto orderLineDto;

    @BeforeEach
    public void setUp() {

        mockMvc = MockMvcBuilders
                .standaloneSetup(new OrderLineController(orderLineService))
                .build();

        orderLineDto = new OrderLineDto(
                LINE_ID,
                PRODUCT_ID,
                2,
                BigDecimal.valueOf(10)
        );
    }

    // --------------------------------------------------
    // CREATE ORDER LINE
    // --------------------------------------------------

    @Test
    public void shouldCreateOrderLine() throws Exception {

        when(orderLineService.createOrderLine(
                eq(ORDER_ID),
                any(CreateOrderLineDto.class)
        )).thenReturn(orderLineDto);

        MvcResult result = mockMvc.perform(
                        post(ORDER_LINES_URL, ORDER_ID)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(REQUEST_JSON)
                )
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(LINE_ID.intValue()))
                .andExpect(jsonPath("$.productId").value(PRODUCT_ID.intValue()))
                .andExpect(jsonPath("$.quantity").value(2))
                .andReturn();

        int expected = 201;
        int received = result.getResponse().getStatus();

        assertEquals(expected, received,
                "Expected HTTP status: " + expected + ", but received: " + received);

        verify(orderLineService).createOrderLine(
                eq(ORDER_ID),
                any(CreateOrderLineDto.class)
        );
    }

    @Test
    public void shouldRejectMalformedOrderLineJson() throws Exception {

        String invalidJson = "{";

        MvcResult result = mockMvc.perform(
                        post(ORDER_LINES_URL, ORDER_ID)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(invalidJson)
                )
                .andExpect(status().isBadRequest())
                .andReturn();

        int expected = 400;
        int received = result.getResponse().getStatus();

        assertEquals(expected, received,
                "Expected HTTP status: " + expected + ", but received: " + received);

        verifyNoInteractions(orderLineService);
    }

    // --------------------------------------------------
    // GET ALL ORDER LINES
    // --------------------------------------------------

    @Test
    public void shouldReturnAllOrderLinesForOrder() throws Exception {

        when(orderLineService.getLinesByOrderId(ORDER_ID))
                .thenReturn(List.of(orderLineDto));

        MvcResult result = mockMvc.perform(
                        get(ORDER_LINES_URL, ORDER_ID)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(LINE_ID.intValue()))
                .andExpect(jsonPath("$[0].quantity").value(2))
                .andReturn();

        int expected = 200;
        int received = result.getResponse().getStatus();

        assertEquals(expected, received,
                "Expected HTTP status: " + expected + ", but received: " + received);

        verify(orderLineService).getLinesByOrderId(ORDER_ID);
    }

    @Test
    public void shouldReturnEmptyListWhenOrderHasNoLines() throws Exception {

        when(orderLineService.getLinesByOrderId(ORDER_ID))
                .thenReturn(List.of());

        MvcResult result = mockMvc.perform(
                        get(ORDER_LINES_URL, ORDER_ID)
                )
                .andExpect(status().isOk())
                .andExpect(content().json("[]"))
                .andReturn();

        int expected = 200;
        int received = result.getResponse().getStatus();

        assertEquals(expected, received,
                "Expected HTTP status: " + expected + ", but received: " + received);

        verify(orderLineService).getLinesByOrderId(ORDER_ID);
    }

    // --------------------------------------------------
    // GET ORDER LINE BY ID
    // --------------------------------------------------

    @Test
    public void shouldReturnOrderLineWhenIdExists() throws Exception {

        when(orderLineService.getOrderLineById(ORDER_ID, LINE_ID))
                .thenReturn(Optional.of(orderLineDto));

        MvcResult result = mockMvc.perform(
                        get(ORDER_LINE_URL, ORDER_ID, LINE_ID)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(LINE_ID.intValue()))
                .andExpect(jsonPath("$.productId").value(PRODUCT_ID.intValue()))
                .andReturn();

        int expected = 200;
        int received = result.getResponse().getStatus();

        assertEquals(expected, received,
                "Expected HTTP status: " + expected + ", but received: " + received);

        verify(orderLineService).getOrderLineById(ORDER_ID, LINE_ID);
    }

    @Test
    public void shouldReturnNotFoundWhenOrderLineDoesNotExist() throws Exception {

        when(orderLineService.getOrderLineById(ORDER_ID, LINE_ID))
                .thenReturn(Optional.empty());

        MvcResult result = mockMvc.perform(
                        get(ORDER_LINE_URL, ORDER_ID, LINE_ID)
                )
                .andExpect(status().isNotFound())
                .andReturn();

        int expected = 404;
        int received = result.getResponse().getStatus();

        assertEquals(expected, received,
                "Expected HTTP status: " + expected + ", but received: " + received);

        verify(orderLineService).getOrderLineById(ORDER_ID, LINE_ID);
    }

    // --------------------------------------------------
    // UPDATE ORDER LINE
    // --------------------------------------------------

    @Test
    public void shouldUpdateOrderLineQuantity() throws Exception {

        OrderLineDto updatedLine = new OrderLineDto(
                LINE_ID,
                PRODUCT_ID,
                5,
                BigDecimal.valueOf(10)
        );

        when(orderLineService.updateOrderLine(ORDER_ID, LINE_ID, 5))
                .thenReturn(updatedLine);

        MvcResult result = mockMvc.perform(
                        put(ORDER_LINE_URL, ORDER_ID, LINE_ID)
                                .param("quantity", "5")
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quantity").value(5))
                .andReturn();

        int expected = 200;
        int received = result.getResponse().getStatus();

        assertEquals(expected, received,
                "Expected HTTP status: " + expected + ", but received: " + received);

        verify(orderLineService).updateOrderLine(ORDER_ID, LINE_ID, 5);
    }

    // --------------------------------------------------
    // DELETE ORDER LINE
    // --------------------------------------------------

    @Test
    public void shouldDeleteOrderLine() throws Exception {

        MvcResult result = mockMvc.perform(
                        delete(ORDER_LINE_URL, ORDER_ID, LINE_ID)
                )
                .andExpect(status().isNoContent())
                .andExpect(content().string(""))
                .andReturn();

        int expected = 204;
        int received = result.getResponse().getStatus();

        assertEquals(expected, received,
                "Expected HTTP status: " + expected + ", but received: " + received);

        verify(orderLineService).deleteOrderLine(ORDER_ID, LINE_ID);
    }
}

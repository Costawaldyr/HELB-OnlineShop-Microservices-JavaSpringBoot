package com.onlineshop.order.dto;


public record ClientDto(
        Long id,
        String name,
        String email,
        String address
){
}

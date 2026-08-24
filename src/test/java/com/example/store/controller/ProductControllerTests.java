package com.example.store.controller;

import com.example.store.dto.CreateProductRequest;
import com.example.store.entity.Order;
import com.example.store.entity.Product;
import com.example.store.mapper.ProductMapper;
import com.example.store.repository.OrderRepository;
import com.example.store.repository.ProductRepository;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ProductController.class)
@ComponentScan(basePackageClasses = ProductMapper.class)
class ProductControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private ProductRepository productRepository;

    @MockitoBean
    private OrderRepository orderRepository;

    private Product product;
    private Order order;

    @BeforeEach
    void setUp() {
        order = new Order();
        order.setId(1L);
        order.setDescription("Laptop Order");

        product = new Product();
        product.setId(10L);
        product.setDescription("MacBook Pro M4");
        product.setOrders(Set.of(order));
    }

    @Test
    void testGetAllProducts() throws Exception {
        when(productRepository.findAll()).thenReturn(List.of(product));

        mockMvc.perform(get("/product"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(10))
                .andExpect(jsonPath("$[0].description").value("MacBook Pro M4"))
                .andExpect(jsonPath("$[0].orderIds[0]").value(1));
    }

    @Test
    void testGetProductById() throws Exception {
        when(productRepository.findById(10L)).thenReturn(Optional.of(product));

        mockMvc.perform(get("/product/10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.description").value("MacBook Pro M4"))
                .andExpect(jsonPath("$.orderIds[0]").value(1));
    }

    @Test
    void testGetProductByIdNotFound() throws Exception {
        when(productRepository.findById(999L)).thenReturn(Optional.empty());

        mockMvc.perform(get("/product/999")).andExpect(status().isNotFound());
    }

    @Test
    void testCreateProduct() throws Exception {
        CreateProductRequest request = new CreateProductRequest("MacBook Pro M4", Set.of(1L));

        when(orderRepository.findAllById(Set.of(1L))).thenReturn(List.of(order));

        when(productRepository.save(any(Product.class))).thenReturn(product);

        mockMvc.perform(post("/product")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.description").value("MacBook Pro M4"))
                .andExpect(jsonPath("$.orderIds[0]").value(1));
    }

    @Test
    void testCreateProductWithInvalidOrderId() throws Exception {

        CreateProductRequest request = new CreateProductRequest("MacBook Pro M4", Set.of(999L));

        when(orderRepository.findAllById(Set.of(999L))).thenReturn(List.of());

        mockMvc.perform(post("/product")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }
}

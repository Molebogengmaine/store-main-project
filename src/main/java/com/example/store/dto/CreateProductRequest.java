package com.example.store.dto;

import java.util.Set;

public record CreateProductRequest(String description, Set<Long> orderIds) {}

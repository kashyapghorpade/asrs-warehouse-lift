package com.cdac.asrs.dto;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.List;
public record CreateOrderRequest(@NotNull @Positive Long customerId,@NotEmpty List<@Valid Item> items){
 public record Item(@NotNull @Positive Long productId,@NotNull @Positive Integer quantity){}
}
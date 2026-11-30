package com.stockportfolio.app.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Data;
import java.math.BigDecimal;

@Data
public class HoldingRequest {
    @NotBlank(message = "Symbol is required")
    @Size(max = 10, message = "Symbol must be at most 10 characters")
    private String stockSymbol;

    private String stockName;

    @NotNull(message = "Quantity is required")
    @Positive(message = "Quantity must be more than 0")
    private Integer quantity;

    @NotNull(message = "Price is required")
    @Positive(message = "Price must be more than 0")
    private BigDecimal buyPrice;
}

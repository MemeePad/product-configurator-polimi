package it.polimi.tiw.configurator.service;

import java.math.BigDecimal;

public record PriceRange(BigDecimal minPrice, BigDecimal maxPrice) {
}

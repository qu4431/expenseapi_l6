package org.example.expenseservice.model;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "currencies")
public class Currency {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 10)
    private String code;

    @Column(nullable = false, precision = 12, scale = 4)
    private BigDecimal rate;

    public Currency() {}

    public Currency(String code, BigDecimal rate) {
        this.code = code;
        this.rate = rate;
    }

    public Long getId() { return id; }
    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public BigDecimal getRate() { return rate; }
    public void setRate(BigDecimal rate) { this.rate = rate; }
}

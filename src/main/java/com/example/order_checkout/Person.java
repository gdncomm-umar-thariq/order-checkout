package com.example.order_checkout;


import jakarta.persistence.*;
import lombok.Data;

@Entity
@Data
@Table(name="order_test")
public class Person {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String name;
}

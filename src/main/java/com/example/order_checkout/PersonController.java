package com.example.order_checkout;


import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class PersonController {
    @Autowired
    private PersonRepo personRepo;
    @PostMapping("/addPerson")
    public void createPerson(@RequestBody Person person){
        personRepo.save(person);
    }
}

package com.xr.positiveaiagent.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/aaa")
public class aaa {
    @GetMapping()
    public String aaa(){
        return "aaa";
    }
}

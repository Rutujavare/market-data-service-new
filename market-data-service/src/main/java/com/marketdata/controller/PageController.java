package com.marketdata.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class PageController {

    @GetMapping("/")
    public String root() {
        return "redirect:/market";
    }
    @GetMapping("/market")
    public String marketPage() {
        return "forward:/market.html";
    }

    @GetMapping("/orderbook")
    public String orderBookPage() {
        return "forward:/orderbook.html";
    }
}
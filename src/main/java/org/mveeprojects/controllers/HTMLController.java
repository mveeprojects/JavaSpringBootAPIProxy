package org.mveeprojects.controllers;

import org.mveeprojects.services.ProxyService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class HTMLController {

    private final ProxyService proxyService;

    public HTMLController(ProxyService proxyService) {
        this.proxyService = proxyService;
    }

    @RequestMapping("/")
    public String indexController(Model model) {
        model.addAttribute("title", "Library Customer Summary");
        return "index";
    }

    @RequestMapping("/customer/summary")
    public String customerSummaryController(@RequestParam String search, Model model) {
        model.addAttribute("title", "Library Customer Summary");
        model.addAttribute("search", proxyService.callDownstreamAPIs(search));
        return "index";
    }
}

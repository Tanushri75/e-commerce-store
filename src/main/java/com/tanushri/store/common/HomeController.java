package com.tanushri.store.common;

import com.tanushri.store.auth.AuthService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.RequestMapping;

@RequiredArgsConstructor
@Controller
public class HomeController {

    private final AuthService authService;

    @RequestMapping("/")
    public String index(Model model){
        var name = authService.getCurrentUser().getName();
        model.addAttribute("name", name);
        return "index";
    }
}

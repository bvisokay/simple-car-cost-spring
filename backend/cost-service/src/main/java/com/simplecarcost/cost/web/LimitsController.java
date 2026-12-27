package com.simplecarcost.cost.web;

import com.simplecarcost.cost.Limits;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
class LimitsController {
    @GetMapping("/api/v1/limits")
    Limits.View limits() {
        return Limits.View.CURRENT;
    }
}

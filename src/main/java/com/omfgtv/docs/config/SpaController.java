package com.omfgtv.docs.config;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class SpaController {

	@GetMapping({"/", "/login", "/register", "/documents", "/documents/{id}"})
	public String spa() {
		return "forward:/index.html";
	}
}

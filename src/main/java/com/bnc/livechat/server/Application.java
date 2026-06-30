package com.bnc.livechat.server;

import org.apache.dubbo.config.spring.context.annotation.EnableDubbo;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.ComponentScan;

@SpringBootApplication
@EnableDubbo
@ComponentScan(basePackages = {"com.byb","com.bnc","com.akulaku"})
public class Application {
	public static void main(String[] args) {
		SpringApplication.run(Application.class, args);
	}
}
package com.javatest.app;

import com.vaadin.flow.component.page.AppShellConfigurator;
import com.vaadin.flow.server.PWA;
import com.vaadin.flow.theme.Theme;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@Theme("javatest")
@PWA(
        name = "Java Interview Trainer",
        shortName = "Java Trainer",
        description = "Practice Java interview questions on any device.",
        themeColor = "#FAF7F2",
        backgroundColor = "#FAF7F2",
        iconPath = "icons/icon.png",
        display = "standalone"
)
public class Application implements AppShellConfigurator {

    public static void main(String[] args) {
        SpringApplication.run(Application.class, args);
    }
}

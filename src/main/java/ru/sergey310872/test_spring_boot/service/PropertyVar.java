package ru.sergey310872.test_spring_boot.service;

import lombok.Data;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

//@Data
@Component
public class PropertyVar {
    @Value("${app.start.boot}")
    private boolean bootApp;

    public boolean isBootApp() {
        return bootApp;
    }
}

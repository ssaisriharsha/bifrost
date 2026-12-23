package io.ssaisriharsha.bifrost;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.ArrayList;
import java.util.List;

@ConfigurationProperties(prefix = "bifrost")
public class BifrostProperties {

    private List<String> registeredServices = new ArrayList<>();

    public List<String> getRegisteredServices() {
        return registeredServices;
    }

    public void setRegisteredServices(List<String> registeredServices) {
        this.registeredServices = registeredServices;
    }
}
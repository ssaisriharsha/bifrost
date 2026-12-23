package io.ssaisriharsha.bifrost;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HelloController {
    @GetMapping(BifrostConstants.Routes.TEST_HELLO)
    public String hello() {
        return BifrostConstants.Messages.HELLO_RESPONSE;
    }
}

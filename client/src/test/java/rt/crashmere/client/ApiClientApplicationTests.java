package rt.crashmere.client;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import rt.crashmere.sdk.controller.ApiClient;

import javax.annotation.Resource;

@SpringBootTest
class ApiClientApplicationTests {

    @Resource
    private ApiClient apiClient;

    @Test
    void contextLoads() {
        String s = apiClient.getUsernameByJson("aaa");
        System.out.println(s);
    }

}

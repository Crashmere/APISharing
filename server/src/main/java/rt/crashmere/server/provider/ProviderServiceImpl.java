package rt.crashmere.server.provider;

import rt.crashmere.provider.ProviderService;

/**
 * @author Lwh
 * @time 2023/01/26 02:39
 */
//@DubboService
public class ProviderServiceImpl implements ProviderService {
    @Override
    public String sayHello(String name) {
        return "hello, " + name;
    }
}

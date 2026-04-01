## Nacos整合Dubbo

- 引入依赖

```xml

<dependency>
    <groupId>com.alibaba.cloud</groupId>
    <artifactId>spring-cloud-starter-alibaba-nacos-discovery</artifactId>
    <version>2021.0.4.0</version>
</dependency>
<dependency>
<groupId>org.apache.dubbo</groupId>
<artifactId>dubbo</artifactId>
<version>3.0.7</version>
</dependency>
```

- application.yaml

```yaml
dubbo:
  application:
    name: api-server # 服务名
  protocol:
    name: dubbo
    port: -1 #dubbo协议端口，-1表示自增端口，从 20880 开始
  registry:
    id: nacos-registry
    address: nacos://nacos:8848
```

- 启动类添加注解`@EnableDubbo`

### 公共接口

创建新模块，编写需要远程调用的接口，install到本地

```java
public interface UserProvider {
    String getSecretKey(String accessKey);

    int getUserIdByAccessKey(String accessKey);
}
```

### provider

`pom.xml`引入公共接口模块，编写接口实现类

如使用原有ServiceImpl实现该接口，需要将该接口写在最前面，并加注解`@DubboService`：

```java

@Slf4j
@Service
@DubboService
public class UserServiceImpl extends ServiceImpl<UserMapper, User>
        implements UserProvider, UserService {

}
```

### consumer

`pom.xml`引入公共接口模块，直接注入接口进行调用：

```java
@DubboReference
private UserProvider userProvider;
```

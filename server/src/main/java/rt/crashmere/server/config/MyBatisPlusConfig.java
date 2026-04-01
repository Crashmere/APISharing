package rt.crashmere.server.config;

import com.baomidou.mybatisplus.annotation.DbType;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * MyBatis Plus 全局配置类
 *
 * <p>负责配置 MyBatis Plus 的插件体系与 Mapper 扫描路径。
 *
 * <p>当前配置项：
 * <ul>
 *   <li><b>分页插件</b>（{@link PaginationInnerInterceptor}）：
 *       为 {@code IService.page()} 等分页方法提供底层支持，
 *       会自动在 SQL 语句末尾追加 {@code LIMIT offset, size}，
 *       并通过额外的 {@code COUNT(*)} 查询获取总记录数</li>
 * </ul>
 *
 * <p>Mapper 扫描：通过 {@code @MapperScan} 指定 Mapper 接口所在包路径，
 * Spring 会自动为这些接口生成代理实现类并注册为 Bean，
 * 无需在每个 Mapper 接口上标注 {@code @Mapper} 注解。
 *
 * @author Lwh
 * @time 2023/01/24 17:31
 */
@Configuration
@MapperScan("rt.crashmere.server.mapper")  // 扫描 Mapper 接口，自动注册为 Spring Bean
public class MyBatisPlusConfig {

    /**
     * 注册 MyBatis Plus 拦截器链
     *
     * <p>{@link MybatisPlusInterceptor} 是 MyBatis Plus 3.4+ 的插件容器，
     * 通过 {@code addInnerInterceptor} 方法可以链式添加多个内置插件。
     *
     * <p>当前添加的插件：
     * <ul>
     *   <li>{@link PaginationInnerInterceptor}（MySQL 方言）：
     *       <ul>
     *         <li>拦截所有 SQL 执行，自动为分页查询追加 LIMIT 子句</li>
     *         <li>自动执行 COUNT 查询以填充分页结果中的 total 字段</li>
     *         <li>指定 {@link DbType#MYSQL} 以生成 MySQL 兼容的分页 SQL</li>
     *       </ul>
     *   </li>
     * </ul>
     *
     * @return 配置了分页插件的 MyBatis Plus 拦截器实例
     */
    @Bean
    public MybatisPlusInterceptor mybatisPlusInterceptor() {
        MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();
        // 添加分页插件，指定数据库类型为 MySQL
        interceptor.addInnerInterceptor(new PaginationInnerInterceptor(DbType.MYSQL));
        return interceptor;
    }

}

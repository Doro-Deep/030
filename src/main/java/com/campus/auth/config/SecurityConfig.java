package com.campus.auth.config;

import com.campus.auth.security.CustomUserDetailsService;
import com.campus.auth.security.JwtAuthenticationFilter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.builders.AuthenticationManagerBuilder;
import org.springframework.security.config.annotation.method.configuration.EnableGlobalMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configuration.WebSecurityConfigurerAdapter;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * Spring Security配置类
 * 配置安全策略、认证机制和授权规则
 * 
 * <p>核心配置：</p>
 * <ul>
 *     <li>禁用CSRF（前后端分离架构）</li>
 *     <li>使用无状态Session（基于JWT）</li>
 *     <li>配置公开访问的接口</li>
 *     <li>添加JWT认证过滤器</li>
 *     <li>配置密码编码器</li>
 * </ul>
 */
@Configuration
@EnableWebSecurity
@EnableGlobalMethodSecurity(prePostEnabled = true, securedEnabled = true)
public class SecurityConfig extends WebSecurityConfigurerAdapter {

    @Autowired
    private CustomUserDetailsService userDetailsService;

    @Autowired
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    /**
     * 密码编码器
     * 使用BCrypt加密算法
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /**
     * 认证管理器
     */
    @Bean
    @Override
    public AuthenticationManager authenticationManagerBean() throws Exception {
        return super.authenticationManagerBean();
    }

    /**
     * 配置认证管理器
     */
    @Override
    protected void configure(AuthenticationManagerBuilder auth) throws Exception {
        auth.userDetailsService(userDetailsService).passwordEncoder(passwordEncoder());
    }

    /**
     * 配置HTTP安全策略
     */
    @Override
    protected void configure(HttpSecurity http) throws Exception {
        http
            // 禁用CSRF（前后端分离架构不需要）
            .csrf().disable()
            
            // 禁用Session（使用JWT无状态认证）
            .sessionManagement().sessionCreationPolicy(SessionCreationPolicy.STATELESS)
            .and()
            
            // 配置请求授权规则
            .authorizeRequests()
            
            // 公开访问的接口（无需认证）
            .antMatchers("/auth/**").permitAll()
            .antMatchers("/auth/login").permitAll()
            .antMatchers("/auth/refresh").permitAll()
            .antMatchers("/auth/captcha").permitAll()
            
            // 允许OPTIONS预检请求
            .antMatchers(HttpMethod.OPTIONS, "/**").permitAll()
            
            // 静态资源（如果有）
            .antMatchers("/static/**", "/public/**").permitAll()
            
            // 其他所有请求都需要认证
            .anyRequest().authenticated()
            .and()
            
            // 配置登录（禁用表单登录，使用JWT）
            .formLogin().disable()
            .httpBasic().disable()
            
            // 配置登出
            .logout().disable();

        // 在UsernamePasswordAuthenticationFilter之前添加JWT过滤器
        http.addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);
    }
}
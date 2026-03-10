package com.ruoyi.framework.security.service;

import com.ruoyi.common.core.domain.model.LoginUser;
import com.ruoyi.common.core.redis.RedisCache;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.core.domain.entity.SysRole;
import com.ruoyi.framework.web.service.SysPermissionService;
import com.ruoyi.system.service.ISysUserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.*;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * PermissionCacheService单元测试
 */
@ExtendWith(MockitoExtension.class)
public class PermissionCacheServiceTest {

    @Mock
    private RedisCache redisCache;

    @Mock
    private ISysUserService userService;

    @Mock
    private SysPermissionService permissionService;

    @InjectMocks
    private PermissionCacheService permissionCacheService;

    private LoginUser loginUser;
    private SysUser sysUser;

    @BeforeEach
    void setUp() {
        sysUser = new SysUser();
        sysUser.setUserId(1L);
        sysUser.setUserName("testuser");
        // 设置包含角色ID 1的角色列表
        List<SysRole> roles = new ArrayList<>();
        SysRole role = new SysRole();
        role.setRoleId(1L);
        roles.add(role);
        sysUser.setRoles(roles);

        loginUser = new LoginUser(1L, 1L, sysUser, new HashSet<>());
        loginUser.setToken("test_token_12345");

        ReflectionTestUtils.setField(permissionCacheService, "redisCache", redisCache);
        ReflectionTestUtils.setField(permissionCacheService, "userService", userService);
        ReflectionTestUtils.setField(permissionCacheService, "permissionService", permissionService);
    }

    @Test
    void testRefreshUserPermissionCache() {
        // 模拟Redis中存在的token
        Collection<String> keys = Arrays.asList("login_tokens:test_token_12345", "login_tokens:other_token");
        when(redisCache.keys(anyString())).thenReturn(keys);

        // 模拟获取登录用户
        when(redisCache.getCacheObject(eq("login_tokens:test_token_12345"))).thenReturn(loginUser);
        when(redisCache.getCacheObject(eq("login_tokens:other_token"))).thenReturn(null);

        // 模拟从数据库获取最新用户信息
        when(userService.selectUserById(1L)).thenReturn(sysUser);

        // 模拟获取新的权限
        Set<String> newPermissions = new HashSet<>(Arrays.asList("system:user:list", "system:user:add"));
        when(permissionService.getMenuPermission(any(SysUser.class))).thenReturn(newPermissions);

        // 执行测试
        permissionCacheService.refreshUserPermissionCache(1L);

        // 验证
        verify(redisCache, times(1)).keys("login_tokens:*");
        verify(redisCache, times(2)).getCacheObject(anyString());
        verify(userService, times(1)).selectUserById(1L);
        verify(permissionService, times(1)).getMenuPermission(any(SysUser.class));
        verify(redisCache, times(1)).setCacheObject(eq("login_tokens:test_token_12345"), any(LoginUser.class));
    }

    @Test
    void testRefreshRolePermissionCache() {
        // 模拟Redis中存在的token
        Collection<String> keys = Collections.singletonList("login_tokens:test_token_12345");
        when(redisCache.keys(anyString())).thenReturn(keys);

        // 模拟获取登录用户
        when(redisCache.getCacheObject(anyString())).thenReturn(loginUser);

        // 模拟从数据库获取最新用户信息
        when(userService.selectUserById(1L)).thenReturn(sysUser);

        // 模拟获取新的权限
        Set<String> newPermissions = new HashSet<>(Arrays.asList("system:user:list", "system:role:list"));
        when(permissionService.getMenuPermission(any(SysUser.class))).thenReturn(newPermissions);

        // 执行测试
        permissionCacheService.refreshRolePermissionCache(1L);

        // 验证
        verify(redisCache, times(1)).keys("login_tokens:*");
        verify(redisCache, times(1)).getCacheObject(anyString());
        verify(userService, times(1)).selectUserById(1L);
        verify(permissionService, times(1)).getMenuPermission(any(SysUser.class));
        verify(redisCache, times(1)).setCacheObject(anyString(), any(LoginUser.class));
    }

    @Test
    void testRefreshAllUserPermissionCache() {
        // 模拟Redis中存在的token
        Collection<String> keys = Arrays.asList("login_tokens:token1", "login_tokens:token2");
        when(redisCache.keys(anyString())).thenReturn(keys);

        // 模拟获取登录用户
        LoginUser user1 = new LoginUser(1L, 1L, new SysUser(), new HashSet<>());
        LoginUser user2 = new LoginUser(2L, 1L, new SysUser(), new HashSet<>());
        when(redisCache.getCacheObject(eq("login_tokens:token1"))).thenReturn(user1);
        when(redisCache.getCacheObject(eq("login_tokens:token2"))).thenReturn(user2);

        // 模拟从数据库获取最新用户信息
        when(userService.selectUserById(anyLong())).thenReturn(new SysUser());

        // 模拟获取新的权限
        when(permissionService.getMenuPermission(any(SysUser.class))).thenReturn(new HashSet<>());

        // 执行测试
        permissionCacheService.refreshAllUserPermissionCache();

        // 验证
        verify(redisCache, times(1)).keys("login_tokens:*");
        verify(redisCache, times(2)).getCacheObject(anyString());
        verify(userService, times(2)).selectUserById(anyLong());
        verify(permissionService, times(2)).getMenuPermission(any(SysUser.class));
        verify(redisCache, times(2)).setCacheObject(anyString(), any(LoginUser.class));
    }

    @Test
    void testRefreshUserPermissionCacheWithNoTokens() {
        // 模拟Redis中没有token
        when(redisCache.keys(anyString())).thenReturn(Collections.emptyList());

        // 执行测试
        permissionCacheService.refreshUserPermissionCache(1L);

        // 验证
        verify(redisCache, times(1)).keys("login_tokens:*");
        verify(redisCache, never()).getCacheObject(anyString());
        verify(userService, never()).selectUserById(anyLong());
        verify(permissionService, never()).getMenuPermission(any(SysUser.class));
        verify(redisCache, never()).setCacheObject(anyString(), any(LoginUser.class));
    }
}

package com.ruoyi.framework.web.service;

import com.ruoyi.common.constant.CacheConstants;
import com.ruoyi.common.core.redis.RedisCache;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.core.domain.model.LoginUser;
import org.junit.Before;
import org.junit.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.SetOperations;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.TimeUnit;

import static org.mockito.Mockito.*;
import static org.junit.Assert.*;

/**
 * TokenService单元测试
 * 测试权限刷新功能
 */
public class TokenServiceTest {

    @Mock
    private RedisCache redisCache;

    @Mock
    private RedisTemplate redisTemplate;

    @Mock
    private SetOperations setOperations;

    @Mock
    private SysPermissionService permissionService;

    @InjectMocks
    private TokenService tokenService;

    @Before
    public void setUp() {
        MockitoAnnotations.initMocks(this);
        // 初始化redisCache的redisTemplate字段
        redisCache.redisTemplate = redisTemplate;
        when(redisTemplate.opsForSet()).thenReturn(setOperations);
    }

    @Test
    void testRefreshUserPermission_UserHasActiveSessions_ShouldRefreshAllTokens() {
        // 准备测试数据
        Long userId = 1L;
        String token1 = "token1";
        String token2 = "token2";
        Set<String> tokens = new HashSet<>(Arrays.asList(token1, token2));

        // 模拟反向索引返回用户的token列表
        when(setOperations.members(CacheConstants.LOGIN_USER_INDEX_KEY + userId)).thenReturn(tokens);

        // 模拟用户信息
        SysUser updatedUser = new SysUser();
        updatedUser.setUserId(userId);
        updatedUser.setUserName("testUser");
        Set<String> newPermissions = new HashSet<>(Arrays.asList("system:user:list", "system:user:query"));

        // 模拟从数据库获取最新用户信息和权限
        when(permissionService.getMenuPermission(updatedUser)).thenReturn(newPermissions);

        // 模拟现有登录用户
        LoginUser loginUser1 = new LoginUser(userId, updatedUser, new HashSet<>());
        LoginUser loginUser2 = new LoginUser(userId, updatedUser, new HashSet<>());

        when(redisCache.getCacheObject(CacheConstants.LOGIN_TOKEN_KEY + token1)).thenReturn(loginUser1);
        when(redisCache.getCacheObject(CacheConstants.LOGIN_TOKEN_KEY + token2)).thenReturn(loginUser2);

        // 执行测试
        tokenService.refreshUserPermission(userId);

        // 验证结果
        assertEquals(newPermissions, loginUser1.getPermissions());
        assertEquals(newPermissions, loginUser2.getPermissions());
        verify(redisCache, times(2)).setCacheObject(eq(CacheConstants.LOGIN_TOKEN_KEY + token1), any(), anyLong(), any(TimeUnit.class));
        verify(redisCache, times(2)).setCacheObject(eq(CacheConstants.LOGIN_TOKEN_KEY + token2), any(), anyLong(), any(TimeUnit.class));
    }

    @Test
    void testRefreshUserPermission_NoActiveSessions_ShouldDoNothing() {
        // 准备测试数据
        Long userId = 1L;

        // 模拟反向索引返回空集合
        when(redisCache.sMembers(CacheConstants.LOGIN_USER_INDEX_KEY + userId)).thenReturn(new HashSet<>());

        // 执行测试
        tokenService.refreshUserPermission(userId);

        // 验证没有进行任何缓存操作
        verify(redisCache, never()).getCacheObject(anyString());
        verify(permissionService, never()).getMenuPermission(any());
    }

    @Test
    void testRefreshUserPermission_UserNotFound_ShouldDoNothing() {
        // 准备测试数据
        Long userId = 999L;
        Set<String> tokens = new HashSet<>(Arrays.asList("token1"));

        // 模拟反向索引返回token列表
        when(redisCache.sMembers(CacheConstants.LOGIN_USER_INDEX_KEY + userId)).thenReturn(tokens);

        // 模拟登录用户不存在
        when(redisCache.getCacheObject(CacheConstants.LOGIN_TOKEN_KEY + "token1")).thenReturn(null);

        // 执行测试
        tokenService.refreshUserPermission(userId);

        // 验证没有进行任何缓存更新操作
        verify(redisCache, never()).setCacheObject(anyString(), any(), anyLong(), any(TimeUnit.class));
    }

    @Test
    void testCreateToken_ShouldMaintainUserIndex() {
        // 准备测试数据
        Long userId = 1L;
        String token = "test-token";
        LoginUser loginUser = new LoginUser();
        loginUser.setUserId(userId);
        loginUser.setToken(token);

        // 执行测试
        tokenService.createToken(loginUser);

        // 验证反向索引被维护
        verify(setOperations, times(1)).add(eq(CacheConstants.LOGIN_USER_INDEX_KEY + userId), eq(token));
        verify(redisCache, times(1)).expire(eq(CacheConstants.LOGIN_USER_INDEX_KEY + userId), anyLong(), eq(TimeUnit.MINUTES));
    }

    @Test
    void testDelLoginUser_ShouldCleanupUserIndex() {
        // 准备测试数据
        String token = "test-token";
        Long userId = 1L;
        LoginUser loginUser = new LoginUser();
        loginUser.setUserId(userId);
        loginUser.setToken(token);

        when(redisCache.getCacheObject(eq(CacheConstants.LOGIN_TOKEN_KEY + token))).thenReturn(loginUser);

        // 执行测试
        tokenService.delLoginUser(token);

        // 验证反向索引被清理
        verify(setOperations, times(1)).remove(eq(CacheConstants.LOGIN_USER_INDEX_KEY + userId), eq(token));
        verify(setOperations, times(1)).size(eq(CacheConstants.LOGIN_USER_INDEX_KEY + userId));
        verify(redisCache, times(1)).deleteObject(eq(CacheConstants.LOGIN_TOKEN_KEY + token));
    }
}

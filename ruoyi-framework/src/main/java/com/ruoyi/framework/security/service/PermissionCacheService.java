package com.ruoyi.framework.security.service;

import java.util.Collection;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.common.constant.CacheConstants;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.core.domain.model.LoginUser;
import com.ruoyi.common.core.redis.RedisCache;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.framework.web.service.SysPermissionService;
import com.ruoyi.system.service.ISysUserService;

/**
 * 权限缓存服务
 * 用于刷新在线用户的权限缓存
 * 
 * @author ruoyi
 */
@Service
public class PermissionCacheService
{
    private static final Logger log = LoggerFactory.getLogger(PermissionCacheService.class);

    @Autowired
    private RedisCache redisCache;

    @Autowired
    private ISysUserService userService;

    @Autowired
    private SysPermissionService permissionService;

    /**
     * 刷新指定用户的权限缓存
     * 
     * @param userId 用户ID
     */
    public void refreshUserPermissionCache(Long userId)
    {
        if (userId == null)
        {
            return;
        }

        // 获取该用户的所有在线token
        String pattern = CacheConstants.LOGIN_TOKEN_KEY + "*";
        Collection<String> keys = redisCache.keys(pattern);

        for (String key : keys)
        {
            LoginUser loginUser = redisCache.getCacheObject(key);
            if (loginUser != null && loginUser.getUserId() != null && loginUser.getUserId().equals(userId))
            {
                refreshLoginUserPermission(loginUser, key);
            }
        }
    }

    /**
     * 刷新拥有指定角色的所有用户的权限缓存
     * 
     * @param roleId 角色ID
     */
    public void refreshRolePermissionCache(Long roleId)
    {
        if (roleId == null)
        {
            return;
        }

        // 获取所有在线用户
        String pattern = CacheConstants.LOGIN_TOKEN_KEY + "*";
        Collection<String> keys = redisCache.keys(pattern);

        for (String key : keys)
        {
            LoginUser loginUser = redisCache.getCacheObject(key);
            if (loginUser != null && loginUser.getUser() != null)
            {
                // 检查用户是否拥有该角色
                boolean hasRole = loginUser.getUser().getRoles().stream()
                        .anyMatch(role -> role.getRoleId() != null && role.getRoleId().equals(roleId));
                if (hasRole)
                {
                    refreshLoginUserPermission(loginUser, key);
                }
            }
        }
    }

    /**
     * 刷新所有在线用户的权限缓存（菜单变更时使用）
     */
    public void refreshAllUserPermissionCache()
    {
        String pattern = CacheConstants.LOGIN_TOKEN_KEY + "*";
        Collection<String> keys = redisCache.keys(pattern);

        for (String key : keys)
        {
            LoginUser loginUser = redisCache.getCacheObject(key);
            if (loginUser != null)
            {
                refreshLoginUserPermission(loginUser, key);
            }
        }
    }

    /**
     * 刷新登录用户的权限
     */
    private void refreshLoginUserPermission(LoginUser loginUser, String cacheKey)
    {
        try
        {
            // 重新从数据库获取最新的用户信息和权限
            SysUser latestUser = userService.selectUserById(loginUser.getUserId());
            if (latestUser != null)
            {
                // 更新用户信息
                loginUser.setUser(latestUser);
                // 重新获取权限
                Set<String> permissions = permissionService.getMenuPermission(latestUser);
                loginUser.setPermissions(permissions);
                // 更新缓存
                redisCache.setCacheObject(cacheKey, loginUser);
                log.info("刷新用户权限缓存成功: userId={}, username={}", loginUser.getUserId(), latestUser.getUserName());
            }
        }
        catch (Exception e)
        {
            log.error("刷新用户权限缓存失败: userId={}", loginUser.getUserId(), e);
        }
    }

    /**
     * 清除指定用户的权限缓存
     * 
     * @param userId 用户ID
     */
    public void clearUserPermissionCache(Long userId)
    {
        if (userId == null)
        {
            return;
        }

        String pattern = CacheConstants.LOGIN_TOKEN_KEY + "*";
        Collection<String> keys = redisCache.keys(pattern);

        for (String key : keys)
        {
            LoginUser loginUser = redisCache.getCacheObject(key);
            if (loginUser != null && loginUser.getUserId() != null && loginUser.getUserId().equals(userId))
            {
                redisCache.deleteObject(key);
                log.info("清除用户权限缓存成功: userId={}", userId);
            }
        }
    }
}

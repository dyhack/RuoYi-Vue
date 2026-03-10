package com.ruoyi.framework.security.listener;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import com.ruoyi.framework.security.event.PermissionChangedEvent;
import com.ruoyi.framework.security.service.PermissionCacheService;

/**
 * 权限变更事件监听器
 * 异步处理权限变更事件，刷新相关用户的权限缓存
 *
 * @author ruoyi
 */
@Component
public class PermissionChangedListener
{
    private static final Logger log = LoggerFactory.getLogger(PermissionChangedListener.class);

    @Autowired
    private PermissionCacheService permissionCacheService;

    /**
     * 处理权限变更事件
     * 使用@Async异步执行，避免阻塞主线程
     */
    @Async
    @EventListener
    public void handlePermissionChangedEvent(PermissionChangedEvent event)
    {
        log.info("接收到权限变更事件: changeType={}", event.getChangeType());

        try
        {
            // 如果影响所有用户，直接刷新所有用户权限
            if (event.isAffectAllUsers())
            {
                permissionCacheService.refreshAllUserPermissionCache();
                return;
            }

            switch (event.getChangeType())
            {
                case USER:
                    // 用户权限变更，刷新该用户的权限缓存
                    if (event.getUserId() != null)
                    {
                        permissionCacheService.refreshUserPermissionCache(event.getUserId());
                    }
                    break;
                case ROLE:
                    // 角色权限变更，刷新拥有该角色的所有用户的权限缓存
                    if (event.getRoleId() != null)
                    {
                        permissionCacheService.refreshRolePermissionCache(event.getRoleId());
                    }
                    break;
                case MENU:
                    // 菜单变更，刷新所有用户的权限缓存
                    permissionCacheService.refreshAllUserPermissionCache();
                    break;
                default:
                    log.warn("未知的权限变更类型: {}", event.getChangeType());
            }
        }
        catch (Exception e)
        {
            log.error("处理权限变更事件失败", e);
        }
    }
}

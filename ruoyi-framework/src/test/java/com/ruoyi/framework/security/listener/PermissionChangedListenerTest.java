package com.ruoyi.framework.security.listener;

import com.ruoyi.framework.security.event.PermissionChangedEvent;
import com.ruoyi.framework.security.service.PermissionCacheService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.Mockito.*;

/**
 * PermissionChangedListener单元测试
 */
@ExtendWith(MockitoExtension.class)
public class PermissionChangedListenerTest {

    @Mock
    private PermissionCacheService permissionCacheService;

    @InjectMocks
    private PermissionChangedListener permissionChangedListener;

    @Test
    void testHandleUserPermissionChangedEvent() {
        // 创建用户权限变更事件
        PermissionChangedEvent event = new PermissionChangedEvent(this, PermissionChangedEvent.ChangeType.USER, 1L);

        // 执行测试
        permissionChangedListener.handlePermissionChangedEvent(event);

        // 验证
        verify(permissionCacheService, times(1)).refreshUserPermissionCache(1L);
        verify(permissionCacheService, never()).refreshRolePermissionCache(anyLong());
        verify(permissionCacheService, never()).refreshAllUserPermissionCache();
    }

    @Test
    void testHandleRolePermissionChangedEvent() {
        // 创建角色权限变更事件
        PermissionChangedEvent event = new PermissionChangedEvent(this, PermissionChangedEvent.ChangeType.ROLE, 1L);

        // 执行测试
        permissionChangedListener.handlePermissionChangedEvent(event);

        // 验证
        verify(permissionCacheService, times(1)).refreshRolePermissionCache(1L);
        verify(permissionCacheService, never()).refreshUserPermissionCache(anyLong());
        verify(permissionCacheService, never()).refreshAllUserPermissionCache();
    }

    @Test
    void testHandleMenuPermissionChangedEvent() {
        // 创建菜单权限变更事件
        PermissionChangedEvent event = new PermissionChangedEvent(this, PermissionChangedEvent.ChangeType.MENU, 1L);

        // 执行测试
        permissionChangedListener.handlePermissionChangedEvent(event);

        // 验证
        verify(permissionCacheService, times(1)).refreshAllUserPermissionCache();
        verify(permissionCacheService, never()).refreshUserPermissionCache(anyLong());
        verify(permissionCacheService, never()).refreshRolePermissionCache(anyLong());
    }

    @Test
    void testHandlePermissionChangedEventWithAffectAllUsers() {
        // 创建影响所有用户的权限变更事件
        PermissionChangedEvent event = new PermissionChangedEvent(this, PermissionChangedEvent.ChangeType.ROLE, 1L);
        event.setAffectAllUsers(true);

        // 执行测试
        permissionChangedListener.handlePermissionChangedEvent(event);

        // 验证：当affectAllUsers为true时，应该刷新所有用户
        verify(permissionCacheService, times(1)).refreshAllUserPermissionCache();
        verify(permissionCacheService, never()).refreshUserPermissionCache(anyLong());
        verify(permissionCacheService, never()).refreshRolePermissionCache(anyLong());
    }
}

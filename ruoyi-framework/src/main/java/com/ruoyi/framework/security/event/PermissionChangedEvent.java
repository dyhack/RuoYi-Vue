package com.ruoyi.framework.security.event;

import org.springframework.context.ApplicationEvent;

/**
 * 权限变更事件
 * 当用户权限、角色权限或菜单权限发生变更时发布此事件
 * 
 * @author ruoyi
 */
public class PermissionChangedEvent extends ApplicationEvent
{
    private static final long serialVersionUID = 1L;

    /**
     * 变更类型
     */
    private ChangeType changeType;

    /**
     * 受影响的用户ID（当变更类型为USER时）
     */
    private Long userId;

    /**
     * 受影响的角色ID（当变更类型为ROLE时）
     */
    private Long roleId;

    /**
     * 受影响的菜单ID（当变更类型为MENU时）
     */
    private Long menuId;

    /**
     * 是否影响所有用户（如菜单变更）
     */
    private boolean affectAllUsers;

    public enum ChangeType
    {
        /** 用户权限变更 */
        USER,
        /** 角色权限变更 */
        ROLE,
        /** 菜单权限变更 */
        MENU
    }

    public PermissionChangedEvent(Object source, ChangeType changeType)
    {
        super(source);
        this.changeType = changeType;
    }

    public PermissionChangedEvent(Object source, ChangeType changeType, Long id)
    {
        super(source);
        this.changeType = changeType;
        if (changeType == ChangeType.USER)
        {
            this.userId = id;
        }
        else if (changeType == ChangeType.ROLE)
        {
            this.roleId = id;
        }
        else if (changeType == ChangeType.MENU)
        {
            this.menuId = id;
        }
    }

    public ChangeType getChangeType()
    {
        return changeType;
    }

    public Long getUserId()
    {
        return userId;
    }

    public Long getRoleId()
    {
        return roleId;
    }

    public Long getMenuId()
    {
        return menuId;
    }

    public boolean isAffectAllUsers()
    {
        return affectAllUsers;
    }

    public void setAffectAllUsers(boolean affectAllUsers)
    {
        this.affectAllUsers = affectAllUsers;
    }
}

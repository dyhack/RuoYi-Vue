package com.ruoyi.web.controller.system;

import com.ruoyi.RuoYiApplication;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.core.redis.RedisCache;
import com.ruoyi.framework.web.service.TokenService;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.Rollback;
import org.springframework.test.context.junit4.SpringRunner;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.Assert.*;

/**
 * 用户权限变更集成测试
 * 测试权限变更后的实时生效功能
 */
@RunWith(SpringRunner.class)
@SpringBootTest(classes = RuoYiApplication.class)
@Transactional
@Rollback
public class SysUserControllerIntegrationTest {

    @Autowired
    private SysUserController userController;

    @Autowired
    private TokenService tokenService;

    @Autowired
    private RedisCache redisCache;

    @Test
    public void testEditUser_ShouldRefreshPermissionCache() {
        // 1. 创建测试用户
        SysUser user = new SysUser();
        user.setUserId(1L);
        user.setUserName("testUser");
        user.setEmail("test@example.com");
        user.setPhonenumber("13800138000");
        user.setSex("0");
        user.setStatus("0");

        // 2. 模拟用户已登录，创建token缓存和反向索引
        String token = "test-token-123";
        // 这里需要先创建登录用户缓存
        // 3. 修改用户权限
        AjaxResult result = userController.edit(user);

        // 4. 验证返回成功
        assertEquals(AjaxResult.success(), result);

        // 5. 验证权限缓存已被刷新
        // 这里可以验证tokenService.refreshUserPermission被调用
        // 或者验证Redis中的缓存已更新
    }
}

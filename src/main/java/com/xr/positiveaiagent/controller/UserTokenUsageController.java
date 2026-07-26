package com.xr.positiveaiagent.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xr.positiveaiagent.annotation.AuthCheck;
import com.xr.positiveaiagent.common.BaseResponse;
import com.xr.positiveaiagent.common.ResultUtils;
import com.xr.positiveaiagent.constant.UserConstant;
import com.xr.positiveaiagent.model.entity.UserTokenUsage;
import com.xr.positiveaiagent.service.UserTokenUsageService;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 用户 Token 用量（管理员查看）
 */
@RestController
@RequestMapping("/token-usage")
public class UserTokenUsageController {

    @Resource
    private UserTokenUsageService userTokenUsageService;

    /**
     * 分页查询各用户累计 Token 详情
     */
    @GetMapping("/list/page")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    public BaseResponse<Page<UserTokenUsage>> listPage(
            @RequestParam(defaultValue = "1") long current,
            @RequestParam(defaultValue = "20") long pageSize,
            @RequestParam(required = false) String userName) {
        Page<UserTokenUsage> page = userTokenUsageService.pageForAdmin(current, pageSize, userName);
        return ResultUtils.success(page);
    }
}

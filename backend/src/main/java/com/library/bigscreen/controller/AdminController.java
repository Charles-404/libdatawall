package com.library.bigscreen.controller;

import com.library.bigscreen.common.ApiResponse;
import com.library.bigscreen.model.vo.CollectorStatusVO;
import com.library.bigscreen.model.vo.DbCheckVO;
import com.library.bigscreen.model.vo.TaskConfigVO;
import com.library.bigscreen.service.CollectorAdminService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final CollectorAdminService collectorAdminService;

    public AdminController(CollectorAdminService collectorAdminService) {
        this.collectorAdminService = collectorAdminService;
    }

    @GetMapping("/status")
    public ApiResponse<CollectorStatusVO> status() {
        return ApiResponse.success(collectorAdminService.getCollectorStatus());
    }

    @GetMapping("/db-check")
    public ApiResponse<DbCheckVO> dbCheck() {
        return ApiResponse.success(collectorAdminService.checkDatabaseConnection());
    }

    @GetMapping("/tasks")
    public ApiResponse<List<TaskConfigVO>> tasks() {
        return ApiResponse.success(collectorAdminService.listTaskConfigs());
    }
}

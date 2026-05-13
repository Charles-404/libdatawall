package com.library.bigscreen.controller;

import com.library.bigscreen.common.ApiResponse;
import com.library.bigscreen.model.vo.ChartPointVO;
import com.library.bigscreen.model.vo.HomeScreenVO;
import com.library.bigscreen.model.vo.OverviewCardVO;
import com.library.bigscreen.service.HomeScreenService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/screen")
public class ScreenController {

    private final HomeScreenService homeScreenService;

    public ScreenController(HomeScreenService homeScreenService) {
        this.homeScreenService = homeScreenService;
    }

    @GetMapping("/home")
    public ApiResponse<HomeScreenVO> home() {
        return ApiResponse.success(homeScreenService.getHomeScreen());
    }

    @GetMapping("/refresh")
    public ApiResponse<HomeScreenVO> refresh(@RequestParam(defaultValue = "false") boolean force) {
        HomeScreenVO homeScreenVO = force ? homeScreenService.refreshHomeScreen() : homeScreenService.getHomeScreen();
        return ApiResponse.success(homeScreenVO);
    }

    @GetMapping("/overview")
    public ApiResponse<List<OverviewCardVO>> overview() {
        return ApiResponse.success(homeScreenService.getHomeScreen().overviewCards());
    }

    @GetMapping("/collection/distribution")
    public ApiResponse<List<ChartPointVO>> collectionDistribution() {
        return ApiResponse.success(homeScreenService.getHomeScreen().collectionDistribution());
    }

    @GetMapping("/borrow/trend")
    public ApiResponse<List<ChartPointVO>> borrowTrend() {
        return ApiResponse.success(homeScreenService.getHomeScreen().borrowTrend());
    }

    @GetMapping("/borrow/top-books")
    public ApiResponse<List<ChartPointVO>> topBooks() {
        return ApiResponse.success(homeScreenService.getHomeScreen().topBooks());
    }
}

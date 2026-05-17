package com.library.bigscreen.controller;

import com.library.bigscreen.common.ApiResponse;
import com.library.bigscreen.model.vo.ChartPointVO;
import com.library.bigscreen.model.vo.CollectionLocationStatVO;
import com.library.bigscreen.model.vo.HomeScreenVO;
import com.library.bigscreen.model.vo.NewBookNoticeVO;
import com.library.bigscreen.model.vo.OverviewCardVO;
import com.library.bigscreen.model.vo.ReaderBorrowRankVO;
import com.library.bigscreen.service.HomeScreenService;
import java.util.List;
import java.util.Locale;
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

    @GetMapping("/collection/category-stats")
    public ApiResponse<List<ChartPointVO>> collectionCategoryStats() {
        return ApiResponse.success(homeScreenService.getHomeScreen().collectionDistribution());
    }

    @GetMapping("/collection/location-stats")
    public ApiResponse<List<CollectionLocationStatVO>> collectionLocationStats() {
        return ApiResponse.success(homeScreenService.getCollectionLocationStats());
    }

    @GetMapping("/new-books")
    public ApiResponse<List<NewBookNoticeVO>> newBooks(
            @RequestParam(required = false) Integer days
    ) {
        return ApiResponse.success(homeScreenService.getNewBookNotices(days));
    }

    @GetMapping("/borrow/trend")
    public ApiResponse<List<ChartPointVO>> borrowTrend() {
        return ApiResponse.success(homeScreenService.getHomeScreen().borrowTrend());
    }

    @GetMapping("/borrow/top-books")
    public ApiResponse<List<ChartPointVO>> topBooks() {
        return ApiResponse.success(homeScreenService.getHomeScreen().topBooks());
    }

    @GetMapping("/borrow/ranking")
    public ApiResponse<List<ChartPointVO>> borrowRanking() {
        return ApiResponse.success(homeScreenService.getHomeScreen().topBooks());
    }

    @GetMapping("/borrow/today-return")
    public ApiResponse<OverviewCardVO> todayReturn() {
        return ApiResponse.success(
                homeScreenService.getHomeScreen().overviewCards().stream()
                        .filter(card -> "todayReturnCount".equals(card.metricCode()))
                        .findFirst()
                        .orElse(new OverviewCardVO("todayReturnCount", "\u4eca\u65e5\u5f52\u8fd8", "0", "\u6b21"))
        );
    }

    @GetMapping("/borrow/readers-ranking")
    public ApiResponse<List<ReaderBorrowRankVO>> readerBorrowRanking(
            @RequestParam(defaultValue = "month") String period
    ) {
        HomeScreenVO homeScreen = homeScreenService.getHomeScreen();
        String normalizedPeriod = period.toLowerCase(Locale.ROOT);
        if ("week".equals(normalizedPeriod)) {
            return ApiResponse.success(homeScreen.weeklyReaderBorrowRanking());
        }
        return ApiResponse.success(homeScreen.monthlyReaderBorrowRanking());
    }

    @GetMapping("/borrow/readers-ranking/weekly")
    public ApiResponse<List<ReaderBorrowRankVO>> weeklyReaderBorrowRanking() {
        return ApiResponse.success(homeScreenService.getHomeScreen().weeklyReaderBorrowRanking());
    }

    @GetMapping("/borrow/readers-ranking/monthly")
    public ApiResponse<List<ReaderBorrowRankVO>> monthlyReaderBorrowRanking() {
        return ApiResponse.success(homeScreenService.getHomeScreen().monthlyReaderBorrowRanking());
    }
}

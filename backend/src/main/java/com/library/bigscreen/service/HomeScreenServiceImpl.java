package com.library.bigscreen.service;

import com.library.bigscreen.model.dto.CollectedLibraryMetrics;
import com.library.bigscreen.model.vo.HomeScreenVO;
import com.library.bigscreen.service.cache.HomeScreenCacheService;
import com.library.bigscreen.service.collector.LibraryMetricsCollector;
import com.library.bigscreen.service.processor.HomeScreenProcessor;
import org.springframework.stereotype.Service;

@Service
public class HomeScreenServiceImpl implements HomeScreenService {

    private final HomeScreenCacheService cacheService;
    private final LibraryMetricsCollector collector;
    private final HomeScreenProcessor processor;

    public HomeScreenServiceImpl(
            HomeScreenCacheService cacheService,
            LibraryMetricsCollector collector,
            HomeScreenProcessor processor
    ) {
        this.cacheService = cacheService;
        this.collector = collector;
        this.processor = processor;
    }

    @Override
    public HomeScreenVO getHomeScreen() {
        return cacheService.get().orElseGet(this::refreshHomeScreen);
    }

    @Override
    public HomeScreenVO refreshHomeScreen() {
        CollectedLibraryMetrics metrics = collector.collect();
        HomeScreenVO homeScreenVO = processor.process(metrics);
        cacheService.put(homeScreenVO);
        return homeScreenVO;
    }
}

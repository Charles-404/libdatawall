package com.library.bigscreen.service;

import com.library.bigscreen.model.dto.CollectedLibraryMetrics;
import com.library.bigscreen.model.vo.CollectionLocationStatVO;
import com.library.bigscreen.model.vo.HomeScreenVO;
import com.library.bigscreen.model.vo.NewBookNoticeLocalVO;
import com.library.bigscreen.model.vo.NewBookNoticeVO;
import com.library.bigscreen.service.cache.HomeScreenCacheService;
import com.library.bigscreen.service.collector.LibraryMetricsCollector;
import com.library.bigscreen.service.processor.HomeScreenProcessor;
import com.library.bigscreen.config.AppProperties;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class HomeScreenServiceImpl implements HomeScreenService {

    private final HomeScreenCacheService cacheService;
    private final LibraryMetricsCollector collector;
    private final HomeScreenProcessor processor;
    private final AppProperties appProperties;

    public HomeScreenServiceImpl(
            HomeScreenCacheService cacheService,
            LibraryMetricsCollector collector,
            HomeScreenProcessor processor,
            AppProperties appProperties
    ) {
        this.cacheService = cacheService;
        this.collector = collector;
        this.processor = processor;
        this.appProperties = appProperties;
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

    @Override
    public List<CollectionLocationStatVO> getCollectionLocationStats() {
        return collector.queryCollectionLocationStats().stream()
                .map(item -> new CollectionLocationStatVO(
                        item.departmentName(),
                        item.locationName(),
                        item.collectionCount()
                ))
                .toList();
    }

    @Override
    public List<NewBookNoticeVO> getNewBookNotices(Integer days) {
        int effectiveDays = days == null || days <= 0
                ? appProperties.getCollector().getNewBooksDefaultDays()
                : days;

        return collector.queryNewBookNotices(effectiveDays).stream()
                .map(item -> new NewBookNoticeVO(
                        item.title(),
                        item.author(),
                        item.isbn(),
                        item.callNo(),
                        item.publishDay(),
                        item.publisher(),
                        item.publishLocal(),
                        item.language(),
                        item.mainKey(),
                        item.dbKey(),
                        item.bookAddress(),
                        item.bookUrl(),
                        item.localList().stream()
                                .map(local -> new NewBookNoticeLocalVO(
                                        local.collectionTime(),
                                        local.price(),
                                        local.barCode(),
                                        local.borrowState(),
                                        local.accessNo(),
                                        local.localName()
                                ))
                                .toList()
                ))
                .toList();
    }
}

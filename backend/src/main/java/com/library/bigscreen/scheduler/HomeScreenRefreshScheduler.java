package com.library.bigscreen.scheduler;

import com.library.bigscreen.service.HomeScreenService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class HomeScreenRefreshScheduler {

    private static final Logger log = LoggerFactory.getLogger(HomeScreenRefreshScheduler.class);

    private final HomeScreenService homeScreenService;

    public HomeScreenRefreshScheduler(HomeScreenService homeScreenService) {
        this.homeScreenService = homeScreenService;
    }

    @Scheduled(cron = "0 */5 * * * *")
    public void refreshEveryFiveMinutes() {
        log.info("Refreshing home screen cache");
        homeScreenService.refreshHomeScreen();
    }
}

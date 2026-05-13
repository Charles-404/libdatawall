package com.library.bigscreen.service;

import com.library.bigscreen.model.vo.HomeScreenVO;

public interface HomeScreenService {

    HomeScreenVO getHomeScreen();

    HomeScreenVO refreshHomeScreen();
}

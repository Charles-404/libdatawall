package com.library.bigscreen.service;

import com.library.bigscreen.model.vo.CollectionLocationStatVO;
import com.library.bigscreen.model.vo.HomeScreenVO;
import com.library.bigscreen.model.vo.NewBookNoticeVO;
import java.util.List;

public interface HomeScreenService {

    HomeScreenVO getHomeScreen();

    HomeScreenVO refreshHomeScreen();

    List<CollectionLocationStatVO> getCollectionLocationStats();

    List<NewBookNoticeVO> getNewBookNotices(Integer days);
}

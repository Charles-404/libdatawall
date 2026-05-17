package com.library.bigscreen.service.collector;

import com.library.bigscreen.model.dto.CollectedLibraryMetrics;
import com.library.bigscreen.model.dto.CollectionLocationStatItem;
import com.library.bigscreen.model.dto.NewBookNoticeItem;
import java.util.List;

public interface LibraryMetricsCollector {

    CollectedLibraryMetrics collect();

    List<CollectionLocationStatItem> queryCollectionLocationStats();

    List<NewBookNoticeItem> queryNewBookNotices(int days);
}

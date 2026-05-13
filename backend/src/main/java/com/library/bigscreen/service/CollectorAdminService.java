package com.library.bigscreen.service;

import com.library.bigscreen.model.vo.CollectorStatusVO;
import com.library.bigscreen.model.vo.DbCheckVO;
import com.library.bigscreen.model.vo.TaskConfigVO;
import java.util.List;

public interface CollectorAdminService {

    CollectorStatusVO getCollectorStatus();

    DbCheckVO checkDatabaseConnection();

    List<TaskConfigVO> listTaskConfigs();
}

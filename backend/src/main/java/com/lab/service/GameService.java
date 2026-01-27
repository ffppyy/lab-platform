package com.lab.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.lab.entity.Game;

import java.util.List;
import java.util.Map;

public interface GameService extends IService<Game> {

    IPage<Game> getGamePage(String type, Integer ownedByLab, String keyword, Integer pageNum, Integer pageSize);

    Game getGameDetail(Long id);

    boolean toggleWantPlay(Long gameId, Long userId);

    boolean isUserWantPlay(Long gameId, Long userId);

    List<Map<String, Object>> getWantPlayUsers(Long gameId);

    Game generateGameInfoByAI(String gameName, String gameType);
}

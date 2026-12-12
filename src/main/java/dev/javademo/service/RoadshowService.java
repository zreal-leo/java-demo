package dev.javademo.service;

import dev.javademo.api.CreateRoadshowRequest;
import dev.javademo.common.PageResult;
import dev.javademo.dao.RoadshowMapper;
import dev.javademo.model.Roadshow;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
public class RoadshowService {
    private final RoadshowMapper mapper;
    private final ApplicationEventPublisher events;

    public RoadshowService(RoadshowMapper mapper, ApplicationEventPublisher events) {
        this.mapper = mapper;
        this.events = events;
    }

    // 审计写入失败时一起回滚，避免留下没有创建记录的路演。
    @Transactional
    public Roadshow create(CreateRoadshowRequest request) {
        var roadshow = new Roadshow(null, request.title().strip(), request.organizerCode(), request.startsAt());
        mapper.insert(roadshow);
        mapper.insertCreatedAudit(roadshow.getId());
        events.publishEvent(new RoadshowCreated(roadshow.getId()));
        return mapper.findById(roadshow.getId());
    }

    @Cacheable("roadshows")
    public Roadshow find(long id) {
        var roadshow = mapper.findById(id);
        if (roadshow == null) {
            throw new RoadshowNotFoundException(id);
        }

        return roadshow;
    }

    public PageResult<Roadshow> list(String keyword, int page, int size) {
        String pattern = containsPattern(keyword);
        long offset = (page - 1L) * size;
        return new PageResult<>(mapper.findPage(pattern, offset, size), mapper.count(pattern), page, size);
    }

    private static String containsPattern(String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return null;
        }

        // 关键词是普通文本，转义 LIKE 通配符以保留用户输入的含义。
        String escaped = keyword.strip().toLowerCase(Locale.ROOT)
                .replace("!", "!!")
                .replace("%", "!%")
                .replace("_", "!_");
        return "%" + escaped + "%";
    }
}

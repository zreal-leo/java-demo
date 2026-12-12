package dev.javademo.service;

import dev.javademo.api.CreateRoadshowRequest;
import dev.javademo.api.RoadshowResponse;
import dev.javademo.common.PageResult;
import dev.javademo.dao.RoadshowMapper;
import dev.javademo.dao.domain.Roadshow;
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
    public RoadshowResponse create(CreateRoadshowRequest request) {
        var roadshow = new Roadshow(null, request.title().strip(), request.organizerCode(), request.startsAt());
        mapper.insert(roadshow);
        mapper.insertCreatedAudit(roadshow.getId());
        events.publishEvent(new RoadshowCreated(roadshow.getId()));
        return toResponse(mapper.findById(roadshow.getId()));
    }

    @Cacheable("roadshows")
    public RoadshowResponse find(long id) {
        var roadshow = mapper.findById(id);
        if (roadshow == null) {
            throw new RoadshowNotFoundException(id);
        }

        return toResponse(roadshow);
    }

    public PageResult<RoadshowResponse> list(String keyword, int page, int size) {
        String pattern = containsPattern(keyword);
        long offset = (page - 1L) * size;
        var items = mapper.findPage(pattern, offset, size).stream().map(RoadshowService::toResponse).toList();
        return new PageResult<>(items, mapper.count(pattern), page, size);
    }

    private static RoadshowResponse toResponse(Roadshow roadshow) {
        return new RoadshowResponse(roadshow.getId(), roadshow.getTitle(), roadshow.getOrganizerCode(),
                roadshow.getStartsAt());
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

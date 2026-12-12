package dev.javademo.dao;

import dev.javademo.dao.domain.Roadshow;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface RoadshowMapper {
    Roadshow findById(@Param("id") long id);

    List<Roadshow> findPage(@Param("titlePattern") String titlePattern,
                            @Param("offset") long offset,
                            @Param("size") int size);

    long count(@Param("titlePattern") String titlePattern);

    int insert(Roadshow roadshow);

    int insertCreatedAudit(@Param("roadshowId") long roadshowId);
}

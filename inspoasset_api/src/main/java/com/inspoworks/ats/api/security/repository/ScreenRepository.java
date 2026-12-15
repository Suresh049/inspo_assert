package com.inspoworks.ats.api.security.repository;

import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import com.inspoworks.ats.api.base.repository.BaseRepository;
import com.inspoworks.ats.api.security.model.Screen;
import java.util.List;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

@Repository
public interface ScreenRepository extends  BaseRepository<Screen, String> {
@Query("SELECT s FROM Screen s WHERE s.screenId IN :screenIds")
    List<Screen> findByScreenIdIn(@Param("screenIds") List<String> screenIds);
	
@Modifying

@Transactional
@Query("UPDATE Screen s SET s.widgets = :widgets WHERE s.screenId IN :screenIds")
int updateWidgetsByScreenIds(
    @Param("screenIds") List<String> screenIds,
    @Param("widgets") boolean widgets
);
	
}
